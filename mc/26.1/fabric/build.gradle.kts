// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    // Minecraft is unobfuscated from 26.1, so the plain (non-remapping) Loom plugin is used.
    id("net.fabricmc.fabric-loom") version "1.19.7"
}

/** `-Presincontroller.mc.26.1=26.1.1` builds and runs this layer against another version of its range, to test it. */
val mc = providers.gradleProperty("resincontroller.mc.26.1").getOrElse("26.1.2")
/** Every Minecraft version this jar runs on, as the launcher reads them from the file name. */
val mcList = "26.1-26.1.1-26.1.2"

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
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
    maven("https://maven.terraformersmc.com/releases/") { name = "TerraformersMC" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    implementation("net.fabricmc:fabric-loader:0.20.1")
    // Optional: the settings button in Mod Menu. Not needed to run.
    compileOnly("com.terraformersmc:modmenu:18.0.2") { isTransitive = false }
}

tasks.processResources {
    val props = mapOf("version" to project.version, "mc" to mc)
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

tasks.jar {
    archiveFileName = "ResinController-${project.version}-fabric-$mcList.jar"
}
