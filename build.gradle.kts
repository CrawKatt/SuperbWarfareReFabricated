import java.time.Instant

plugins {
    eclipse
    idea
    id("fabric-loom") version "1.17.20"
    kotlin("jvm") version "2.1.20"
    kotlin("plugin.serialization") version "2.1.20"
    id("com.google.devtools.ksp") version "2.1.20-2.0.1"
}

fun getGitCommitHash(): String {
    return runCatching {
        providers.exec {
            commandLine("git", "rev-parse", "--short", "HEAD")
        }.standardOutput.asText.get().trim()
    }.getOrElse { "unknown" }
}

version = "${project.property("minecraft_version")}-${project.property("mod_version")}-${getGitCommitHash()}"
group = "com.atsushio.superbwarfare"

base {
    archivesName.set(project.property("mod_id").toString())
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
    withSourcesJar()
}

// Mod de prueba del loader, cargado como source set durante runClient.
val loaderTest: SourceSet by sourceSets.creating {
    java.srcDir("localmod/sbwloadertest/java")
    kotlin.srcDir("localmod/sbwloadertest/kotlin")
    resources.srcDir("localmod/sbwloadertest/resources")
    compileClasspath += sourceSets.main.get().output
}

val articulationLevel = providers.gradleProperty("articulationLevel").orNull?.also {
    require(it == "true") { "articulationLevel only accepts true" }
}

val platformRun = gradle.startParameter.taskNames.any {
    it.substringAfterLast(':') in setOf("runGameTestServer", "prepareGameTestServerRun")
}
val platformTest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}
val platformTestDir = layout.buildDirectory.dir("platform-test-run")
val preparePlatformTest by tasks.registering(Sync::class) {
    from("src/platformTest/fixture")
    into(platformTestDir)
    outputs.upToDateWhen { false }
}

loom {
    accessWidenerPath.set(file("src/main/resources/superbwarfare.accesswidener"))
    createRemapConfigurations(platformTest)

    mods {
        create(project.property("mod_id").toString()) {
            sourceSet(sourceSets.main.get())
        }
        create("sbwloadertest") {
            sourceSet(loaderTest)
        }
        create("superbwarfare_test") {
            sourceSet(sourceSets.test.get())
        }
        create("sbwplatformtest") {
            sourceSet(platformTest)
        }
    }

    runs {
        configureEach {
            property("mixin.dumpTargetOnFailure", "true")
        }

        named("client") {
            client()
            articulationLevel?.let { property("spark.physics.articulation.level", it) }
            configName = "SuperbWarfare Fabric Client"
            runDir = providers.gradleProperty("devRunDir").getOrElse("run")

            providers.gradleProperty("devClientArgs").orNull?.takeIf { it.isNotBlank() }?.let {
                programArgs(*it.trim().split(Regex("\\s+")).toTypedArray())
            }

            vmArg("-XX:+IgnoreUnrecognizedVMOptions")
            vmArg("-XX:+AllowEnhancedClassRedefinition")

        }

        named("server") {
            server()
            articulationLevel?.let { property("spark.physics.articulation.level", it) }
            configName = "SuperbWarfare Fabric Server"
            runDir = providers.gradleProperty("devRunDir").getOrElse("run")

            //property("geckolib.disable_examples", "true")
        }

        create("gameTestServer") {
            inherit(named("server").get())
            sourceSet.set("platformTest")
            property("fabric-api.gametest")
            runDir = platformTestDir.get().asFile.absolutePath
        }

        create("data") {
            inherit(named("client").get())
            name("Data Generation")

            vmArg("-Dfabric-api.datagen")
            vmArg("-Dfabric-api.datagen.modid=${project.property("mod_id")}")
            vmArg("-Dfabric-api.datagen.output-dir=${file("src/generated/resources")}")
            vmArg("-Dfabric-api.datagen.strict-validation")
        }
    }
}

sourceSets.main {
    resources {
        srcDir("src/generated/resources")
        exclude(".cache/**")
    }
}

sourceSets.test {
    compileClasspath += sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}

fabricApi {
    configureTests {
        createSourceSet.set(false)
        enableClientGameTests.set(false)
    }
}

loom.runs.named("gameTest") {
    sourceSet.set("test")
    vmArg("-Xmx1G")
    vmArg("-Dfabric-api.gametest.report-file=${layout.buildDirectory.file("reports/gametest.xml").get().asFile}")
}

