// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// Forge 1.8.9, built by the legacy build (../../../legacy) with Unimined 1.4. MCP names in dev, SRG names in the jar.
plugins {
    id("xyz.wagyourtail.unimined") version "1.4.1"
}

extra["mc"] = "1.8.9"
extra["loader"] = "forge"

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

// The core, the LWJGL 2 backend and the Minecraft code shared by both loaders of this version compile into this jar.
sourceSets.main {
    java.srcDir("../../../core/src/main/java")
    java.exclude("ai/resincore/resincontroller/core/ui/SystemKeyboard.java")
    java.srcDir("../../../backend-lwjgl2/src/main/java")
    java.srcDir("../common/src/main/java")
    resources.srcDir("../common/src/main/resources")
}

repositories {
    maven("https://maven.minecraftforge.net/") { name = "Forge" }
}

unimined.minecraft {
    version("1.8.9")
    mappings {
        searge()
        mcp("stable", "22-1.8.9")
    }
    minecraftForge {
        loader("11.15.1.2318-1.8.9")
    }
}

apply(from = "../../../legacy/cell.gradle.kts")
