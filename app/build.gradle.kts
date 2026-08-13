plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

// KSP argumenter — Room skriver schema JSON til app/schemas/
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// The design conventions from CLAUDE.md that the compiler cannot check — K13's type scale, the
// hex-colour ban outside ui/theme/, and TouchRole. Registers `designRules` and hooks it to
// `check`. See the file itself for why this is a Gradle task rather than an Android Lint module.
apply(from = rootProject.file("gradle/design-rules.gradle.kts"))

android {
    namespace = "com.example.mymenuapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ironlog"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }

    sourceSets {
        // MigrationTestHelper loads the exported schema JSONs from androidTest assets.
        getByName("androidTest").assets.srcDirs("$projectDir/schemas")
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        unitTests {
            // AC5: WorkoutSessionViewModel's set-logging path reaches android.jar on its way out —
            // completing a set starts the rest timer, which builds an `Intent` and hands it to a
            // Service. Without this, that constructor throws "Method not mocked" from inside
            // viewModelScope, where nothing catches it; the failure then lands on whichever
            // coroutine test runs next (CLAUDE.md rule 10).
            //
            // The cost is real and worth stating: an unmocked Android call now returns 0/null/
            // false instead of failing loudly, so a test that depends on real framework behaviour
            // will pass while proving nothing. Nothing here depends on the Intent — it is
            // constructed, handed to a mocked Context, and never read.
            isReturnDefaultValues = true

            // Robolectric has to read the app's real resources to render anything — the Inter and
            // JetBrains Mono font files above all, since a screenshot with fallback type would be
            // a golden of the wrong app.
            isIncludeAndroidResources = true
        }
    }



    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

}
dependencies {
    // Compose BOM (controls all compose versions)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.animation)

    // Lifecycle (unified to 2.8.7)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Core & Activity
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Data & Serialization
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation(libs.kotlinx.serialization.json)

    // External libs
    implementation("sh.calvin.reorderable:reorderable:3.0.0")
    implementation("com.patrykandpatrick.vico:compose:2.1.3")
    implementation("com.patrykandpatrick.vico:core:2.1.3")
    implementation("com.patrykandpatrick.vico:compose-m3:2.1.3")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.5")
    implementation(libs.firebase.ai)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.runtime.saveable)

    // Room Database
    val roomVersion = "2.7.2"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Navigation & Hilt
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Testing & Debug
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Screenshot regression tests. They render on the JVM through Robolectric — no device, and
    // therefore no path to the `connectedAndroidTest` accident that deleted the owner's 7.799
    // sets on 2026-08-12 (rule 3b). They compile against the real Theme.kt, so a token edit
    // shows up as a pixel diff on the next `testDebugUnitTest`.
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.rule)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
}

/**
 * The one command that runs both design guards.
 *
 * It exists because neither guard runs in the loop CLAUDE.md actually mandates:
 *
 *  - `testDebugUnitTest` executes the screenshot tests but compares NOTHING. Without a Roborazzi
 *    task in the graph `captureRoboImage` is a no-op, so the tests pass no matter what the pixels
 *    say. Verified, not assumed: DividerHairline was moved 0.65 -> 0.40 and `testDebugUnitTest`
 *    returned BUILD SUCCESSFUL, while `verifyRoborazziDebug` failed both token sheets.
 *  - `check` would have been the natural host for both, and it is unusable here: it pulls in
 *    AGP's Android Lint, and `lintAnalyzeDebug` crashes on this project with "Found class
 *    KaFunctionCall, but interface was expected" out of ComposableFlowOperatorDetector. Same root
 *    cause as the screenshot plugin — AGP 8.7.3's tooling against Kotlin 2.2.20 — and pre-existing.
 *
 * So: `./gradlew verifyDesign` alongside the existing `testDebugUnitTest` + `assembleDebug`.
 * Folding it into CLAUDE.md's required loop is an owner decision, not something this file can
 * make on its own.
 */
tasks.register("verifyDesign") {
    group = "verification"
    description = "K13/colour/TouchRole rules + the design-system screenshot goldens."
    dependsOn("designRules", "verifyRoborazziDebug")
}
