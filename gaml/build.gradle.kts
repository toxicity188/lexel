plugins { id("lexel.library") }
dependencies {
    api(project(":core"))
    api(libs.gaml)
}
dependencies { testImplementation(project(":gson")) }
