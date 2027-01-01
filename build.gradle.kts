plugins {
    idea
    id("java-library")
    id("fabric-loom")
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    `maven-publish`
}

tasks.named<Wrapper>("wrapper") {
    distributionType = Wrapper.DistributionType.BIN
}

version = "${project.property("minecraft_version")}-${project.property("mod_version")}"
group = "com.atsuishio.superbwarfare"

repositories {
    mavenCentral()
    mavenLocal()

    flatDir {
        dirs("libs")
    }

    maven("https://maven.fabricmc.net/")

    maven {
        name = "ParchmentMC"
        url = uri("https://maven.parchmentmc.org")
    }

    maven("https://maven.terraformersmc.com/") {
        name = "Terraformers"
    }

    maven("https://maven.shedaniel.me") {
        name = "Shedaniel"
    }

    maven("https://maven.ryanhcode.dev/releases") {
        name = "RyanHCode"
    }

    maven("https://maven.ladysnake.org/releases") {
        name = "Ladysnake"
        content {
            includeGroupByRegex("org\\.ladysnake.*")
        }
    }

    maven("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/") {
        name = "Fuzs Mod Resources"
    }

    maven("https://maven.createmod.net") {
        name = "Create"
    }

    maven("https://api.modrinth.com/maven") {
        name = "Modrinth"
    }

    maven("https://jitpack.io") {
        name = "JitPack"
    }

    maven("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/") {
        name = "GeckoLib"
        content {
            includeGroupByRegex("software\\.bernie.*")
            includeGroup("com.eliotlash.mclib")
        }
    }

    maven("https://maven.blamejared.com/") {
        name = "BlameJared"
        content {
            includeGroup("foundry.veil")
            includeGroup("gg.moonflower")
            includeGroup("io.github.ocelot")
            includeGroup("mezz.jei")
            includeGroup("vazkii.patchouli")
        }
    }

    maven("https://cursemaven.com") {
        content {
            includeGroup("curse.maven")
        }
    }

    maven("https://maven.sighs.cc/repository/maven-public/") {
        name = "Sighs Maven"
        content {
            includeGroup("com.kltyton.lumenfx")
            includeGroup("com.sighs")
        }
    }
}

base {
    archivesName.set(project.property("mod_id") as String)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
    withSourcesJar()
}

// 测试用插件 mod（loader test）
val loaderTest: SourceSet by sourceSets.creating {
    java.srcDir("localmod/sbwloadertest/java")
    kotlin.srcDir("localmod/sbwloadertest/kotlin")
    resources.srcDir("localmod/sbwloadertest/resources")
}

val platformTest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}

val preparePlatformTest by tasks.registering(Sync::class) {
    from("src/platformTest/fixture")
    into(layout.buildDirectory.dir("platform-test-run"))
    outputs.upToDateWhen { false }
}

loom {
    accessWidenerPath = file("src/main/resources/superbwarfare.accesswidener")
    mods {
        create(project.property("mod_id") as String).apply {
            sourceSet(sourceSets.main.get())
        }

        create("sbwloadertest").apply {
            sourceSet(loaderTest)
        }

        create("sbwplatformtest") {
            sourceSet(platformTest)
        }
    }

    runs {
        create("gameTestServer") {
            inherit(getByName("server"))
            source(platformTest)
            property("fabric-api.gametest")
            runDir("build/platform-test-run")
        }
    }
}

tasks.named("runGameTestServer") {
    dependsOn(platformTest.classesTaskName, preparePlatformTest)
}

sourceSets {
    main {
        resources {
            srcDir("src/generated/resources")
        }
    }
}

