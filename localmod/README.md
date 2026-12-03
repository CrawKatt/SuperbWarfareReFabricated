# localmod/ —— 插件 mod 测试夹具

这里放「由**其他 mod 的 jar** 提供注册描述、由 Superb Warfare 代为注册」的测试夹具。
它同时是给第三方看的**协议参考实现**。

| 路径               | 说明                                                                                                                                         |
|------------------|--------------------------------------------------------------------------------------------------------------------------------------------|
| `sbwloadertest/` | 当前夹具（modId = `sbwloadertest`），声明普通物品、AK-74 和测试吊坠，**没有 `@Mod`、没有 Forge 依赖**；带 Java class 与 Kotlin object 两个 `@TestLoaderTarget` 入口样例 |
| `sbwtest.jar`    | 历史遗留：早期 `lowcodefml` 方案的实验产物，已不参与加载（本地文件，已被 `.gitignore` 的 `*.jar` 忽略）                                                                     |

加载端实现在 `src/main/kotlin/com/atsuishio/superbwarfare/init/LoaderTest.kt`，
由 `Mod.kt` 的 `TestLoader.register()` 接入。**这是试验实现**：跑通后再决定是否迁到独立的
`plugin` 包、以及是否对外发布 slim 的注解/API jar。

---

## 一、它是怎么被加载的

`sbwloadertest` **不是**打好的 jar，而是 `localmod/sbwloadertest/` 下的**展开目录**：

| 目录 | 作用 |
| --- | --- |
| `resources/` | 就是 jar 的根：`fabric.mod.json`、`META-INF/`、`assets/`、`data/` |
| `java/`、`kotlin/` | 插件自己的 Java/Kotlin 类 |

接线在根目录 `build.gradle.kts`：

```kotlin
val loaderTest: SourceSet by sourceSets.creating {
    java.srcDir("localmod/sbwloadertest/java")
    kotlin.srcDir("localmod/sbwloadertest/kotlin")
    resources.srcDir("localmod/sbwloadertest/resources")
}

loom {
    mods {
        create(project.property("mod_id") as String) { sourceSet(sourceSets.main.get()) }
        create("sbwloadertest") { sourceSet(loaderTest) }
    }
}

dependencies {
    // 夹具要 import @TestLoaderTarget 注解类：只给编译期，运行期由本体提供
    add(loaderTest.compileOnlyConfigurationName, sourceSets.main.get().output)
}
```

Fabric Loom 的 `mods { }` 会把 `loaderTest` 的 classes 和 resources 作为一个独立 mod
加入运行任务。无需打包成 jar，也无需复制到 `run/mods/`。修改 `fabric.mod.json` 后直接
执行 `./gradlew runClient` 即可。

启动后应有：

- Mods 列表里出现 `SBW Loader Test`
- 日志里出现这四行（运行期字符串统一英文，避免 GBK 控制台把中文转义成乱码）：
  - `[sbw-loader] loaded entrypoint com.sbwloadertest.LoaderTargetClass (mod=sbwloadertest)`
  - `[sbw-loader] loaded entrypoint com.sbwloadertest.LoaderTargetKClass (mod=sbwloadertest)`
  - `[sbw-loader] discovered plugin sbwloadertest: 1 item(s), 1 gun(s), 1 attachment(s), 2 entrypoint class(es)`
  - `[sbw-loader] registered sbwloadertest:test (declared by mod sbwloadertest)`
- 拿得到「测试物品」：配方书里用 `superbwarfare:beast` 合成，或 `/give @s sbwloadertest:test`

> 想不开客户端就验证？`gradlew runGameTestServer` **不行**：本仓库没有 gametest，
> GameTestServer 会在注册阶段之后、加载世界之前抛 `No test functions were given!`。
> 注册事件本身已经跑完，日志里能看到上面三行——但配方/数据包不会被校验。

---

## 二、目录契约（给第三方）

| 路径 | 必需 | 说明 |
| --- | --- | --- |
| `fabric.mod.json` | ✅ | Fabric mod metadata；不需要声明 entrypoint |
| `META-INF/sbw/registry.json` | ✅ | 注册描述，**只有 Superb Warfare 会读它** |
| `assets/<modid>/…` | 建议 | 模型/贴图/语言，按正常 mod 放，资源包机制自动合并 |
| `data/<modid>/…` | 可选 | 配方/标签/战利品；1.21.1 配方目录是 `recipe/` |

### 三条硬规则

1. **命名空间由加载器从 `ModContainer` 推导，JSON 里不写命名空间。**
   `"Items": { "test": … }` 里的 key 就是物品路径 → 注册成 `sbwloadertest:test`。
   key 里出现 `:` 一律报错——这样 A mod 无法借这个通道往 B 的命名空间塞东西。
2. **注册数据放 `META-INF/`，不要放 `assets/`。** `assets/`/`data/` 是资源包与数据包的域，
   会被合并/覆盖；`META-INF/` 不会被游戏资源系统看见，也不可能被覆盖。
