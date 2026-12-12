plugins {
    kotlin("android")
    kotlin("kapt")
    id("com.android.application")
}

apply(plugin = "org.jetbrains.kotlin.plugin.compose")

dependencies {
    compileOnly(project(":hideapi"))

    implementation(project(":core"))
    implementation(project(":service"))
    implementation(project(":design"))
    implementation(project(":common"))

    implementation(libs.kotlin.coroutine)
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.coordinator)
    implementation(libs.androidx.recyclerview)
    implementation(libs.google.material)
    implementation(libs.quickie.bundled)
    implementation(libs.androidx.activity.ktx)

    val composeBom = platform("androidx.compose:compose-bom:2025.04.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")

    implementation("io.github.feice11:mochi-compose:0.3.0")
    // iOS appearance module: system semantic colours (iosColorScheme) and the liquid glass
    // material table (iosMaterials). The glass renderer itself lives in mochi-compose.
    implementation("io.github.feice11:mochi-ios:0.3.0")
    // mochi-icons is intentionally not used: its glyphs are decoded and animated per
    // composition, which cost frames in long lists. Icons now ship as static vector
    // drawables in res/drawable/ic_aegis_*.xml.
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.2")
}

tasks.getByName("clean", type = Delete::class) {
    delete(file("release"))
}
