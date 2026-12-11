plugins { id("lexel.library") }
dependencies {
    api(project(":core"))
    compileOnly(libs.velocity)
}
dependencies {
    testImplementation(libs.velocity)
    testImplementation(libs.mockito)
}
