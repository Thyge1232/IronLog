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

    // External libs & Modern UI
    implementation("sh.calvin.reorderable:reorderable:3.0.0")
    implementation("com.patrykandpatrick.vico:compose:2.1.3")
    implementation("com.patrykandpatrick.vico:core:2.1.3")
    implementation("com.patrykandpatrick.vico:compose-m3:2.1.3")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.5")
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.icons.lucide)
    implementation(libs.firebase.ai)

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
    testImplementation(libs.turbine)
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
    dependsOn("designRules", "verifyRoborazziDebug", "checkAgentRulesSync", "checkDesignSync")
}

/**
 * The test count, counted the one way `docs/baseline.md` trusts.
 *
 * That file's own preamble records why this task exists: across one working day the number was
 * passed along verbally as 262, 282, 292 and 302, every one of them wrong when it was used. The
 * fix was to keep it in a file. This is the other half — keeping the *method* in one place too,
 * because every agent has been re-deriving the same XML parse by hand, and a hand-rolled one has
 * already broken twice on a missing `python`.
 *
 * Reads the JUnit XML rather than Gradle's console output, which reports per-module totals that
 * do not survive an up-to-date run.
 *
 * DELIBERATELY has no `dependsOn`. Attaching it to `testDebugUnitTest` would rerun the suite on
 * every count, and the point is to be able to ask cheaply after a run you already did. The price
 * is that the results can be stale, so the task prints the age of the newest file — an answer that
 * says "results are 3 h old" is the one case where the number must not be believed.
 *
 * The age check has one blind spot, found by using it: a `--tests`-filtered run leaves FRESH
 * results for a handful of classes, so the task reports a tiny number and calls it "just now".
 * The suite count is the tell — this project runs 50+ suites, and anything far below that means
 * the last run was filtered, not that tests disappeared.
 */
tasks.register("printTestCount") {
    group = "verification"
    description = "Unit-test totals parsed from app/build/test-results — the number baseline.md wants."
    val resultsDir = layout.buildDirectory.dir("test-results/testDebugUnitTest")
    doLast {
        val dir = resultsDir.get().asFile
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".xml") }?.sortedBy { it.name }
        if (files.isNullOrEmpty()) {
            throw GradleException(
                "No test results in ${dir.path}. Run ./gradlew testDebugUnitTest first " +
                    "(or cleanTestDebugUnitTest testDebugUnitTest to force a full rerun)."
            )
        }
        // The first <testsuite> tag per file. Suites are not nested here, but matching every
        // occurrence would double-count the moment one is.
        val suiteTag = Regex("""<testsuite\b[^>]*>""")
        fun attr(tag: String, name: String): Int =
            Regex("""\b$name="(\d+)"""").find(tag)?.groupValues?.get(1)?.toInt() ?: 0

        var suites = 0
        var tests = 0
        var failures = 0
        var errors = 0
        var skipped = 0
        files.forEach { file ->
            val tag = suiteTag.find(file.readText()) ?: return@forEach
            suites++
            tests += attr(tag.value, "tests")
            failures += attr(tag.value, "failures")
            errors += attr(tag.value, "errors")
            skipped += attr(tag.value, "skipped")
        }

        val ageMinutes = (System.currentTimeMillis() - files.maxOf { it.lastModified() }) / 60_000
        val age = when {
            ageMinutes < 1L -> "just now"
            ageMinutes < 60L -> "$ageMinutes min old"
            else -> "${ageMinutes / 60} h ${ageMinutes % 60} min old — RERUN BEFORE QUOTING"
        }

        println("tests=$tests failures=$failures errors=$errors skipped=$skipped suites=$suites")
        println("results $age")
        if (failures + errors > 0) {
            println("NOT GREEN — $failures failures, $errors errors. The count is not a pass.")
        }
    }
}

/**
 * AGENTS.md er den eneste, universelle regelfil (SSOT).
 * CLAUDE.md og GEMINI.md må ikke eksistere, da Antigravity indlæser både AGENTS.md og GEMINI.md
 * i <user_rules> samtidig (dobbelt tokenforbrug i hver tur).
 * Desuden skal .agents/skills/ og .claude/skills/ være synkrone.
 */
