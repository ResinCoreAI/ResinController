// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// Shared by every legacy cell (applied from mc/<version>/<loader>/build.gradle.kts after the cell sets extra["mc"]
// and extra["loader"]): jar names, metadata versions, and the dev test run settings.
val mc = extra["mc"] as String
val loader = extra["loader"] as String
val fabricLoader = if (extra.has("fabricLoader")) extra["fabricLoader"] as String else ""

// The launcher matches the Minecraft version in the file name exactly.
tasks.named<Jar>("jar") { archiveClassifier.set("dev") }
tasks.matching { it.name == "remapJar" }.configureEach {
    (this as AbstractArchiveTask).archiveFileName.set("ResinController-${project.version}-$loader-$mc.jar")
}

tasks.named<ProcessResources>("processResources") {
    val props = mapOf("version" to project.version.toString(), "mc" to mc, "loader" to fabricLoader)
    inputs.properties(props)
    filesMatching(listOf("mcmod.info", "fabric.mod.json")) { expand(props) }
}

/**
 * The dev client run. `-Presincontroller.test` turns on the hands-free smoke test (hidden window, scripted pad, quits
 * when done). Before each run the options keep the game silent and running when unfocused.
 */
val runDir = layout.projectDirectory.dir("run/client").asFile
tasks.matching { it.name == "runClient" }.configureEach {
    this as JavaExec
    workingDir = runDir
    if (project.hasProperty("resincontroller.test")) {
        systemProperty("resincontroller.test", "true")
        jvmArgs("-Djava.awt.headless=true")
    }
    doFirst {
        runDir.mkdirs()
        val options = runDir.resolve("options.txt")
        val lines = if (options.exists()) options.readLines().toMutableList() else mutableListOf()
        fun set(key: String, value: String) {
            lines.removeAll { it.startsWith("$key:") }
            lines.add("$key:$value")
        }
        set("soundCategory_master", "0.0")
        set("pauseOnLostFocus", "false")
        set("tutorialStep", "none")
        set("lang", "en_us")
        options.writeText(lines.joinToString("\n", postfix = "\n"))
    }
}
