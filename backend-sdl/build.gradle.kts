// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    `java-library`
}

base { archivesName = "resincontroller-backend-sdl" }

tasks.withType<JavaCompile>().configureEach {
    options.release = 8
    options.compilerArgs.add("-Xlint:-options")
}

// Minecraft 26.3 and later ship LWJGL's SDL3 bindings instead of GLFW; the backend only compiles against them.
val lwjglSdl = "3.4.3"

dependencies {
    api(project(":core"))
    compileOnly("org.lwjgl:lwjgl:$lwjglSdl")
    compileOnly("org.lwjgl:lwjgl-sdl:$lwjglSdl")
}
