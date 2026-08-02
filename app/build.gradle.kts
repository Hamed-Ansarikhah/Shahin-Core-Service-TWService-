plugins {
    id("com.android.application")
}

android {
    namespace = "com.tw.service"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tw.service"
        minSdk = 29
//        targetSdk = 34
        versionCode = 18
        versionName = "1.0.0.rc2"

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
        buildConfig = true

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

    implementation("androidx.activity:activity:1.9.2")
    compileOnly(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
//GSON dependecny
    implementation ("com.google.code.gson:gson:2.10.1")
    //Timber for logging
    implementation ("com.jakewharton.timber:timber:5.0.1")
}