// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
plugins {
    id("net.neoforged.moddev")
}

val mc = "1.21.8"
val mcList = "1.21.6-1.21.7-1.21.8"

base { archivesName = "ResinController" }

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

sourceSets.main {
    java.srcDir("../../../core/src/main/java")
    resources.srcDir("../../../core/src/main/resources")
    java.srcDir("../../../backend-glfw/src/main/java")
    java.srcDir("../common/src/main/java")
    resources.srcDir("../common/src/main/resources")
}

neoForge {
    version = "21.8.57"
    runs {
        create("client") {
            client()
            gameDirectory = file("run")
            if (providers.gradleProperty("resincontroller.test").isPresent) {
                jvmArguments.add("-Dresincontroller.test=true")
            }
            providers.gradleProperty("resincontroller.args").orNull?.split(" ")?.filter { it.isNotBlank() }?.let { jvmArguments.addAll(it) }
        }
    }
    mods {
        create("resincontroller") {
            sourceSet(sourceSets.main.get())
        }
    }
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
}

tasks.jar {
    archiveFileName = "ResinController-${project.version}-neoforge-$mcList.jar"
}
