// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// Shared by every legacy cell (applied from mc/<version>/<loader>/build.gradle.kts after the cell sets extra["mc"]
// and extra["loader"]): jar names, metadata versions, and the dev test run settings.
val mc = extra["mc"] as String
val loader = extra["loader"] as String
val fabricLoader = if (extra.has("fabricLoader")) extra["fabricLoader"] as String else ""

// The launcher matches the Minecraft version in the file name exactly.
tasks.named<Jar>("jar") {
    archiveClassifier.set("dev")
    // The window-hiding test agent only runs in dev test runs (from its own jar); players' jars don't need it.
    exclude("ai/resincore/resincontroller/lwjgl2/TestAgent.class", "ai/resincore/resincontroller/lwjgl2/TestWindow*.class")
}
tasks.matching { it.name == "remapJar" }.configureEach {
    // The launcher splits jar names on '-' and calls Legacy Fabric "legacyfabric" (ResinController-0.2.0-legacyfabric-1.8.9.jar).
    (this as AbstractArchiveTask).archiveFileName.set("ResinController-${project.version}-${if (loader == "fabric") "legacyfabric" else loader}-$mc.jar")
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
// A tiny Java agent that hides the game window the moment it is created (see TestAgent).
val testAgentJar = tasks.register<Jar>("testAgentJar") {
    archiveFileName.set("resincontroller-test-agent.jar")
    destinationDirectory.set(layout.buildDirectory.dir("test-agent"))
    from(project.extensions.getByType<SourceSetContainer>()["main"].output) {
        include("ai/resincore/resincontroller/lwjgl2/TestWindow*.class", "ai/resincore/resincontroller/lwjgl2/TestAgent.class")
    }
    manifest { attributes("Premain-Class" to "ai.resincore.resincontroller.lwjgl2.TestAgent") }
}
tasks.matching { it.name == "runClient" }.configureEach {
    this as JavaExec
    workingDir = runDir
    if (project.hasProperty("resincontroller.test")) {
        systemProperty("resincontroller.test", "true")
        jvmArgs("-Djava.awt.headless=true")
        dependsOn(testAgentJar)
        jvmArgs("-javaagent:" + testAgentJar.get().archiveFile.get().asFile.absolutePath)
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
