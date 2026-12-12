// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
import java.util.Properties

// The mod version and group come from the main build's gradle.properties, so both builds always agree.
val main = Properties().apply { rootDir.resolve("../gradle.properties").inputStream().use { load(it) } }

subprojects {
    group = main.getProperty("maven_group")
    version = main.getProperty("mod_version")
    extra["mod_id"] = main.getProperty("mod_id")

    repositories {
        // MCP mappings only from Forge's maven (another mirror Unimined knows answers 500, which fails the build).
        exclusiveContent {
            forRepository {
                maven("https://maven.minecraftforge.net/") {
                    name = "ForgeMcp"
                    metadataSources { mavenPom(); artifact() }
                }
            }
            filter { includeGroup("de.oceanlabs.mcp") }
        }
        mavenCentral()
        // The LiteLoader mirror Unimined adds answers 500 (not 404), which fails resolution instead of moving on to
        // the next repository: never ask it. Everything it would serve is on Forge's maven or Maven Central.
        all {
            if (this is MavenArtifactRepository && url.host == "dl.liteloader.com") {
                content { excludeGroupByRegex(".*") }
            }
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    tasks.withType<Jar>().matching { it.name == "jar" }.configureEach {
        from(rootDir.resolve("../LICENSE")) { rename { "LICENSE_ResinController" } }
    }
}