dependencies {
    include(modImplementation(":voxel_carve-fabric:1.21.1-1.4.0-fabric.1")!!)
    include(modImplementation(":spark_core-fabric:1.21.1-2.2.0-fabric.1")!!)
    modCompileOnly("curse.maven:controllable-317269:7411283")
    modCompileOnly("curse.maven:framework-549225:7263626")
    "platformTestCompileOnly"(":porting_lib_ufo:2.7.0")
    "platformTestCompileOnly"("net.createmod.ponder:ponder-fabric:1.0.82+mc1.21.1") { isTransitive = false }
    testImplementation("net.fabricmc:fabric-loader-junit:${project.property("loader_version")}")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.2")

    ksp(project(":ksp"))
    compileOnly(project(":ksp"))

    minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")

    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-${project.property("parchment_minecraft_version")}:${project.property("parchment_mappings_version")}@zip")
    })

    // loaderTest 夹具要 import @TestLoaderTarget 注解类：只给编译期可见，
    // 运行期由 superbwarfare 本体提供。
    add(loaderTest.compileOnlyConfigurationName, sourceSets.main.get().output)
    localRuntime(loaderTest.output)

    modImplementation("net.fabricmc:fabric-loader:0.19.5")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${project.property("fabric_kotlin_version")}")
    modImplementation("software.bernie.geckolib:geckolib-fabric-1.21.1:4.7.5")
    modImplementation("dev.emi:trinkets:${project.property("trinkets_version")}")
    modImplementation("me.shedaniel.cloth:cloth-config-fabric:15.0.140")

    include(modImplementation(":simplebedrockmodel-fabric:2.6.4+mc1.21.1")!!)
    include(modImplementation("maven.modrinth:keybind-fix-plus:2.0.0")!!)

    modCompileOnly("curse.maven:create-reforged-unofficial-1750664:10363096")
    productionRuntimeMods("curse.maven:create-reforged-unofficial-1750664:10363096")
    modLocalRuntime("maven.modrinth:architectury-api:13.0.12+fabric")
    modCompileOnly("dev.ryanhcode.sable:sable-fabric-1.21.1:2.0.6")
    modCompileOnly("dev.ryanhcode.sable:sable-sable_rapier-1.21.1:2.0.6")
    compileOnly("dev.ryanhcode.sable-companion:sable-companion-common-${project.property("parchment_minecraft_version")}:${project.property("sable_companion_version")}")
    modCompileOnly("curse.maven:create-aeronautics-unofficial-1792803:10363098")
    if (!project.gradle.startParameter.taskNames.any { it.contains("runData") }) {
        modLocalRuntime("dev.ryanhcode.sable:sable-fabric-1.21.1:2.0.6")
        productionRuntimeMods("curse.maven:create-aeronautics-unofficial-1792803:10363098")
    }

    implementation("org.ywzj:rhino:1.8.1-SNAPSHOT")
    include("org.ywzj:rhino:1.8.1-SNAPSHOT")

    modCompileOnly("mezz.jei:jei-1.21.1-fabric-api:${project.property("jei_version")}")
    modRuntimeOnly("mezz.jei:jei-1.21.1-fabric:${project.property("jei_version")}")

    modCompileOnly("com.terraformersmc:modmenu:11.0.5")
    modRuntimeOnly("com.terraformersmc:modmenu:11.0.5")

    modImplementation("curse.maven:jade-324717:6291517")

    //modCompileOnly("vazkii.patchouli:Patchouli:1.21.1-93-FABRIC")
    //modRuntimeOnly("vazkii.patchouli:Patchouli:1.21.1-93-FABRIC")

    modCompileOnly("com.github.thedeathlycow:thermoo:v4.8.0")
    modRuntimeOnly("com.github.thedeathlycow:thermoo:v4.8.0")
    modCompileOnly("maven.modrinth:1j76DVHU:PFmhVjJo")
    modRuntimeOnly("maven.modrinth:1j76DVHU:PFmhVjJo")
    runtimeOnly("org.apache.commons:commons-math3:3.6.1")
    runtimeOnly("com.github.FiguraMC.luaj:luaj-core:3.0.8-figura")
    runtimeOnly("com.github.FiguraMC.luaj:luaj-jse:3.0.8-figura")
    runtimeOnly("org.apache.bcel:bcel:6.6.1")
    modCompileOnly("maven.modrinth:touhoulittlemaid-orihime:0.8.3-neo1.5.3+mc1.21.1")
    modRuntimeOnly("maven.modrinth:touhoulittlemaid-orihime:0.8.3-neo1.5.3+mc1.21.1")
    runtimeOnly("org.openjdk.nashorn:nashorn-core:15.4")

    include(modImplementation("fuzs.extensibleenums:extensibleenums-fabric:${project.property("extensibleenums_version")}")!!)
    include(modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-base:${property("cardinal_components_version")}")!!)
    include(modImplementation("org.ladysnake.cardinal-components-api:cardinal-components-entity:${property("cardinal_components_version")}")!!)
    include(modApi("teamreborn:energy:4.1.0")!!)
    modImplementation("curse.maven:better-combat-by-daedelus-639842:6532547")
    modImplementation("maven.modrinth:playeranimator:2.0.4+1.21.1-fabric")
    modCompileOnly("curse.maven:real-camera-851574:${project.property("real_camera_id")}")
    modImplementation("curse.maven:net-music-978569:6838604")
    modApi("fuzs.forgeconfigapiport:forgeconfigapiport-fabric:21.1.6")

    compileOnly("com.google.code.findbugs:jsr305:3.0.2")
    runtimeOnly("com.google.code.findbugs:jsr305:3.0.2")

    implementation("com.maydaymemory:mae:1.1.4") {
        exclude("com.google.code.gson", "gson")
        exclude("com.google.code.findbugs", "jsr305")
        exclude("it.unimi.dsi", "fastutil")
        exclude("org.joml", "joml")
    }
    include("com.maydaymemory:mae:1.1.4")

    // AUI
    include(modImplementation("com.sighs:ApricityUI-fabric-1.21.1:1.3.3-fix.1:lite")!!)

    include(modImplementation("com.kltyton.lumenfx:lumenfx-fabric-1.21.1:0.4.7")!!)
    include(modRuntimeOnly(":lumenfx-natives-linux:0.4.7")!!)

    modCompileOnly("maven.modrinth:accrelatedrendering-refabricated:1.0.11-1.21.1-alpha-fabric.1")
}

