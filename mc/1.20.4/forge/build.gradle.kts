// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    // Architectury Loom builds Forge mods with Mojang names; loom.platform=forge is in this folder's gradle.properties.
    id("dev.architectury.loom") version "1.13-SNAPSHOT"
}

val mc = "1.20.4"
val mcList = "1.20.3-1.20.4"

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(17)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

sourceSets.main {
    java.srcDir("../../../core/src/main/java")
    resources.srcDir("../../../core/src/main/resources")
    java.srcDir("../../../backend-glfw/src/main/java")
    java.srcDir("../common/src/main/java")
    resources.srcDir("../common/src/main/resources")
}

loom {
    forge {
        mixinConfig("resincontroller.mixins.json")
    }
    runs {
        named("client") {
            ideConfigGenerated(false)
            runDir = "run"
            if (providers.gradleProperty("resincontroller.test").isPresent) {
                vmArg("-Dresincontroller.test=true")
            }
        }
        named("server") { ideConfigGenerated(false) }
    }
}

repositories {
    maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
    maven("https://maven.minecraftforge.net/") { name = "Forge" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-$mc:2024.04.14@zip")
    })
    "forge"("net.minecraftforge:forge:$mc-49.1.10")
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("META-INF/mods.toml") { expand(props) }
}

tasks.remapJar {
    archiveFileName = "ResinController-${project.version}-forge-$mcList.jar"
}

// Something on the classpath asks for jopt-simple 6.0-alpha-3, whose module name Forge's launcher doesn't know;
// Forge itself needs 5.0.4.
// Loom's own log4j helper exports the same package as Forge's console appender, which Forge's module layer refuses.
configurations.all {
    resolutionStrategy.force("net.sf.jopt-simple:jopt-simple:5.0.4")
    exclude(group = "net.fabricmc", module = "fabric-log4j-util")
}