3. **不要用数据包分发注册信息。** 加载器只从 mod 文件里读（`ModContainer#findPath`）。
   若允许数据包注入，服务端的注册表会与客户端不一致，直接崩。

一个 jar 只应声明一个 mod：声明多个时，加载器取第一个 modId 作为命名空间。

`fabric.mod.json` 声明 `superbwarfare` 依赖即可；Fabric 会先加载宿主 mod，再由
`TestLoader` 读取该 mod 的注册描述。

---

## 三、`registry.json` 字段

解析由 `LoaderTest.kt` 里的 `LoaderInfo`、`ItemRegisterInfo`、`VehicleRegisterInfo` 和 `ProjectileRegisterInfo`（kotlinx.serialization）
负责，字段名就是 `@SerialName` 的值，**PascalCase**。`Items`、`Guns`、`Attachments` 都是**对象**而非数组：
**物品 id 就是 key**，value 里不再重复写 id；不同分组不能声明同一个路径。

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

| 字段 | 必需 | 默认 | 说明 / 落点 |
| --- | --- | --- | --- |
| `FormatVersion` | ✅ | — | 协议版本，当前只支持 `1`，不匹配直接报错 |
| `Items` / `Guns` / `Attachments` | ❌ | `{}` | 分别创建 `Item`、`GeoGunItem`、`BasicAttachmentItem`，共用以下条目字段 |
| `Items.<key>` | ✅ | — | 纯路径，**不允许 `:`**；须是合法资源路径（小写 a-z、0-9、`_`、`-`、`.`） |
| `Items.<key>.Rarity` | ❌ | `common` | `common`/`uncommon`/`rare`/`epic`/`legendary`/`superb`/`virtual`/`beast` |
| `Items.<key>.MaxStackSize` | ❌ | `64` | `Item.Properties#stacksTo`，取值 1..99 |
| `Items.<key>.FireResistant` | ❌ | `false` | `Item.Properties#fireResistant` |
| `Items.<key>.Durability` | ❌ | 无 | `Item.Properties#durability`，≥ 1 |
| `Items.<key>.ItemTabs` | ❌ | `[]` | 完整 tab id 的数组，三类条目均可使用；可指定多个 tab，重复 id 只加入一次 |

`ItemTabs` 可以指向本体、原版或其它 mod 已注册的创造页，例如 `superbwarfare:attachment`、
`superbwarfare:guns`、`superbwarfare:item`、`minecraft:ingredients`。不写或写空数组时，
物品仍会注册，但 loader 不把它加入任何分类页。这里只引用已有页签，不负责新建页签。

### 载具代注册

`Vehicles` 的键是实体路径，命名空间取声明方的 mod ID。`Width` 和 `Height` 是必填的正数。
加载器为每项声明注册通用载具实体和渲染器。飞行、载弹和渲染由载具的数据与资源决定。
`CreativeContainer` 默认关闭，设为 `true` 时会把对应载具箱加入创造模式的载具箱列表。

示例 `sbwloadertest:tom_7` 在 `data/sbwloadertest/sbw/vehicles/tom_7.json` 中定义载具属性，
在 `assets/sbwloadertest/sbw/vehicles/tom_7.json` 中关联模型、贴图和渲染脚本。启动后可用
`/summon sbwloadertest:tom_7` 生成。改动 `Vehicles` 的注册声明后需要重启游戏或服务端。

### 投射物代注册

在 `META-INF/sbw/registry.json` 中加入 `Projectiles`，例如：

```json
{
  "FormatVersion": 1,
  "Projectiles": {
    "test_projectile": { "Width": 0.25, "Height": 0.25 }
  }
}
```

实体 ID 由声明方的 mod ID 和条目路径组成，例如 `sbwloadertest:test_projectile`。`Width` 和 `Height`
是碰撞箱尺寸，默认各为 `0.25`，填写时须为有限正数。投射物和载具共用实体注册表，同一个路径只能声明一次。

每项创建一个 `BasicProjectileEntity`，沿用 `FastThrowableProjectile` 的运动、碰撞和同步逻辑。
客户端自动绑定 `BasicProjectileRenderer`，按实体 ID 读取这两个资源：

- `assets/sbwloadertest/models/bedrock/projectile/test_projectile.geo.json`
- `assets/sbwloadertest/textures/bedrock/projectile/test_projectile.png`

重启后可用 `/summon sbwloadertest:test_projectile ~ ~2 ~ {Motion:[0.0d,0.4d,0.0d]}` 检查显示。
枪械和载具武器可在现有的 `Projectile` 字段中引用 `"sbwloadertest:test_projectile"`，发射参数沿用武器数据。

### 配件数据与跨 mod 枪械适配

`Attachments` 的物品 id 同时就是配件数据 id。声明 `charm_loader_senpai` 后，还需要：

