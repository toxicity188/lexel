plugins { id("lexel.library") }
dependencies {
    api(libs.adventure)
    implementation(libs.mocha)
}
dependencies { testImplementation(libs.legacy) }
