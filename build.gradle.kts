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

val articulationLevel = providers.gradleProperty("articulationLevel").orNull?.also {
    require(it == "true") { "articulationLevel only accepts true" }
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
            articulationLevel?.let { property("spark.physics.articulation.level", it) }
            if (providers.gradleProperty("clientTestMods").orNull == "true") {
                property("fabric.addMods", files(
                    "tools/client-test/mods/controllable-fabric-1.20.1-0.21.9.jar",
                    "tools/client-test/mods/framework-fabric-1.20.1-0.8.0.jar"
                ).asPath)
            }
            configName = "SuperbWarfare Fabric Client"
            runDir = "run"

            vmArg("-XX:+IgnoreUnrecognizedVMOptions")
            vmArg("-XX:+AllowEnhancedClassRedefinition")

        }

        named("server") {
            server()
            articulationLevel?.let { property("spark.physics.articulation.level", it) }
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
    providers.gradleProperty("gameTestRunDirectory").orNull?.let { runDir = it }
    property("superbwarfare.gameTestNamespaces", providers.gradleProperty("gameTestNamespaces").getOrElse("superbwarfare"))
    articulationLevel?.let { property("spark.physics.articulation.level", it) }
    property("superbwarfare.physics.traceSteps", providers.gradleProperty("physicsTraceSteps").getOrElse("0"))
    providers.gradleProperty("physicsTestGroup").orNull?.let {
        property("superbwarfare.physics.testGroup", it)
    }
    providers.gradleProperty("physicsTraceClimb").orNull?.let {
        property("superbwarfare.physics.traceClimb", it)
    }
    property("spark.physics.terrainTraceUpdates", providers.gradleProperty("terrainTraceUpdates").getOrElse("0"))
    property("spark.physics.terrainTraceRebuilds", providers.gradleProperty("terrainTraceRebuilds").getOrElse("0"))
    property("spark.physics.terrainTraceChanges", providers.gradleProperty("terrainTraceChanges").getOrElse("0"))
    providers.gradleProperty("terrainTraceArea").orNull?.let { property("spark.physics.terrainTraceArea", it) }
    vmArg("-Xmx1G")
    vmArg("-Dfabric-api.gametest.report-file=${layout.buildDirectory.file("reports/gametest.xml").get().asFile}")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    exclude("**/ChargingStationBatteryTest*.class")
    dependsOn("runGameTest")
    providers.gradleProperty("obliqueRepeats").orNull?.let {
        require(it.toInt() in 1..16) { "obliqueRepeats must be between 1 and 16" }
        systemProperty("sbw.physics.test.obliqueRepeats", it)
    }
    providers.gradleProperty("runtimeTestIterations").orNull?.let {
        require(it.toInt() > 0) { "runtimeTestIterations must be positive" }
        systemProperty("sbw.physics.test.iterations", it)
    }
    providers.gradleProperty("runtimeRowsLibrary").orNull?.let {
        val library = file(it)
        require(library.isFile) { "Runtime row library does not exist: $library" }
        inputs.file(library).withPropertyName("runtimeRowsLibrary").withPathSensitivity(PathSensitivity.NONE)
        systemProperty("spark.physics.rows.library", library.absolutePath)
    }
    providers.gradleProperty("bulletLibrary").orNull?.let {
        val library = file(it)
        require(library.isFile) { "Bullet library does not exist: $library" }
        val hash = providers.gradleProperty("bulletSha256").orNull
            ?: error("Explicit Bullet library requires -PbulletSha256")
        inputs.file(library).withPropertyName("bulletLibrary").withPathSensitivity(PathSensitivity.NONE)
        inputs.property("bulletSha256", hash)
        systemProperty("spark.physics.bullet.library", library.absolutePath)
        systemProperty("spark.physics.bullet.sha256", hash)
    }
    providers.gradleProperty("articulationApiLibrary").orNull?.let {
        val library = file(it)
        require(library.isFile) { "Articulation API library does not exist: $library" }
        val hash = providers.gradleProperty("articulationApiSha256").orNull
            ?: error("Explicit Articulation API library requires -ParticulationApiSha256")
        inputs.file(library).withPropertyName("articulationApiLibrary").withPathSensitivity(PathSensitivity.NONE)
        inputs.property("articulationApiSha256", hash)
        systemProperty("spark.physics.articulation.api.library", library.absolutePath)
        systemProperty("spark.physics.articulation.api.sha256", hash)
    }
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
    }
}