tasks.named<Test>("test") {
    exclude("**/ChargingStationBatteryTest*.class")
    dependsOn("runGameTest")
}

// Preserve the original local play setup without adding VS to normal builds.
val playRun = gradle.startParameter.taskNames.any {
    it.substringAfterLast(':') in setOf("runClient", "runServer", "prepareClientRun", "prepareServerRun")
}
val devVS = platformRun || (providers.gradleProperty("devVS").orNull?.toBoolean() ?: playRun)
val devEureka = providers.gradleProperty("devEureka").orNull?.toBoolean()
    ?: (playRun && !providers.gradleProperty("devVS").isPresent)

repositories {
    maven("https://maven.valkyrienskies.org") {
        content { includeGroup("org.valkyrienskies.core") }
    }
    maven("https://mvn.devos.one/snapshots/") {
        content {
            includeGroup("com.simibubi.create")
            includeGroup("com.tterrag.registrate_fabric")
            includeGroup("io.github.tropheusj")
        }
    }
    maven("https://maven.createmod.net") {
        content {
            includeGroup("net.createmod.ponder")
            includeGroup("dev.engine-room.flywheel")
        }
    }
    mavenCentral()
    maven("https://maven.sighs.cc/repository/maven-public/") {
        name = "Sighs Maven"
        content {
            includeGroup("com.sighs")
            includeGroup("com.kltyton.lumenfx")
        }
    }
    mavenLocal()
    mavenCentral()
    flatDir {
        dirs("libs")
    }

    maven {
        name = "ParchmentMC"
        url = uri("https://maven.parchmentmc.org")
    }

    maven {
        name = "Fabric"
        url = uri("https://maven.fabricmc.net/")
    }

    maven {
        name = "TerraformersMC"
        url = uri("https://maven.terraformersmc.com/releases/")
    }

    maven {
        name = "Ladysnake"
        url = uri("https://maven.ladysnake.org/releases")
    }

    maven("https://maven.jamieswhiteshirt.com/libs-release") {
        content {
            includeGroup("com.jamieswhiteshirt")
        }
    }

    maven {
        name = "TechReborn"
        url = uri("https://maven.fabricmc.net/")
    }

    maven {
        name = "GeckoLib"
        url = uri("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/")
    }

    maven {
        name = "Jared's maven"
        url = uri("https://maven.blamejared.com/")
    }

    maven {
        url = uri("https://maven.shedaniel.me/")
    }

    maven {
        url = uri("https://cursemaven.com")
    }

    maven {
        name = "JitPack"
        url = uri("https://jitpack.io")
    }

    maven {
        name = "Modrinth"
        url = uri("https://api.modrinth.com/maven")
        content {
            includeGroup("maven.modrinth")
        }
    }

    maven {
        name = "SpongePowered"
        url = uri("https://repo.spongepowered.org/maven/")
    }

    maven("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/") {
        name = "Fuzs Mod Resources"
    }

    maven("https://mvn.devos.one/releases/") {
        name = "DevOS"
        content {
            includeGroup("io.github.fabricators_of_create.Porting-Lib")
        }
    }
}