- `data/sbwloadertest/sbw/attachments/charm_loader_senpai.json`：沿用本体 `AttachmentDefinition` 格式。
- `assets/sbwloadertest/models/item/charm_loader_senpai.json` 和背包图标。
- 配件定义所引用的 Bedrock 模型、贴图，以及中英文物品名称。
- 对应槽位标签或目标枪 `AvailableAttachments` 的显式声明。

夹具复制了本体先辈吊坠，改名为 **Loader 测试先辈吊坠 / Loader Test Senpai Charm**，
所有模型、贴图路径都位于 `sbwloadertest` 命名空间；稀有度 `superb` 对应 `Level: 4`。
配件定义中的 `Slot`、`Level` 与物品分类 `ItemTabs` 是三件独立的事情。

夹具通过 `data/superbwarfare/tags/items/attachment/charm/superb.json`，以 `replace: false`
追加 `sbwloadertest:charm_loader_senpai`。本体标签链会把它汇总到
`#superbwarfare:attachment/charm`，因此 AK-47 等已声明该标签的本体枪械无需逐枪修改。
只写插件自己的标签、却没有让枪械引用它，不会自动获得安装资格。

游戏内验证：在配件创造页取得新吊坠，在枪械创造页取得本体 AK-47，打开改装界面确认
Charm 候选中有测试吊坠，并检查安装、拆卸和显示；AK-47 模型已有 `charm_pos` 挂点。
也可以用 `/give @s sbwloadertest:charm_loader_senpai` 取得测试物品。

声明顺序 = 文件里的书写顺序（kotlinx 解码成 `LinkedHashMap`），注册顺序与之相同。
未识别的字段会被忽略（`Json { ignoreUnknownKeys = true }`），便于协议向前演进；
**缺必填字段**或类型不对会抛 `SerializationException`（含 `MissingFieldException`），
被包装成 `[sbw-loader] invalid <path> of mod <id>: cannot be decoded: …`。
字段集保持简单，避免绑定到特定 Minecraft 版本的 API。

### 失败时的行为（有意分成两档）

- **描述文件本身有问题**（`FormatVersion` 不支持、key 带命名空间或不是合法路径、`Rarity` 非法、
  JSON 语法错/缺字段）→ **构造期直接抛异常**。宁可启动即报错，也不要静默少注册几个物品，
  否则后面只会变成莫名其妙的 "Unknown item" 。
- **入口类加载失败**（类不存在、构造抛异常、缺依赖）→ **记 error 日志并跳过该入口**。
  一个坏插件不应该炸掉整个启动。
- **物品 id 与所属 mod 自己注册的同名物品冲突** → 记 error 并**让给所属 mod**，不抢所有权。

---

## 四、代码型入口：`@TestLoaderTarget`

`LoaderTest.kt` 里的发现逻辑同时做两件事，其中注解扫描直接读取 Fabric mod 的 class 文件：

扫描 `container.rootPaths` 中的 class 文件，并用 ASM 读取 annotation data。

扫描阶段只看 class 文件里的注解，不预先加载类；筛出目标之后才
`Class.forName(name, true, <游戏类加载器>)`。
夹具里的样例：

```kotlin
package com.sbwloadertest

import com.atsuishio.superbwarfare.init.TestLoaderTarget

@TestLoaderTarget
object LoaderTargetClass
```

加载器对实例化的约定：先找 Kotlin `object` 的 `INSTANCE` 静态字段，找不到再退回无参构造。
加载成功的实例会放进 `TestLoader.loadedEntrypoints`（按命名空间分组），
后续做「高级自定义功能」时可以直接取用。

> 注解目前放在 `com.atsuishio.superbwarfare.init`，第三方要 `compileOnly` 依赖本体的
> 输出才能用。正式对外时建议抽一个只含注解/接口、不依赖 Minecraft 的 slim API jar。

---

## 五、当前环境

此 fixture 针对 Minecraft 1.21.1 和 Fabric Loom。descriptor 是 `fabric.mod.json`，
注册描述由 `ModContainer.findPath(...)` 读取，带注解的类通过 ASM 遍历 mod roots 发现。

---

## 六、打包注意（第三方）

- 放 `src/main/resources/META-INF/sbw/registry.json` 即自动进 jar；若用 datagen 生成到
  `src/generated/resources`，记得把该目录加进 `sourceSets.main.resources.srcDir(…)`。
- 别让 `processResources` 的 `expand`/`filter` 通配扫到这些 JSON——`${…}` 会被替换，
  或缺属性直接构建失败。
- zip 路径**区分大小写**（`META-INF` ≠ `meta-inf`），Windows 上开发时容易漏。
- Fabric 的 mod metadata 必须位于 jar 根目录的 `fabric.mod.json`；带代码的插件必须作为
  mod 进入 classpath，不能只作为资源包或数据包。
- 可以被嵌套打包的场景请单独验证 `ModContainer.findPath` 是否仍能找到文件。
