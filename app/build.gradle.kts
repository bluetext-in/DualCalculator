plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "in.bluetext.dualcalculator"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "in.bluetext.dualcalculator"
        minSdk = 24
        targetSdk = 37
        versionCode = 9
        versionName = "1.0.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        compose = true
    }
    lint {
        checkReleaseBuilds = false
    }
}

val verifyReleaseAdIds = tasks.register("verifyReleaseAdIds") {
    val stringsFile = file("src/main/res/values/strings.xml")
    inputs.file(stringsFile)
    doLast {
        val text = stringsFile.readText()
        if (text.contains("ca-app-pub-3940256099942544") || text.contains("REPLACE_WITH")) {
            throw GradleException(
                "Release build blocked: src/main/res/values/strings.xml contains a sample Google AdMob test ID " +
                    "(ca-app-pub-3940256099942544) or REPLACE_WITH placeholder. Replace with real AdMob IDs before releasing."
            )
        }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    dependsOn(verifyReleaseAdIds)
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
    implementation(libs.play.services.ads)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.coil.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}