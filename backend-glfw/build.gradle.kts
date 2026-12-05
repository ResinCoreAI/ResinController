// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    `java-library`
}

base { archivesName = "resincontroller-backend-glfw" }

tasks.withType<JavaCompile>().configureEach {
    options.release = 8
    options.compilerArgs.add("-Xlint:-options")
}

val lwjgl = providers.gradleProperty("lwjgl_version").get()

dependencies {
    api(project(":core"))
    // Minecraft ships LWJGL; the backend only compiles against it.
    compileOnly("org.lwjgl:lwjgl:$lwjgl")
    compileOnly("org.lwjgl:lwjgl-glfw:$lwjgl")
}
