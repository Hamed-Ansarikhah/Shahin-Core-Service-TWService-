plugins {
    id("com.android.application")
}

android {
    namespace = "com.tw.service"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tw.service"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }



    signingConfigs {
        getByName("debug") {
            keyAlias = "android"
            keyPassword = "topway520"
            storeFile = file("../t3_platform.jks")
            storePassword = "topway520"
        }
        create("release") {
            keyAlias = "android"
            keyPassword = "topway520"
            storeFile = file("../t3_platform.jks")
            storePassword = "topway520"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {

    compileOnly(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    implementation("androidx.appcompat:appcompat:1.5.1")
    implementation("com.google.android.material:material:1.7.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}