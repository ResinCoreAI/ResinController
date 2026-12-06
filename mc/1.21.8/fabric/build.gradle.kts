// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.19.7"
}

/** `-Presincontroller.mc.1.21.8=1.21.6` builds and runs this layer against another version of its range, to test it. */
val mc = providers.gradleProperty("resincontroller.mc.1.21.8").getOrElse("1.21.8")
/** Every Minecraft version this jar runs on, as the launcher reads them from the file name. */
val mcList = "1.21.6-1.21.7-1.21.8"

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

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
    maven("https://maven.terraformersmc.com/releases/") { name = "TerraformersMC" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:0.16.14")
    // Optional: the settings button in Mod Menu. Not needed to run.
    modCompileOnly("com.terraformersmc:modmenu:15.0.2") { isTransitive = false }
}

tasks.processResources {
    val props = mapOf("version" to project.version, "mc" to mc)
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

tasks.remapJar {
    archiveFileName = "ResinController-${project.version}-fabric-$mcList.jar"
}
