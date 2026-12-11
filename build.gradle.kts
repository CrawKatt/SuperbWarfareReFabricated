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
}

loom {
    accessWidenerPath.set(file("src/main/resources/superbwarfare.accesswidener"))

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
    }

    runs {
        configureEach {
            property("mixin.dumpTargetOnFailure", "true")
        }

        named("client") {
            client()
            configName = "SuperbWarfare Fabric Client"
            runDir = "run"

            vmArg("-XX:+IgnoreUnrecognizedVMOptions")
            vmArg("-XX:+AllowEnhancedClassRedefinition")

        }

        named("server") {
            server()
            configName = "SuperbWarfare Fabric Server"
            runDir = "run"

            //property("geckolib.disable_examples", "true")
        }

        create("data") {
            inherit(named("client").get())
            name("Data Generation")
            runDir("run")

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

repositories {
    mavenCentral()
    maven("https://maven.isxander.dev/releases") {
        content {
            includeGroup("dev.isxander")
        }
    }
    maven("https://maven.quiltmc.org/repository/release/") {
        content {
            includeGroup("org.quiltmc.parsers")
        }
    }
    mavenLocal()
    mavenCentral()
    maven {
        url = uri("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/")
    }
    maven {
        url = uri("https://maven.createmod.net")
    }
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

    maven("https://maven.valkyrienskies.org/") {
        name = "ValkyrienSkies"
        content {
            includeGroup("org.valkyrienskies")
            includeGroup("org.valkyrienskies.core")
        }
    }

    maven("https://maven.createmod.net/") {
        name = "CreateMod"
        content {
            includeGroup("net.createmod.ponder")
            includeGroup("dev.engine-room.flywheel")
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
    // Match Minecraft 1.20.1's math library for standalone direct-aim regression checks.
    testImplementation("org.joml:joml:1.10.5")
    testImplementation("com.google.code.gson:gson:2.10.1")

    ksp(project(":ksp"))
    compileOnly(project(":ksp"))

    minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")

    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-1.20.1:2023.09.03@zip")
    })
    // The addon compiles against the host annotation; the host supplies it at runtime.
    add(loaderTest.compileOnlyConfigurationName, sourceSets.main.get().output)
    add("localRuntime", loaderTest.output)

    modImplementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${project.property("fabric_kotlin_version")}")

    // Built from the local SimpleBedrockModel-Fabric@7ac7481 (the upstream JitPack build is broken).
    include(modImplementation(":simplebedrockmodel-fabric:2.6.0+mc1.20.1")!!)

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
    include(modImplementation("dev.onyxstudios.cardinal-components-api:cardinal-components-base:5.2.3")!!)
    include(modImplementation("dev.onyxstudios.cardinal-components-api:cardinal-components-entity:5.2.3")!!)

    // JSR-305 (javax.annotation @ParametersAreNonnullByDefault)
    implementation("com.google.code.findbugs:jsr305:3.0.2")

    // GeckoLib
    modImplementation("software.bernie.geckolib:geckolib-fabric-1.20.1:4.4.6")

    modCompileOnly("dev.isxander:controlify:2.0.4+1.20.1-fabric") { isTransitive = false }
    modCompileOnly("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-fabric") { isTransitive = false }
    if (!project.gradle.startParameter.taskNames.any { it.contains("runServer") }) {
        modLocalRuntime("dev.isxander:controlify:2.0.4+1.20.1-fabric") { isTransitive = false }
        modLocalRuntime("dev.isxander:yet-another-config-lib:3.6.6+1.20.1-fabric") { isTransitive = false }

        // Loom drops nested JARs from mod metadata when remapping development dependencies.
        localRuntime("org.hid4java:hid4java:0.8.0") { isTransitive = false }
        localRuntime("dev.isxander:libsdl4j:3.1.9.075c033-66")
        localRuntime("dev.isxander:steamdeck4j:1.1.7") { isTransitive = false }
        localRuntime("org.quiltmc.parsers:json:0.3.0")
        localRuntime("org.quiltmc.parsers:gson:0.2.1")
        localRuntime("com.twelvemonkeys.imageio:imageio-webp:3.12.0")
    }

    // 加速渲染
    modCompileOnly("maven.modrinth:accrelatedrendering-refabricated:1.0.8-1.20.1-alpha-fabric.3")

    // Valkyrien Skies (optional at runtime, compile-only API)
    modCompileOnly("org.valkyrienskies.core:api:1.1.0+") {
        exclude("org.joml", "joml")
    }
    // The VS2 mod artifact (contains org.valkyrienskies.mod.* API + shaded vs-core).
    // Latest release for MC 1.20.x on maven.valkyrienskies.org (artifact suffix "-120" = 1.20.x line).
    // Non-transitive: its runtime deps (create-fabric etc.) are irrelevant for compilation,
    // and vs-core/joml are already shaded inside the jar.
    modCompileOnly("org.valkyrienskies:valkyrienskies-120-fabric:2.4.13+a22354cf66") {
        isTransitive = false
    }

    // Same relocated Rhino fork used by the NeoForge build.
    include(implementation(":rhino:1.8.1-SNAPSHOT")!!)

    // Ponder (bundled, same as upstream jij's the Forge variant)
    include(modImplementation("net.createmod.ponder:Ponder-Fabric-${project.property("minecraft_version")}:${project.property("ponder_version")}")!!)
    implementation("com.eliotlash.mclib:mclib:20")

    // ApricityUI (upstream creative ammo HUD and weapon editing screen)
    include(modImplementation("maven.modrinth:UfPdUeGy:X6qtRnld")!!)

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

// Pure math regression checks, without bootstrapping Minecraft or a test framework.
val checkDirectAim by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.turret.DirectAimMathTestKt")
}
tasks.check { dependsOn(checkDirectAim) }

val checkVehicleSkeleton by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    // Use the same remapped SBM/MAE dependencies as production; the test rejects client classes.
    classpath += sourceSets.main.get().compileClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.model.VehicleSkeletonTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleSkeleton) }

val checkVehicleShotPose by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleShotPoseValidationTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleShotPose) }

val checkVehicleSeatBone by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath + sourceSets.main.get().compileClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.model.VehicleSeatBoneTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleSeatBone) }

val checkVehicleDismountBone by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath + sourceSets.main.get().compileClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.model.VehicleDismountBoneTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleDismountBone) }

val checkVehicleCameraBone by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath + sourceSets.main.get().compileClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.model.VehicleCameraBoneTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleCameraBone) }

val checkVehicleShootPosBone by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath + sourceSets.main.get().compileClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.model.VehicleShootPosBoneTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleShootPosBone) }

val checkVehicleCrawlSpace by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleCrawlSpaceTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleCrawlSpace) }

val checkVehicleCrushResponse by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleCrushResponseTestKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}
tasks.check { dependsOn(checkVehicleCrushResponse) }

// Ensure the addon source set is built before a development run.
tasks.matching { it.name in listOf("runClient", "runServer", "runData", "runGameTest") }
    .configureEach {
        dependsOn(loaderTest.classesTaskName, loaderTest.processResourcesTaskName)
    }
