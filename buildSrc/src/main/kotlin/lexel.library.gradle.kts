plugins { `java-library`; id("com.vanniktech.maven.publish") }
group = rootProject.group
version = rootProject.version
repositories {
    mavenCentral()
    maven("https://repo.redlance.org/public")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
}
java { withJavadocJar(); toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
tasks.withType<JavaCompile>().configureEach { options.release.set(21); options.encoding = "UTF-8" }
val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
dependencies {
    compileOnlyApi(catalog.findLibrary("annotations").get())
    testImplementation(platform(catalog.findLibrary("junit").get()))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }
mavenPublishing { coordinates(project.group.toString(), "lexel-" + project.name, project.version.toString()) }

tasks.withType<Jar>().configureEach {
    from(rootProject.file("NOTICE")) { into("META-INF") }
}

publishing.publications.withType<MavenPublication>().configureEach {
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
