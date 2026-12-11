import java.util.Properties

plugins { application }

val lexelVersion = Properties().apply {
    file("../../gradle.properties").inputStream().use(::load)
}.getProperty("project_version")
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
dependencies {
    implementation("io.github.toxicity188.lexel:lexel-gaml:$lexelVersion")
    implementation("io.github.toxicity188.lexel:lexel-gson:$lexelVersion")
}
application { mainClass.set("Example") }

val prepareRepository = tasks.register<Sync>("prepareRepository") {
    into(layout.buildDirectory.dir("repository"))
    for (module in listOf("core", "gson", "gaml", "bukkit", "velocity")) {
        val name = "lexel-$module"
        into("io/github/toxicity188/lexel/$name/$lexelVersion") {
            from("../../$module/build/libs") {
                include("*.jar")
                rename { "lexel-$it" }
            }
            from("../../$module/build/publications/maven/pom-default.xml") { rename { "$name-$lexelVersion.pom" } }
            from("../../$module/build/publications/maven/module.json") { rename { "$name-$lexelVersion.module" } }
        }
    }
}
tasks.compileJava { dependsOn(prepareRepository) }
