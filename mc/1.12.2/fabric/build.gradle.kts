// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// Legacy Fabric 1.12.2, built by the legacy build (../../../legacy) with Unimined 1.4. The shared code is written in MCP
// names, so this layer uses MCP names in dev too; the jar is remapped to Legacy Fabric's intermediary names.
plugins {
    id("xyz.wagyourtail.unimined") version "1.4.1"
}

extra["mc"] = "1.12.2"
extra["loader"] = "fabric"
val fabricLoader = "0.16.14"
extra["fabricLoader"] = fabricLoader

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

sourceSets.main {
    java.srcDir("../../../core/src/main/java")
    java.exclude("ai/resincore/resincontroller/core/ui/SystemKeyboard.java")
    java.srcDir("../../../backend-lwjgl2/src/main/java")
    java.srcDir("../common/src/main/java")
    resources.srcDir("../common/src/main/resources")
}

repositories {
    maven("https://maven.legacyfabric.net/") { name = "LegacyFabric" }
    maven("https://maven.fabricmc.net/") { name = "Fabric" }
}

unimined.minecraft {
    version("1.12.2")
    mappings {
        legacyIntermediary()
        searge()
        mcp("stable", "39-1.12")
    }
    legacyFabric {
        loader(fabricLoader)
    }
}

apply(from = "../../../legacy/cell.gradle.kts")
