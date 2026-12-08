plugins {
    base
    id("dev.yumi.gradle.licenser")
}

group = "io.github.toxicity188.lexel"
version = providers.gradleProperty("project_version").get()

license {
    rule(file("LICENSE_HEADER"))
    registerTasks("sources", fileTree(rootDir) {
        include("*/src/*/java/**/*.java", "verification/consumer/src/*/java/**/*.java")
    })
}
