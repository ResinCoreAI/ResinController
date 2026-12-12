// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    // ModDevGradle only supports NeoForge 21 and newer, so the 1.20.x NeoForge layers build with Architectury Loom
    // (loom.platform=neoforge in this folder's gradle.properties), like the Forge layers.
    id("dev.architectury.loom") version "1.13-SNAPSHOT"
}

val mc = "1.20.6"
/** Every Minecraft version this jar runs on, as the launcher reads them from the file name. */
val mcList = "1.20.5-1.20.6"

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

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
            runDir = "run"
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
    maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-$mc:2024.06.16@zip")
    })
    "neoForge"("net.neoforged:neoforge:20.6.144")
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
}

tasks.remapJar {
    archiveFileName = "ResinController-${project.version}-neoforge-$mcList.jar"
}