tasks.register("checkAgentRulesSync") {
    group = "verification"
    description = "AGENTS.md er eneste regelfil (ingen CLAUDE.md/GEMINI.md dubletter), og .claude/skills matcher .agents/skills."
    val ssotFile = rootProject.file("AGENTS.md")
    val forbiddenCopies = listOf(rootProject.file("CLAUDE.md"), rootProject.file("GEMINI.md"))
    val skillsSsotDir = rootProject.file(".agents/skills")
    val skillsTargetDir = rootProject.file(".claude/skills")
    doLast {
        if (!ssotFile.exists()) {
            throw GradleException("AGENTS.md mangler. Den er SSOT — uden den er reglerne hjemløse.")
        }
        val existingDuplicates = forbiddenCopies.filter { it.exists() }
        if (existingDuplicates.isNotEmpty()) {
            throw GradleException(
                "Duplikerede regelfiler fundet: ${existingDuplicates.joinToString(", ") { it.name }}.\n" +
                    "Antigravity auto-læser både AGENTS.md og GEMINI.md i <user_rules> (dobbelt tokenforbrug).\n" +
                    "Kør: bash tools/sync-agent-rules.sh"
            )
        }
        if (skillsSsotDir.exists() && skillsTargetDir.exists()) {
            val ssotSkills = skillsSsotDir.walkTopDown()
                .filter { it.isFile && !it.path.contains("__pycache__") }
                .associate { it.relativeTo(skillsSsotDir).invariantSeparatorsPath to it.readText().replace("\r\n", "\n") }
            val targetSkills = skillsTargetDir.walkTopDown()
                .filter { it.isFile && !it.path.contains("__pycache__") }
                .associate { it.relativeTo(skillsTargetDir).invariantSeparatorsPath to it.readText().replace("\r\n", "\n") }
            if (ssotSkills != targetSkills) {
                throw GradleException(
                    "Drift mellem .agents/skills og .claude/skills.\n" +
                        "Ret i .agents/skills og kør: bash tools/sync-agent-rules.sh"
                )
            }
        }
    }
}

/**
 * DESIGN.md er spec'en for design-systemet; Theme.kt er koden. Drift mellem de to er den
 * fejlform AGENTS.md's kort-regel beskriver — spec'en forældes, og næste læser tager den
 * fordi den er billigere at læse end koden. Denne task gør drift til en byggefejl (samme
 * mønster som checkAgentRulesSync): DESIGN.md's palette skal findes i Theme.kt med samme
 * hex, og rounded/spacing-værdierne skal findes som `N.dp`-literaler i Theme.kt.
 *
 * Alias-tabellen binder spec-navnene (primary, bg-dark, …) til kodens tokens (SteelBlue,
 * DarkColorScheme.background, …) — samme farve, to navne. Typografi er bevidst IKKE
 * håndhævet: DESIGN.md's skala er K13-standarden, ikke 1:1 M3-roller, og `15sp` (data)
 * findes ikke som literal i Theme.kt. Skal typografi portes, kræver det en roller-mapping
 * først — skriv den ind her, ikke som en særregel.
 */
