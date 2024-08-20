plugins {
    id("com.android.application")
}

android {
    namespace = "com.tw.service"
    compileSdk = 33

    defaultConfig {
        applicationId = "com.tw.service"
        minSdk = 29
        targetSdk = 33
        versionCode = 4
        versionName = "1.02"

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
    buildFeatures {
        aidl = true
    }


    signingConfigs {
        getByName("debug") {
            keyAlias = "android"
            keyPassword = "dofun8888"
            storeFile = file("../platform.jks")
            storePassword = "dofun8888"
        }
        create("release") {
            keyAlias = "android"
            keyPassword = "dofun8888"
            storeFile = file("../platform.jks")
            storePassword = "dofun8888"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {

    compileOnly(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.8.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
//GSON dependecny
    implementation ("com.google.code.gson:gson:2.10.1")
}