plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.radiosali.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.radiosali.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        resourceConfigurations += listOf("fa", "en")
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "CENTRAL_BANNERS_URL", "\"\"")
        buildConfigField("String", "API_BASE_URL", "\"https://radio.salehbazar.com/public/api/v1/\"")

        val bazaarRsaKey = providers.gradleProperty("CAFE_BAZAAR_RSA_PUBLIC_KEY")
            .orElse(providers.environmentVariable("CAFE_BAZAAR_RSA_PUBLIC_KEY"))
            .getOrElse("")
            .trim()
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
        buildConfigField("String", "BAZAAR_RSA_PUBLIC_KEY", "\"$bazaarRsaKey\"")
        buildConfigField("String", "BAZAAR_SKU_MONTHLY", "\"radiosali_adfree_monthly\"")
        buildConfigField("String", "BAZAAR_SKU_YEARLY", "\"radiosali_adfree_yearly\"")

        // Public Firebase identifiers matching web firebase-applet-config.json
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"celtic-paratext-xh5g6\"")
        buildConfigField("String", "FIREBASE_DATABASE_ID", "\"ai-studio-radiosali-d6904eb5-2795-4b0f-b58d-a90d3e88285f\"")
        buildConfigField("String", "FIREBASE_WEB_CLIENT_ID", "\"95447747615-iatd5olo0sb2oikjsrtsn267tqoqhjou.apps.googleusercontent.com\"")
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("radiosali-release.jks")
            storePassword = providers.gradleProperty("RADIOSALI_STORE_PASSWORD")
                .orElse(providers.environmentVariable("RADIOSALI_STORE_PASSWORD"))
                .getOrElse("")
            keyAlias = "radiosali"
            keyPassword = providers.gradleProperty("RADIOSALI_KEY_PASSWORD")
                .orElse(providers.environmentVariable("RADIOSALI_KEY_PASSWORD"))
                .getOrElse("")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/*.kotlin_module",
                "/META-INF/maven/**",
                "/kotlin-tooling-metadata.json"
            )
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    implementation(libs.coil.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.cafebazaar.poolakey)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.id)

    testImplementation(libs.junit)
}
