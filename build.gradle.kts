plugins {
    alias(libs.plugins.android.application) apply false
    // Not applied anywhere: it sets the Kotlin version that the Android plugin builds with.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
