plugins { id("lexel.library") }
val mockitoAgent = configurations.create("mockitoAgent") {
    isCanBeConsumed = false
    isTransitive = false
}
dependencies {
    api(project(":core"))
    compileOnlyApi(libs.paper)
    compileOnly(libs.papi)
    testImplementation(libs.paper)
    testImplementation(libs.mockito)
    testImplementation(libs.papi)
    add(mockitoAgent.name, libs.mockito)
}
tasks.withType<Test>().configureEach {
    // Mockito's static mocks append to the bootstrap classpath, which limits CDS.
    jvmArgs("-javaagent:${mockitoAgent.singleFile.absolutePath}", "-Xshare:off")
}
val withoutPapi = tasks.register<Test>("withoutPapi") {
    group = "verification"
    description = "Runs the Bukkit tests without PlaceholderAPI on the classpath."
    testClassesDirs = sourceSets.named("test").get().output.classesDirs
    classpath = sourceSets.named("test").get().runtimeClasspath.filter { !it.name.startsWith("placeholderapi-") }
    useJUnitPlatform()
    include("**/BukkitTest.class")
}
tasks.check { dependsOn(withoutPapi) }

tasks.withType<JavaCompile>().configureEach { options.release.set(25) }
