plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.brivo.common_app"
    compileSdk = 37
    compileSdkMinor = 0

    defaultConfig {
        minSdk = 29

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)
    }

    buildFeatures {
        compose = true
    }
    composeCompiler {
        includeSourceInformation = true
    }
}

val brivoSdkVersion: String by rootProject.extra

dependencies {

    if (System.getenv("JITPACK") == null) {
        compileOnly("com.github.brivo.mobile-sdk-android:brivocore:${brivoSdkVersion}")
        compileOnly("com.github.brivo.mobile-sdk-android:brivoonair:${brivoSdkVersion}")
        compileOnly("com.github.brivo.mobile-sdk-android:brivoaccess:${brivoSdkVersion}")
        // compileOnly isn't on the test classpath, and SsoReloginViewModelTest exercises the
        // SDK's BrivoTokens/BrivoSso* models directly.
        testImplementation("com.github.brivo.mobile-sdk-android:brivoonair:${brivoSdkVersion}")
    } else {
        compileOnly(project(":brivocore"))
        compileOnly(project(":brivoonair"))
        compileOnly(project(":brivoaccess"))
        testImplementation(project(":brivoonair"))
    }

    implementation("com.google.dagger:hilt-android:2.60.1")
    debugImplementation("androidx.compose.ui:ui-tooling:1.9.2")
    ksp("com.google.dagger:hilt-compiler:2.60.1")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    ksp("androidx.hilt:hilt-compiler:1.2.0")

    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material:1.8.3")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.14.5")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")

    val lifeCycleVersion = "2.9.4"
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifeCycleVersion")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifeCycleVersion")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifeCycleVersion")
    implementation("androidx.lifecycle:lifecycle-process:$lifeCycleVersion")

}