fabricApi {
    configureDataGeneration {
        outputDirectory = file("src/generated/resources")
    }
}

tasks.withType<JavaExec>().configureEach {
    systemProperty("fabric.addMods", configurations.productionRuntimeMods.get().asPath)
}

tasks.withType<ProcessResources> {
    duplicatesStrategy = DuplicatesStrategy.WARN
    val properties = mapOf(
        "version" to project.version,
        "minecraft_version" to project.property("minecraft_version"),
        "loader_version" to project.property("loader_version"),
        "fabric_version" to project.property("fabric_version"),
        "mod_id" to project.property("mod_id"),
        "mod_name" to project.property("mod_name"),
        "mod_license" to project.property("mod_license"),
        "mod_version" to project.property("mod_version"),
        "mod_authors" to project.property("mod_authors"),
        "mod_description" to project.property("mod_description")
    )

    inputs.properties(properties)

    filesMatching("fabric.mod.json") {
        expand(properties)
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
    repositories {
        maven {
            url = uri("file://${project.projectDir}/repo")
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

kotlin {
    jvmToolchain(21)
    sourceSets {
        named("main") {
            kotlin.srcDirs("src/main/kotlin", "src/main/java")
        }
    }
}

// 统一所有 Copy 类任务（processResources / generateModMetadata / jar 等）的过滤字符集。
// filteringCharset 默认取 Gradle daemon JVM 的默认字符集（命令行可能是 GBK，IDEA 里是 UTF-8），
// 环境一换就会让任务输入指纹变化，导致没改文件也触发全量重跑，因此显式固定为 UTF-8。
allprojects {
    tasks.withType<AbstractCopyTask>().configureEach {
        filteringCharset = "UTF-8"
    }
}

// IDEA no longer automatically downloads sources/javadoc jars for dependencies, so we need to explicitly enable the behavior.
idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "3g"
    dependsOn(tasks.generateRemapClasspath)
    systemProperty("fabric.remapClasspathFile", tasks.generateRemapClasspath.get().remapClasspathFile.get().asFile)
    systemProperty("fabric.addMods", configurations.productionRuntimeMods.get().asPath)
    systemProperty("sbw.projectDir", projectDir.absolutePath)
    inputs.dir("docs/vehicle-physics/templates")
}
