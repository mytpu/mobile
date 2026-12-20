import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val webOrigin = providers.gradleProperty("mytpu.webOrigin").orElse("https://mytpu.example.invalid/").get()
val appLinkHost = providers.gradleProperty("mytpu.appLinkHost").orElse("mytpu.example.invalid").get()
val webUri = URI.create(webOrigin)
require(webUri.scheme == "https" && webUri.host != null && webUri.rawPath == "/"
    && webUri.rawUserInfo == null && webUri.rawQuery == null && webUri.rawFragment == null)
require(appLinkHost.matches(Regex("[A-Za-z0-9.-]+")) && appLinkHost == webUri.host)

android {
    namespace = "com.example.mytpu"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.mytpu"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["mytpuAppLinkHost"] = appLinkHost
        buildConfigField("String", "APP_LINK_HOST", "\"$appLinkHost\"")
        buildConfigField("String", "WEB_ORIGIN", "\"$webOrigin\"")
    }

    buildTypes {
        debug {
            if (!providers.gradleProperty("mytpu.webOrigin").isPresent) {
                buildConfigField("String", "WEB_ORIGIN", "\"http://localhost:5173/\"")
            }
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation("androidx.browser:browser:1.10.0")
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")



}
