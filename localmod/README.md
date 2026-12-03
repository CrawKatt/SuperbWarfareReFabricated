# localmod/ — accesorio de prueba del loader

`sbwloadertest` es un mod Fabric de prueba que declara objetos, armas, accesorios y vehículos
en `META-INF/sbw/registry.json`; Superb Warfare los descubre y registra.
Incluye dos clases anotadas con `@TestLoaderTarget`: una Java y una Kotlin.

El loader vive en
`src/main/kotlin/com/atsuishio/superbwarfare/init/LoaderTest.kt` y se activa con
`TestLoader.register()` desde `Mod.onInitialize()`.

## Estructura

```text
localmod/sbwloadertest/
├── java/com/sbwloadertest/LoaderTargetClass.java
├── kotlin/com/sbwloadertest/LoaderTargetKClass.kt
└── resources/
    ├── fabric.mod.json
    ├── META-INF/sbw/registry.json
    ├── assets/sbwloadertest/...
    └── data/sbwloadertest/recipes/test.json
```

La metadata es `fabric.mod.json`; no se usa `mods.toml` ni un entrypoint Fabric
adicional. El host escanea las clases anotadas después de que Fabric haya
cargado los mods.

## Configuración de desarrollo

El source set se conecta en el `build.gradle.kts` raíz:

```kotlin
val loaderTest: SourceSet by sourceSets.creating {
    java.srcDir("localmod/sbwloadertest/java")
    kotlin.srcDir("localmod/sbwloadertest/kotlin")
    resources.srcDir("localmod/sbwloadertest/resources")
}

loom {
    mods {
        create(project.property("mod_id").toString()) {
            sourceSet(sourceSets.main.get())
        }
        create("sbwloadertest") {
            sourceSet(loaderTest)
        }
    }
}

dependencies {
    add(loaderTest.compileOnlyConfigurationName, sourceSets.main.get().output)
    add("localRuntime", loaderTest.output)
}
```

`localRuntime` pone el output del addon en el classpath real de la instancia de
desarrollo. Las tareas `runClient`, `runServer` y `runData` dependen de compilar
el source set y procesar sus recursos, así que basta con ejecutar:

```text
./gradlew runClient
```

Durante el arranque deberían aparecer:

```text
[sbw-loader] loaded entrypoint com.sbwloadertest.LoaderTargetClass (mod=sbwloadertest)
[sbw-loader] loaded entrypoint com.sbwloadertest.LoaderTargetKClass (mod=sbwloadertest)
[sbw-loader] discovered plugin sbwloadertest: 1 item(s), 1 gun(s), 1 attachment(s), 1 vehicle(s), 0 projectile(s), 2 entrypoint class(es)
[sbw-loader] registered sbwloadertest:test (declared by mod sbwloadertest)
[sbw-loader] registered vehicle sbwloadertest:tom_7 (declared by mod sbwloadertest)
```

El objeto se puede obtener con `/give @s sbwloadertest:test` o mediante la
receta de prueba incluida.

## Contrato de `registry.json`

El namespace se obtiene del id del mod Fabric. El JSON solo contiene rutas
locales:

```json
{
  "FormatVersion": 1,
  "Items": {
    "test": { "ItemTabs": ["superbwarfare:item"] }
  },
  "Guns": {
    "ak_74": { "ItemTabs": ["superbwarfare:guns"] }
  },
  "Attachments": {
    "charm_loader_senpai": {
      "Rarity": "superb",
      "ItemTabs": ["superbwarfare:attachment"]
    }
  },
  "Vehicles": {
    "tom_7": { "Width": 1.05, "Height": 1.0, "CreativeContainer": true }
  }
}
```

Campos admitidos por esta versión:

| Campo | Obligatorio | Valor predeterminado |
| --- | --- | --- |
| `FormatVersion` | sí | `1` |
| `Items` / `Guns` / `Attachments` | no | `{}` |
| `<grupo>.<id>.Rarity` | no | `common` |
| `<grupo>.<id>.MaxStackSize` | no | `64` |
| `<grupo>.<id>.FireResistant` | no | `false` |
| `<grupo>.<id>.Durability` | no | ninguno |
| `<grupo>.<id>.ItemTabs` | no | `[]` |
| `Vehicles` | no | `{}` |
| `Vehicles.<id>.Width` | sí | ninguno |
| `Vehicles.<id>.Height` | sí | ninguno |
| `Vehicles.<id>.CreativeContainer` | no | `false` |
| `Projectiles` | no | `{}` |
| `Projectiles.<id>.Width` | no | `0.25` |
| `Projectiles.<id>.Height` | no | `0.25` |

Los tres grupos de ítems son opcionales y crean `Item`, `GeoGunItem` y `BasicAttachmentItem`,
respectivamente. Las rarezas admitidas son `common`, `uncommon`, `rare`, `epic`,
`legendary`, `superb`, `virtual` y `beast`.

