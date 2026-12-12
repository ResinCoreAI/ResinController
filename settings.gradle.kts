// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
        maven("https://maven.architectury.dev/") { name = "Architectury" }
        maven("https://maven.minecraftforge.net/") { name = "Forge" }
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "resincontroller"

// Loader- and version-independent code, Java 8 bytecode so the legacy layers can reuse it.
include("core")
include("backend-glfw")
include("backend-sdl")

// One folder per Minecraft version: common/ holds the Mojang-named code shared by its loaders,
// each loader folder is a thin layer around it.
fun target(mc: String, loader: String) {
    val name = "mc-$mc-$loader"
    include(name)
    project(":$name").projectDir = file("mc/$mc/$loader")
}
target("1.16.5", "fabric")
target("1.16.5", "forge")
target("1.18.2", "fabric")
target("1.18.2", "forge")
target("1.19.2", "fabric")
target("1.19.2", "forge")
target("1.19.4", "fabric")
target("1.19.4", "forge")
target("1.20.1", "fabric")
target("1.20.1", "forge")
target("1.20.2", "fabric")
target("1.20.2", "neoforge")
target("1.20.2", "forge")
target("1.20.4", "fabric")
target("1.20.4", "neoforge")
target("1.20.4", "forge")
target("1.20.6", "fabric")
target("1.20.6", "neoforge")
target("1.20.6", "forge")
target("1.21.1", "fabric")
target("1.21.1", "neoforge")
target("1.21.1", "forge")
target("1.21.3", "fabric")
target("1.21.3", "neoforge")
target("1.21.3", "forge")
target("1.21.4", "fabric")
target("1.21.4", "neoforge")
target("1.21.4", "forge")
target("1.21.5", "fabric")
target("1.21.5", "neoforge")
target("1.21.5", "forge")
target("1.21.8", "fabric")
target("1.21.8", "neoforge")
target("1.21.8", "forge")
target("1.21.10", "fabric")
target("1.21.10", "neoforge")
target("1.21.10", "forge")
target("1.21.11", "fabric")
target("1.21.11", "neoforge")
target("1.21.11", "forge")
target("26.1", "fabric")
target("26.1", "neoforge")
target("26.2", "fabric")
target("26.2", "neoforge")
target("26.3", "fabric")
target("26.3", "neoforge")
target("26.4", "fabric")
target("26.4", "neoforge")
