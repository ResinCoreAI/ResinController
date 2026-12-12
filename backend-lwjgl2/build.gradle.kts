// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// Built by the legacy build (../legacy). Java 8 against LWJGL 2, JInput and JNA, all compile-only:
// Minecraft 1.8.9 - 1.12.2 ships them.
plugins {
    `java-library`
}

base { archivesName = "resincontroller-backend-lwjgl2" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

sourceSets.main {
    java.srcDir("../core/src/main/java")
    java.exclude("ai/resincore/resincontroller/core/ui/SystemKeyboard.java")
}

dependencies {
    compileOnly("org.lwjgl.lwjgl:lwjgl:2.9.4-nightly-20150209")
    compileOnly("net.java.jinput:jinput:2.0.5")
    // 1.8.9 ships JNA 3.4.0 and 1.12.2 JNA 4.4.0: only API both have is used.
    compileOnly("net.java.dev.jna:jna:3.4.0")
}

repositories {
    maven("https://libraries.minecraft.net/") { name = "Mojang" }
}