dependencies {
    testImplementation("org.joml:joml:1.10.5")
    ksp(project(path = ":ksp", configuration = "unpackedRuntime"))
    compileOnly(project(path = ":ksp", configuration = "unpackedClasses"))

    minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")

    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-1.20.1:2023.09.03@zip")
    })

    localRuntime(loaderTest.output)

    modImplementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${project.property("fabric_kotlin_version")}")

    include(modImplementation(":spark_core-fabric:${project.property("spark_core_version")}")!!)
    include(modImplementation(":voxel_carve-fabric:1.4.0-fabric.1")!!)
    include(modImplementation(":simplebedrockmodel-fabric:2.6.3+mc1.20.1")!!)

    modCompileOnly("maven.modrinth:touhoulittlemaid-orihime:0.6.2-forge1.5.0")
    modRuntimeOnly("maven.modrinth:touhoulittlemaid-orihime:0.6.2-forge1.5.0")
    modRuntimeOnly("io.github.fabricators_of_create.Porting-Lib:base:2.3.8+1.20.1")
    runtimeOnly("org.openjdk.nashorn:nashorn-core:15.4")

    include(modImplementation("maven.modrinth:keybind-fix:1.0.0")!!)
    include(implementation("org.apache.commons:commons-math3:3.6.1")!!)
    include(implementation("com.github.FiguraMC.luaj:luaj-core:3.0.8-figura") {
        exclude("org.apache.commons", "commons-lang3")
    })!!

    include(implementation("com.github.FiguraMC.luaj:luaj-jse:3.0.8-figura") {
        exclude("org.apache.commons", "commons-lang3")
    })!!

    include(implementation("org.apache.bcel:bcel:6.6.1") {
        exclude("org.apache.commons", "commons-lang3")
    })!!

    include(implementation("com.maydaymemory:mae:1.1.4") {
        exclude("com.google.code.findbugs", "jsr305")
        exclude("it.unimi.dsi", "fastutil")
        exclude("org.joml", "joml")
    })!!

    include(modImplementation("fuzs.extensibleenums:extensibleenums-fabric:${project.property("extensibleenums_version")}")!!)

    // CuriosAPI -> Trinkets
    modImplementation("dev.emi:trinkets:3.7.1")

    // Runtime APIs used directly by the mod. Nest them so a release JAR has
    // the same built-in capabilities that Forge provides without requiring
    // users to discover undeclared libraries after a startup crash.
    include(modImplementation("teamreborn:energy:3.0.0")!!)
    include(modImplementation("com.jamieswhiteshirt:reach-entity-attributes:2.4.0")!!)
    include(modImplementation("dev.onyxstudios.cardinal-components-api:cardinal-components-base:5.2.3")!!)
    include(modImplementation("dev.onyxstudios.cardinal-components-api:cardinal-components-entity:5.2.3")!!)

    // JSR-305 (javax.annotation @ParametersAreNonnullByDefault)
    implementation("com.google.code.findbugs:jsr305:3.0.2")

    // GeckoLib
    modImplementation("software.bernie.geckolib:geckolib-fabric-1.20.1:4.4.6")

    modCompileOnly("curse.maven:controllable-317269:7943204")
    modCompileOnly("curse.maven:framework-549225:7573737")
    if (gradle.startParameter.taskNames.isEmpty() || gradle.startParameter.taskNames.any { it.endsWith("runClient") }) {
        modLocalRuntime("curse.maven:controllable-317269:7943204")
        modLocalRuntime("curse.maven:framework-549225:7573737")
        localRuntime("com.github.MrCrayfish:ControllableSDL:v2.30.12-1.1.0")
        localRuntime("org.reflections:reflections:0.10.2")
        localRuntime("org.javassist:javassist:3.29.2-GA")
    }

    // 加速渲染
    modCompileOnly("maven.modrinth:accrelatedrendering-refabricated:1.0.8-1.20.1-alpha-fabric.3")

    "modPlatformTestImplementation"("com.simibubi.create:create-fabric:6.0.8.1+build.1744-mc1.20.1")
    modCompileOnly("maven.modrinth:valkyrien-skies:1.20.1-fabric-2.4.11")
    compileOnly("org.valkyrienskies.core:api:1.1.0+cf208d8b56") { isTransitive = false }

    // Optional development runs only. Eureka also requires VS.
    if (devVS || devEureka) {
        modLocalRuntime("maven.modrinth:valkyrien-skies:1.20.1-fabric-2.4.11")
        if (devEureka) modLocalRuntime("maven.modrinth:eureka:1.20.1-fabric-1.6.3")
    }

    // Same relocated Rhino fork used by the NeoForge build.
    include(implementation(":rhino:1.8.1-SNAPSHOT")!!)

    implementation("com.eliotlash.mclib:mclib:20")

    // ApricityUI (upstream creative ammo HUD and weapon editing screen)
    include(modImplementation("com.sighs:ApricityUI-fabric-1.20.1:1.3.3-fix.1:lite")!!)

    // LumenFX
    include(modImplementation("com.kltyton.lumenfx:lumenfx-fabric-1.20.1:0.4.7")!!)
    include(modRuntimeOnly(":lumenfx-natives-linux:0.4.7")!!)

    // JEI Fabric
    modCompileOnly("mezz.jei:jei-${project.property("minecraft_version")}-fabric-api:${project.property("jei_version")}")
    modRuntimeOnly("mezz.jei:jei-${project.property("minecraft_version")}-fabric:${project.property("jei_version")}")

    modCompileOnly("com.terraformersmc:modmenu:7.2.2") { isTransitive = false }
    modRuntimeOnly("com.terraformersmc:modmenu:7.2.2") { isTransitive = false }

    // Patchouli Fabric
    modCompileOnly("vazkii.patchouli:Patchouli:1.20.1-84-FABRIC")
    modRuntimeOnly("vazkii.patchouli:Patchouli:1.20.1-84-FABRIC")

    // Cloth Config Fabric
    modImplementation("me.shedaniel.cloth:cloth-config-fabric:${project.property("cloth_config_version")}")

    // Optional integrations.
    modCompileOnly("maven.modrinth:nvQzSEkH:oJx1UoWN") // Jade 11.12.3 Fabric
    modCompileOnly("maven.modrinth:tacz-refabricated:1.0.1-forge1.2.0-hotfix+mc1.20.1")
    modLocalRuntime("maven.modrinth:tacz-refabricated:1.0.1-forge1.2.0-hotfix+mc1.20.1")
    modCompileOnly("maven.modrinth:lhGA9TYQ:WbL7MStR") // Architectury API 9.2.14 Fabric
    modCompileOnly("maven.modrinth:sk9knFPE:MLIu0Tct") // Rhino 2001.2.3-build.10 Fabric
    modCompileOnly("maven.modrinth:umyGl7zF:kPLHkyoJ") // KubeJS 2001.6.5-build.16 Fabric

    modApi("fuzs.forgeconfigapiport:forgeconfigapiport-fabric:8.0.3")

    // Optional client compatibility, compiled against the Fabric artifact.
    modCompileOnly("maven.modrinth:fYYSAh4R:ncXw8tDz") // Real Camera 0.7.4 Fabric
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.named<ProcessResources>("processResources") {
    val legacyTagPathSegments = mapOf(
        "block" to "blocks",
        "entity_type" to "entity_types",
        "item" to "items"
    )
    val replaceProperties = mapOf(
        "version" to project.version.toString(),
        "minecraft_version" to project.property("minecraft_version"),
        "loader_version" to project.property("loader_version"),
        "spark_core_version" to project.property("spark_core_version"),
        "fabric_api_version" to project.property("fabric_api_version"),
        "fabric_kotlin_version" to project.property("fabric_kotlin_version"),
        "mod_id" to project.property("mod_id"),
        "mod_name" to project.property("mod_name"),
        "mod_license" to project.property("mod_license"),
        "mod_version" to project.property("mod_version"),
        "mod_authors" to project.property("mod_authors"),
        "mod_description" to project.property("mod_description")
    )

    inputs.properties(replaceProperties)

    eachFile {
        val parts = path.split("/")
        if (parts.size > 3 && parts[0] == "data") {
            if (parts[2] == "tags") {
                val replacement = parts.getOrNull(3)?.let(legacyTagPathSegments::get)
                if (replacement != null) {
                    path = (parts.take(3) + replacement + parts.drop(4)).joinToString("/")
                }
            }
        }
    }

    filesMatching(listOf("fabric.mod.json", "pack.mcmeta")) {
        expand(replaceProperties)
    }
}

tasks.named<Jar>("jar") {
    from("COPYING", "COPYING.LESSER")

    manifest {
        attributes(
            "Specification-Title" to project.property("mod_id").toString(),
            "Specification-Vendor" to project.property("mod_authors").toString(),
            "Specification-Version" to "1",
            "Implementation-Title" to project.name,
            "Implementation-Version" to project.version.toString(),
            "Implementation-Vendor" to project.property("mod_authors").toString(),
            "Implementation-Timestamp" to Instant.now().toString()
        )
    }
}

java {
    withSourcesJar()
}

kotlin {
    jvmToolchain(17)
    sourceSets.named("main") {
        kotlin.srcDirs("src/main/kotlin", "src/main/java")
    }
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}

tasks.named("runGameTestServer") {
    dependsOn(platformTest.classesTaskName, preparePlatformTest)
}

// Ensure the addon source set is built before a development run.
tasks.matching { it.name in listOf("runClient", "runServer", "runData", "runGameTest", "runGameTestServer") }
    .configureEach {
        dependsOn(loaderTest.classesTaskName, loaderTest.processResourcesTaskName)
    }
