// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19.7"
}

val mc = "1.16.5"
/** Every Minecraft version this jar runs on, as the launcher reads them from the file name. */
val mcList = "1.16.5"

base { archivesName = "ResinController" }

/** `-Presincontroller.quilt=true` runs the game on Quilt Loader instead, to check that the Fabric jar works there too. */
val quilt = providers.gradleProperty("resincontroller.quilt").isPresent

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

// Minecraft 1.16.5 runs on Java 8: compiled and run with JDK 8, whose javac has no --release flag and needs none.

// The core, the GLFW backend and the Minecraft code shared by every loader of this version all compile into this jar.
sourceSets.main {
    java.srcDir("../../../core/src/main/java")
    resources.srcDir("../../../core/src/main/resources")
    java.srcDir("../../../backend-glfw/src/main/java")
    java.srcDir("../common/src/main/java")
    resources.srcDir("../common/src/main/resources")
}

loom {
    runs {
        named("client") {
            ideConfigGenerated(false)
            runDir = if (quilt) "run-quilt" else "run"
            if (quilt) {
                // Loom only sets Fabric's dev properties; Quilt reads its own names.
                val loomCache = rootProject.file(".gradle/loom-cache/projects/${project.name}")
                vmArg("-Dloader.development=true")
                vmArg("-Dloader.defaultMixinRemapType=mixin")
                vmArg("-Dloader.remapClasspathFile=${loomCache.resolve("remapClasspath.txt")}")
                // The compiled classes and the resources are one mod.
                val out = layout.buildDirectory.get().asFile
                vmArg("-Dloader.classPathGroups=${out.resolve("classes/java/main")}${File.pathSeparator}${out.resolve("resources/main")}")
            }
            if (providers.gradleProperty("resincontroller.test").isPresent) {
                vmArg("-Dresincontroller.test=true")
            }
            providers.gradleProperty("resincontroller.args").orNull?.split(" ")?.filter { it.isNotBlank() }?.forEach { vmArg(it) }
        }
        named("server") { ideConfigGenerated(false) }
    }
}

repositories {
    maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
    maven("https://maven.terraformersmc.com/releases/") { name = "TerraformersMC" }
    if (quilt) maven("https://maven.quiltmc.org/repository/release/") { name = "Quilt" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-$mc:2022.03.06@zip")
    })
    if (quilt) {
        modImplementation("org.quiltmc:quilt-loader:0.30.2")
        // Loom doesn't read Quilt's installer file, so its libraries (from quilt_installer.json) are listed here.
        compileOnly("net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7")
        for (lib in listOf(
            "net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7", "org.quiltmc:quilt-json5:1.0.4+final",
            "org.ow2.asm:asm:9.10.1", "org.ow2.asm:asm-analysis:9.10.1", "org.ow2.asm:asm-commons:9.10.1",
            "org.ow2.asm:asm-tree:9.10.1", "org.ow2.asm:asm-util:9.10.1", "org.quiltmc:quilt-config:1.3.3",
            "io.github.llamalad7:mixinextras-fabric:0.5.5",
        )) runtimeOnly(lib)
    } else {
        modImplementation("net.fabricmc:fabric-loader:0.16.14")
    }
    // Optional: the settings button in Mod Menu. Not needed to run.
    modCompileOnly("com.terraformersmc:modmenu:1.16.23") { isTransitive = false }
}

tasks.processResources {
    val props = mapOf("version" to project.version, "mc" to mc)
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

tasks.remapJar {
    archiveFileName = "ResinController-${project.version}-fabric-$mcList.jar"
}
