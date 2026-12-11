plugins { `kotlin-dsl` }
repositories {
    gradlePluginPortal()
    mavenCentral()
}
dependencies {
    implementation(libs.publish.plugin)
    implementation(libs.licenser.plugin)
}