tasks.register("checkDesignSync") {
    group = "verification"
    description = "DESIGN.md's tokens skal findes i Theme.kt med samme værdi."
    doLast {
        val specFile = rootProject.file("DESIGN.md")
        val themeFile = rootProject.file("app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt")
        if (!specFile.exists()) {
            throw GradleException("DESIGN.md mangler — den er spec'en, uden den er design-systemet hjemløst.")
        }
        if (!themeFile.exists()) {
            throw GradleException("Theme.kt mangler: $themeFile")
        }
        val specText = specFile.readText().replace("\r\n", "\n")
        val themeText = themeFile.readText().replace("\r\n", "\n")

        // Alle front-matter-blokke (--- … ---) skal være identiske — en duplikeret blok med
        // afvigende værdi er drift i sig selv (fundet og ryddet 2026-08-24).
        val blocks = Regex("(?m)^---\\s*\\n(.*?)^---\\s*\\n", RegexOption.DOT_MATCHES_ALL)
            .findAll(specText).map { it.groupValues[1] }.toList()
        if (blocks.size > 1 && blocks.distinct().size != 1) {
            throw GradleException(
                "DESIGN.md har ${blocks.size} front-matter-blokke med forskelligt indhold — de skal være identiske."
            )
        }
        val front = blocks.firstOrNull()
            ?: throw GradleException("DESIGN.md mangler front-matter (--- … ---).")

        // colors:  to-spors-indrykkede "navn: "#RRGGBB""-linjer.
        val specColors = Regex("""(?m)^  ([a-z0-9-]+): "#([0-9A-Fa-f]{6})"$""")
            .findAll(front).associate { it.groupValues[1] to it.groupValues[2].uppercase() }
        // rounded/spacing:  to-spors-indrykkede "navn: "Ndp""-linjer (dp, ikke sp).
        val specDimens = Regex("""(?m)^  ([a-z0-9-]+): "(\d+)dp"$""")
            .findAll(front).associate { it.groupValues[1] to it.groupValues[2] }

        // Koden: navngivne tokens + colorScheme-assignments i begge temaer.
        val codeVals = Regex("""val (\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)""")
            .findAll(themeText).associate { it.groupValues[1] to it.groupValues[2].uppercase() }
        // Skema-blokken er lightColorScheme( ... ) — `.*?`-regex stopper ved første
        // Color(-parentes, så lukkeparentesen findes med en balanceret scanning.
        fun schemeBlock(marker: String): String {
            val start = themeText.indexOf(marker)
            if (start < 0) return ""
            var depth = 0
            var i = start + marker.length
            while (i < themeText.length) {
                when (themeText[i]) {
                    '(' -> depth++
                    ')' -> {
                        // Kaldets egen lukkeparentes står på depth 0 — indre Color(…)-par
                        // er allerede balanceret, så depth 0 HER er slutningen på skemaet.
                        if (depth == 0) return themeText.substring(start + marker.length, i)
                        depth--
                    }
                }
                i++
            }
            return ""
        }
        val lightScheme = schemeBlock("lightColorScheme(")
        val darkScheme = schemeBlock("darkColorScheme(")
        val schemeHex = { block: String, key: String ->
            Regex("""(?m)^\s*$key = Color\(0xFF([0-9A-Fa-f]{6})\)""")
                .find(block)?.groupValues?.get(1)?.uppercase()
        }

        // Spec-navn → kode-tokens (samme farve, to navne). Enhver kandidat med samme hex tæller.
        val alias = mapOf(
            "primary" to listOf("SteelBlue"),
            "primary-light" to listOf("SteelBlueLight"),
            "primary-dark" to listOf("SteelBlueDark"),
            "graphite" to listOf("Graphite"),
            "graphite-light" to listOf("GraphiteLight"),
            "graphite-dark" to listOf("GraphiteDark"),
            "charcoal" to listOf("Charcoal"),
            "slate-gray" to listOf("SlateGray"),
            "signal-green" to listOf("SignalGreen"),
            "signal-orange" to listOf("SignalOrange"),
            "signal-red" to listOf("SignalRed"),
            "signal-amber" to listOf("SignalAmber"),
            "signal-yellow" to listOf("SignalYellow"),
            "bg-dark" to listOf("Dark:background"),
            "surface-dark" to listOf("Dark:surface"),
            "surface-variant-dark" to listOf("Dark:surfaceVariant"),
            "bg-light" to listOf("Light:background"),
            "surface-light" to listOf("Light:surface", "SurfaceLight"),
            "surface-variant-light" to listOf("Light:surfaceVariant", "SurfaceVariantLight")
        )

        fun codeHex(lookup: String): String? = when {
            lookup.startsWith("Dark:") -> schemeHex(darkScheme, lookup.removePrefix("Dark:"))
            lookup.startsWith("Light:") -> schemeHex(lightScheme, lookup.removePrefix("Light:"))
            else -> codeVals[lookup]
        }

        val missing = mutableListOf<String>()
        val drifted = mutableListOf<String>()
        specColors.forEach { (name, hex) ->
            val lookups = alias[name]
            if (lookups == null) {
                missing += "$name (#$hex) — ingen alias-række i gaten"
                return@forEach
            }
            val found = lookups.mapNotNull { codeHex(it) }
            when {
                found.isEmpty() -> missing += "$name (#$hex) — ingen af ${lookups.joinToString()} fundet i Theme.kt"
                found.none { it == hex } ->
                    drifted += "$name: spec #$hex, kode #${found.first()} (via ${lookups.joinToString()})"
            }
        }
        specDimens.forEach { (name, value) ->
            if (!themeText.contains("$value.dp")) {
                drifted += "$name: spec ${value}dp findes ikke som literal i Theme.kt"
            }
        }
        if (missing.isNotEmpty() || drifted.isNotEmpty()) {
            val sb = StringBuilder("Drift mellem DESIGN.md og koden:\n")
            drifted.forEach { sb.append("  - ").append(it).append('\n') }
            missing.forEach { sb.append("  - ").append(it).append('\n') }
            sb.append("Spec'en er SSOT for design-systemet — ret koden eller spec'en, aldrig gaten.")
            throw GradleException(sb.toString())
        }
    }
}