repositories {
    mavenCentral()
    maven("https://maven.sighs.cc/repository/maven-public/") {
        name = "Sighs Maven"
        content {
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

    maven("https://maven.valkyrienskies.org/") {
        name = "ValkyrienSkies"
        content {
            includeGroup("org.valkyrienskies")
            includeGroup("org.valkyrienskies.core")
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
    ksp(project(":ksp"))
    compileOnly(project(":ksp"))

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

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
    include(modImplementation(":spark_core-fabric:${project.property("spark_core_version")}")!!)
    implementation("com.github.stephengold:Libbulletjme-Windows64:23.2.0")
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
    include(modImplementation("com.jamieswhiteshirt:reach-entity-attributes:2.4.0")!!)
    include(modImplementation("dev.onyxstudios.cardinal-components-api:cardinal-components-base:5.2.3")!!)
    include(modImplementation("dev.onyxstudios.cardinal-components-api:cardinal-components-entity:5.2.3")!!)

    // JSR-305 (javax.annotation @ParametersAreNonnullByDefault)
    implementation("com.google.code.findbugs:jsr305:3.0.2")

    // GeckoLib
    modImplementation("software.bernie.geckolib:geckolib-fabric-1.20.1:4.4.6")

    modCompileOnly("curse.maven:controllable-317269:7943204")
    modCompileOnly("curse.maven:framework-549225:7573737")

    // 加速渲染
    modCompileOnly("maven.modrinth:accrelatedrendering-refabricated:1.0.8-1.20.1-alpha-fabric.3")

    // Valkyrien Skies (optional at runtime, compile-only API)
    compileOnly("org.valkyrienskies.core:api:1.1.0+cf208d8b56") {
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

    implementation("com.eliotlash.mclib:mclib:20")

    // ApricityUI (upstream creative ammo HUD and weapon editing screen)
    include(modImplementation("maven.modrinth:UfPdUeGy:X6qtRnld")!!)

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
    for (namespace in listOf(
        "sbw_physics_right_pivot", "sbw_physics_left_pivot",
        "sbw_physics_forward_seconds", "sbw_physics_reverse_seconds", "sbw_physics_right_seconds",
        "sbw_physics_left_seconds", "sbw_physics_right_pivot_seconds", "sbw_physics_left_pivot_seconds",
        "sbw_physics_brake_seconds", "sbw_physics_coast_seconds", "sbw_physics_closed_belt", "sbw_physics_closed_belt_fast",
        "sbw_physics_closed_belt_maneuvers", "sbw_physics_closed_belt_slope",
        "sbw_physics_long_drive", "sbw_physics_long_soak", "sbw_physics_structure", "sbw_physics_multibody",
        "sbw_physics_animated_belt", "sbw_physics_wheeled", "sbw_physics_drone", "sbw_physics_all_extra",
        "superbwarfare_physics", "sbw_physics_parked_creep", "sbw_physics_entity_park"
    )) {
        from("src/main/resources/data/superbwarfare/structures/empty.nbt") {
            into("data/$namespace/structures")
        }
    }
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

// Opt-in loaded endpoint experiments share Core's test-only JNI fixture and SBW's terrain/ownership kernel.
val trackedEndpointTest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + configurations.testRuntimeClasspath.get()
    runtimeClasspath += output + compileClasspath
    providers.gradleProperty("endpointProofSources").orNull?.let { java.srcDir(it) }
}
configurations[trackedEndpointTest.implementationConfigurationName]
    .extendsFrom(configurations.testImplementation.get())
configurations[trackedEndpointTest.runtimeOnlyConfigurationName]
    .extendsFrom(configurations.testRuntimeOnly.get())
tasks.named<JavaCompile>(trackedEndpointTest.compileJavaTaskName) {
    doFirst {
        require(providers.gradleProperty("endpointProofSources").isPresent) {
            "Set -PendpointProofSources to Core's src/nativeExtensionTest/java directory"
        }
    }
}
tasks.register<Test>("trackedEndpointTest") {
    testClassesDirs = trackedEndpointTest.output.classesDirs
    classpath = trackedEndpointTest.runtimeClasspath
    useJUnitPlatform()
    providers.gradleProperty("endpointProofLibrary").orNull?.let {
        inputs.file(it)
            .withPropertyName("endpointProofLibrary")
            .withPathSensitivity(PathSensitivity.NONE)
        systemProperty("spark.physics.endpointProof.library", file(it).absolutePath)
    }
    filter {
        includeTestsMatching("*TrackedCornerExitNativeTest")
        includeTestsMatching("*TrackedTangentLoadedNativeTest")
        includeTestsMatching("*TrackedArticulatedLoadNativeTest")
        includeTestsMatching("*TrackedDualSideLoadNativeTest")
        includeTestsMatching("*TrackedJoinedIntervalsNativeTest")
    }
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
    }
}

// Upstream pure math & skeleton regression checks
val checkDirectAim by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.atsuishio.superbwarfare.entity.vehicle.turret.DirectAimMathTestKt")
}
tasks.check { dependsOn(checkDirectAim) }

val checkVehicleSkeleton by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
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

// Ensure the addon source set is built before a development run.
tasks.matching { it.name in listOf("runClient", "runServer", "runData", "runGameTest") }
    .configureEach {
        dependsOn(loaderTest.classesTaskName, loaderTest.processResourcesTaskName)
    }
