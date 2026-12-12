plugins {
    id("com.android.application")
}

// Same approach as HanziQuery: the web game in the repo root is copied into the app's assets/www,
// so the app runs fully offline. Rebuilding the APK picks up web changes.
val webRoot = rootProject.projectDir.parentFile
val webAssetsDir = layout.buildDirectory.dir("webassets")

val copyWeb by tasks.registering(Sync::class) {
    from(webRoot) {
        include("index.html", "style.css", "favicon.svg", "privacy.html", "delete-data.html", "js/**", "music/**")
    }
    into(webAssetsDir.map { it.dir("www") })
}

// The version name is the first "# vX.Y.Z" heading of version-history.md
fun latestVersionName(): String {
    val historyFile = webRoot.resolve("version-history.md")
    if (!historyFile.exists()) return "0.0.0"
    val heading = historyFile.readLines(Charsets.UTF_8).firstOrNull { line -> line.trim().startsWith("#") } ?: return "0.0.0"
    return Regex("""[vV]\s*(\d+(?:\.\d+)*)""").find(heading)?.groupValues?.get(1) ?: "0.0.0"
}

android {
    namespace = "io.github.mrwengkb.honeycombwar"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.mrwengkb.honeycombwar"
        minSdk = 26
        targetSdk = 36
        // Every GitHub Actions build gets a higher number, so a new APK installs over the old one
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = latestVersionName()
    }

    // A fixed key, so every build is signed the same way and updates install over older versions.
    // The same key is the Google Play upload key for the AAB (Play re-signs the app with its own key).
    signingConfigs {
        getByName("debug") {
            storeFile = file("honeycombwar.keystore")
            storePassword = "android"
            keyAlias = "honeycombwar"
            keyPassword = "android"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    // Two flavors, same app id and signing key:
    //   direct: the APK on GitHub Releases, which checks GitHub for new versions itself
    //   play:   the AAB for Google Play, which handles updates, so the app's own update check is off
    flavorDimensions += "store"
    productFlavors {
        create("direct") {
            dimension = "store"
            buildConfigField("boolean", "PLAY_STORE", "false")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "PLAY_STORE", "true")
        }
    }

    buildTypes {
        // Both shipped builds (directRelease APK, playRelease AAB) are shrunk and obfuscated by R8.
        // The mapping file is at build/outputs/mapping/<variant>/mapping.txt and is also packed into
        // the AAB, so Play Console deobfuscates crash reports by itself.
        getByName("release") {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets {
        getByName("main") {
            assets.srcDir(webAssetsDir.get().asFile)
        }
    }

    lint {
        abortOnError = false
    }
}

tasks.named("preBuild") { dependsOn(copyWeb) }

dependencies {
    // ComponentActivity + EdgeToEdge (Android 15 edge to edge), Activity Result API, OnBackPressedDispatcher
    implementation("androidx.activity:activity:1.10.1")
    implementation("androidx.core:core:1.16.0")
    // Play services pull in androidx.fragment 1.1.0 (and activity 1.0.0), which Play Console reports as outdated
    implementation("androidx.fragment:fragment:1.8.6")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("com.google.android.gms:play-services-ads:24.4.0")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
}
