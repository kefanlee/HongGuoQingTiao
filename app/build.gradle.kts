plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Private builds can opt into their own backend. The standalone APK has no upload destination.
val server = providers.gradleProperty("hongguoServer").orNull.orEmpty().trimEnd('/')
require(server.isBlank() || Regex("""https://[a-zA-Z0-9.-]+(:[0-9]+)?""").matches(server)) {
    "hongguoServer must be an HTTPS origin, e.g. https://example.com"
}

// An ASCII-only path on the same drive works around JDK 17 test worker paths on Windows.
providers.gradleProperty("qingTiaoBuildDir").orNull?.let { layout.buildDirectory.set(file(it)) }

android {
    if (server.isNotBlank()) {
        listOf("debug", "release").forEach {
            sourceSets.getByName(it).manifest.srcFile("src/backend/AndroidManifest.xml")
        }
    }

    namespace = "com.hongguo.adskip"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.hongguo.qingtiao"
        minSdk = 24
        targetSdk = 34
        versionCode = 57
        versionName = "1.37.0-dev.1"
        buildConfigField("String", "SERVER", "\"${server.trim()}\"")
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
            it.maxHeapSize = "1536m"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
