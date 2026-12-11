import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    `java-library`
    id("com.vanniktech.maven.publish")
}
group = rootProject.group
version = rootProject.version
repositories {
    mavenCentral()
    maven("https://repo.redlance.org/public")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
}
java {
    withJavadocJar()
    withSourcesJar()
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}
tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.encoding = "UTF-8"
}
val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
dependencies {
    compileOnlyApi(catalog.findLibrary("annotations").get())
    testImplementation(platform(catalog.findLibrary("junit").get()))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }
val repositoryUrl = "https://github.com/toxicity188/lexel"
val moduleName = "lexel-${project.name}"
mavenPublishing {
    coordinates(project.group.toString(), moduleName, project.version.toString())
    configure(JavaLibrary(JavadocJar.None(), SourcesJar.None()))
    publishToMavenCentral()
    signAllPublications()
    pom {
        name.set(moduleName)
        description.set("The ${project.name} module of Lexel, a contextual Adventure text engine.")
        inceptionYear.set("2026")
        url.set(repositoryUrl)
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/license/mit")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("toxicity188")
                name.set("toxicity188")
                url.set("https://github.com/toxicity188")
            }
        }
        scm {
            url.set(repositoryUrl)
            connection.set("scm:git:$repositoryUrl.git")
            developerConnection.set("scm:git:ssh://git@github.com/toxicity188/lexel.git")
        }
    }
}

tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE.md")) { into("META-INF") }
    from(rootProject.file("NOTICE")) { into("META-INF") }
}

publishing.repositories.maven {
    name = "GitHubPackages"
    url = uri("https://maven.pkg.github.com/toxicity188/lexel")
    credentials {
        username = providers.environmentVariable("GITHUB_ACTOR").orNull
        password = providers.environmentVariable("PACKAGES_API_TOKEN").orNull
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    versionMapping {
        usage("java-api") { fromResolutionOf("compileClasspath") }
    }
    pom.withXml {
        val dependencies = asElement().getElementsByTagName("dependency")
        for (index in 0 until dependencies.length) {
            val dependency = dependencies.item(index) as org.w3c.dom.Element
            val artifact = dependency.getElementsByTagName("artifactId").item(0).textContent
            if (artifact in setOf("paper-api", "velocity-api", "annotations")) {
                dependency.getElementsByTagName("scope").item(0).textContent = "provided"
            }
        }
    }
}
