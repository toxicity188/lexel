plugins { id("lexel.library") }
dependencies {
    api(project(":core"))
    compileOnlyApi(libs.velocity)
}
dependencies { testImplementation(libs.velocity); testImplementation(libs.mockito) }
