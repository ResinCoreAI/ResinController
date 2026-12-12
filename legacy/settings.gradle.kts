// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// The LWJGL 2 family (Minecraft 1.8.9 - 1.12.2), built with Unimined as a build of its own: Unimined's plugin
// classpath stays apart from Loom and ModDevGradle in the main build, and nothing there has to change.
// It has its own wrapper (Gradle 8.11 with Unimined 1.4): cd legacy; ./gradlew build
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.wagyourtail.xyz/releases/") { name = "WagYourTail" }
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.minecraftforge.net/") { name = "Forge" }
    }
}

rootProject.name = "resincontroller-legacy"

// LWJGL 2 gamepads (JInput through org.lwjgl.input.Controllers, XInput through JNA), Java 8.
include("backend-lwjgl2")
project(":backend-lwjgl2").projectDir = file("../backend-lwjgl2")

fun target(mc: String, loader: String) {
    val name = "mc-$mc-$loader"
    include(name)
    project(":$name").projectDir = file("../mc/$mc/$loader")
}

target("1.12.2", "forge")
target("1.12.2", "fabric")
target("1.8.9", "forge")
target("1.8.9", "fabric")
