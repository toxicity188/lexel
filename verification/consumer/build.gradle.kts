plugins { application }
repositories {
    maven {
        url = uri(layout.buildDirectory.dir("repository"))
        content { includeGroup("io.github.toxicity188.lexel") }
        if (providers.gradleProperty("pomOnly").isPresent) metadataSources {
            mavenPom()
            ignoreGradleMetadataRedirection()
        }
    }
    mavenCentral()
    maven("https://repo.redlance.org/public")
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
dependencies { implementation("io.github.toxicity188.lexel:lexel-gson:1.0.0") }
application { mainClass.set("Example") }

val prepareRepository by tasks.registering(Sync::class) {
    into(layout.buildDirectory.dir("repository"))
    for (module in listOf("core", "gson", "gaml", "bukkit", "velocity")) {
        val name = "lexel-$module"
        into("io/github/toxicity188/lexel/$name/1.0.0") {
            from("../../$module/build/libs") { include("*.jar"); rename { "lexel-$it" } }
            from("../../$module/build/publications/maven/pom-default.xml") { rename { "$name-1.0.0.pom" } }
            from("../../$module/build/publications/maven/module.json") { rename { "$name-1.0.0.module" } }
        }
    }
}
tasks.compileJava { dependsOn(prepareRepository) }
