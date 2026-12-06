// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    `java-library`
}

base { archivesName = "resincontroller-core" }

// Java 8 bytecode: the same core runs on legacy Forge (1.7.10 - 1.12.2) and modern versions.
tasks.withType<JavaCompile>().configureEach {
    options.release = 8
    options.compilerArgs.add("-Xlint:-options")
}

val lwjgl = providers.gradleProperty("lwjgl_version").get()

dependencies {
    // Only for reading the Windows input languages; Minecraft ships LWJGL, and the class that uses it is optional.
    compileOnly("org.lwjgl:lwjgl:$lwjgl")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    systemProperty("glyphs.out", layout.buildDirectory.file("glyphs.png").get().asFile.path)
}