`ItemTabs` acepta ids completos de pestañas existentes, por ejemplo
`superbwarfare:attachment`, `superbwarfare:guns`, `superbwarfare:item` o
`minecraft:ingredients`. Los ids repetidos se añaden una sola vez; omitir la lista
no impide registrar el objeto, pero no lo añade a ninguna pestaña. Solo se añaden
a las pestañas las declaraciones que se hayan registrado correctamente.

Los ids no pueden contener `:` y deben ser rutas válidas de Minecraft. No se
puede repetir el mismo id entre los grupos de ítems. Se conserva el orden de declaración y se
ignoran los campos desconocidos. El manifiesto solo se lee del mod, nunca de un
datapack. Un manifest inválido detiene el arranque; una clase de entrada que no pueda
instanciarse se registra y se omite. Si el mod propietario ya registró el
mismo objeto, el loader no lo reemplaza.

## Vehículos de otros mods

Cada entrada de `Vehicles` registra un tipo de vehículo y su renderer genérico bajo
el namespace del mod que la declara. `Width` y `Height` deben ser números finitos
mayores que cero. `CreativeContainer` añade su caja a la lista de vehículos del
modo creativo si está activado. La mecánica y el aspecto se definen mediante los
datos y recursos del vehículo.

`sbwloadertest:tom_7` usa `data/sbwloadertest/sbw/vehicles/tom_7.json` para sus datos
y `assets/sbwloadertest/sbw/vehicles/tom_7.json` para el modelo, la textura y el
script. Puedes generarlo con `/summon sbwloadertest:tom_7`. Los cambios al registro
requieren reiniciar el cliente o el servidor.

## Proyectiles de otros mods

Para registrar un proyectil, añade `Projectiles` a `META-INF/sbw/registry.json`.
Este ejemplo declara `sbwloadertest:test_projectile` si se añade al addon local.

```json
{
  "FormatVersion": 1,
  "Projectiles": {
    "test_projectile": { "Width": 0.25, "Height": 0.25 }
  }
}
```

`Width` y `Height` determinan las dimensiones de la caja de colisión y deben ser
números finitos mayores que cero. Los proyectiles y vehículos comparten el
registro de entidades, por lo que una ruta solo puede declararse una vez.

Cada entrada crea un `BasicProjectileEntity`, con el movimiento, las colisiones
y la sincronización de `FastThrowableProjectile`. El cliente asocia
`BasicProjectileRenderer` y busca los recursos por el id de la entidad.

- `assets/sbwloadertest/models/bedrock/projectile/test_projectile.geo.json`
- `assets/sbwloadertest/textures/bedrock/projectile/test_projectile.png`

Una vez añadidos los recursos y reiniciado el juego, usa
`/summon sbwloadertest:test_projectile ~ ~2 ~ {Motion:[0.0d,0.4d,0.0d]}` para
ver el proyectil. El campo `Projectile` de las armas y vehículos acepta
`sbwloadertest:test_projectile` y usa los parámetros de disparo del arma.

## Accesorios de otros mods

El id de `Attachments` también identifica su `AttachmentDefinition`. El accesorio
incluido necesita estos recursos, además de sus nombres traducidos:

- `data/sbwloadertest/sbw/attachments/charm_loader_senpai.json`.
- `assets/sbwloadertest/models/item/charm_loader_senpai.json` y su icono.
- El modelo Bedrock y la textura referenciados por la definición.
- Los tags de slots o una declaración explícita en `AvailableAttachments` del arma.

El **Loader Test Senpai Charm** usa el namespace `sbwloadertest`, rareza `superb`
y `Level: 4`. `Slot`, `Level` e `ItemTabs` son independientes.

El tag `data/superbwarfare/tags/items/attachment/charm/superb.json` añade
`sbwloadertest:charm_loader_senpai` con `replace: false`. La cadena de tags del host
lo incluye en `#superbwarfare:attachment/charm`, por lo que se puede instalar en el
AK-47 sin modificar sus datos. Un tag propio no basta si el arma no lo referencia.

Para comprobarlo en el juego, obtén el accesorio desde su pestaña creativa o con
`/give @s sbwloadertest:charm_loader_senpai`, abre la modificación del AK-47 y
comprueba las opciones, instalación, retirada y renderizado en su hueso `charm_pos`.

## Clases de entrada

```kotlin
package com.example.plugin

import com.atsuishio.superbwarfare.init.TestLoaderTarget

@TestLoaderTarget
object PluginEntry
```

Las clases se detectan leyendo sus bytecode con ASM en los `rootPaths` de cada
`ModContainer`, sin cargar todas las clases primero. Después se instancia un
Kotlin `object` o, como alternativa, un constructor sin argumentos. Las
instancias válidas quedan en `TestLoader.loadedEntrypoints` agrupadas por mod.

El plugin debe declarar una dependencia Fabric requerida de `superbwarfare`,
porque ahí viven la anotación y el loader. Para código Kotlin también debe
declarar `fabric-language-kotlin`.
