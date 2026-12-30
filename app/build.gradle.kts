plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.firebase.perf)
    alias(libs.plugins.ktlint)
}

ktlint {
    version = libs.versions.ktlintEngine.get()
    android = true
}

android {
    namespace = "com.shjman.polygon2"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.shjman.polygon2"
        minSdk = 26
        targetSdk = 33
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        debug {
            // отдельное приложение с тестовой базой spendings-dev (src/debug/google-services.json)
            applicationIdSuffix = ".dev"
            buildConfigField("long", "testDelayDuration", "2000")
        }
        release {
            // никуда не публикуется: подписываем debug-ключом, чтобы ставиться поверх уже установленного
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("long", "testDelayDuration", "0")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
        freeCompilerArgs += "-opt-in=kotlin.RequiresOptIn"
    }
    buildFeatures {
        compose = true
    }
    lint {
        warningsAsErrors = true
        // обновление версий — отдельная задача, а не замечание к текущей правке
        disable += listOf("GradleDependency", "AndroidGradlePluginVersion", "OldTargetApi", "ObsoleteLintCustomCheck")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)

    /* compose */
    implementation(platform(libs.compose.bom))
    implementation(libs.material)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.runtime.livedata)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.compose.ui.tooling)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    /* coroutines */
    implementation(libs.coroutines.play.services)

    /* di */
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    /* retrofit: пока не используется, понадобится для курсов валют */
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    /* utils */
    api(libs.timber)

    /* firebase */
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebaseui.auth)
    implementation(libs.firebase.firestore.ktx)
    implementation(libs.firebase.perf.ktx)

    /* crashlytics */
    implementation(libs.firebase.crashlytics.ktx)

    /* consistency */
    implementation(libs.androidx.datastore.preferences)

    /* tests */
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

// release читает только коллекции v2, а в боевой базе их ещё нет: снять при переезде (см. CLAUDE.md)
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        throw GradleException("release заблокирован до переезда боевой базы на v2, см. CLAUDE.md")
    }
}
