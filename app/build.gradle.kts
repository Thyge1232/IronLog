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

// K13-typografi, hex-forbud uden for ui/theme/ og TouchRole (AGENTS.md §3).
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
        getByName("androidTest").assets.srcDirs("$projectDir/schemas")
        // Robolectric læser app-variantens merged assets (AGP kopierer debug-assets til unit test);
        // test-assets bliver ikke flettet ind, så skema-JSON skal ligge i debug.
        getByName("debug").assets.srcDirs("$projectDir/schemas")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // Optimeret som release, men debug-signeret og med samme pakke-id, så den kan
        // installeres oven på debug-versionen uden datatab: `assembleProfile`.
        create("profile") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    lint {
        // Detektoren crasher lint (IncompatibleClassChangeError i lifecycle-lint) og stopper lintVital.
        disable += "NullSafeMutableLiveData"
    }

    testOptions {
        unitTests {
            // Rest-timer bygger Intent i viewModelScope; uden default- returværdier fejler næste test (regel 10).
            isReturnDefaultValues = true
            // Robolectric skal læse rigtige fonts (Inter/JetBrains Mono) til Roborazzi-goldens.
            isIncludeAndroidResources = true
            // Suiten er vokset til ~1930 tests med Roborazzi; standard-heapen (512m) giver OutOfMemoryError.
            all { it.maxHeapSize = "3g"; it.forkEvery = 250 }
        }
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
}
dependencies {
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

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation(libs.kotlinx.serialization.json)

    implementation("sh.calvin.reorderable:reorderable:3.0.0")
    implementation("com.patrykandpatrick.vico:compose:2.1.3")
    implementation("com.patrykandpatrick.vico:core:2.1.3")
    implementation("com.patrykandpatrick.vico:compose-m3:2.1.3")
    implementation("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.5")
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.icons.lucide)

    val roomVersion = "2.7.2"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // JVM-baserede screenshot-tests (undgår connectedAndroidTest på fysisk enhed, jf. regel 3b).
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.rule)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
}

// Samler alle 4 design- og synkroniseringsporte, da testDebugUnitTest sammenligner 0 pixler.
tasks.register("verifyDesign") {
    group = "verification"
    description = "K13/colour/TouchRole/GRID rules + ratchet self-test + the screenshot goldens."
    dependsOn(
        "designRules",
        "designRulesRatchetSelfTest",
        "verifyRoborazziDebug",
        "checkAgentRulesSync",
        "checkDesignSync"
    )
}

// Parser JUnit XML i build/test-results uden dependsOn (tjek altid suites-tal og alder: "just now").
// mustRunAfter: i samme kald som testDebugUnitTest læste den ellers forrige kørsels XML (2026-10-20).
tasks.register("printTestCount") {
    mustRunAfter("testDebugUnitTest")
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

// Sikrer at AGENTS.md er eneste regelfil (ingen CLAUDE.md/GEMINI.md dubletter) og at skills er synkrone.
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

// Sikrer at DESIGN.md's hex-farver og dp-tokens findes i Theme.kt med samme værdi.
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
        // rounded og spacing deler nøgler (xs/sm/md/lg/xl) — læs dem som to sektioner, ikke ét map.
        fun dimensSection(name: String): Map<String, String> {
            val header = Regex("(?m)^$name:[ \t]*\n").find(front) ?: return emptyMap()
            val rest = front.substring(header.range.last + 1)
            val end = Regex("(?m)^\\S").find(rest)
            val body = if (end == null) rest else rest.substring(0, end.range.first)
            return Regex("""(?m)^  ([a-z0-9-]+): "(\d+)dp"\s*$""")
                .findAll(body).associate { it.groupValues[1] to it.groupValues[2] }
        }
        val specDimens = listOf("rounded", "spacing").associateWith { dimensSection(it) }
        specDimens.forEach { (section, tokens) ->
            if (tokens.isEmpty()) throw GradleException("DESIGN.md mangler dp-tokens i '$section:'.")
        }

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

        // Fundament-roller: dark-*/light-* → skema-rollen; warning-rollerne er udvidede tokens.
        fun camelRole(kebab: String): String = kebab.split("-").let { parts ->
            parts.first() + parts.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercase) }
        }
        val alias: Map<String, List<String>> = specColors.keys.associateWith { key ->
            val mode = key.substringBefore('-')
            val prefix = if (mode == "dark") "Dark" else "Light"
            val role = camelRole(key.substringAfter('-'))
            val token = role.replaceFirstChar(Char::uppercase) + prefix
            listOf(if (role.startsWith("warning") || role.startsWith("onWarning")) token else "$prefix:$role")
        }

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
        specDimens.forEach { (section, tokens) ->
            tokens.forEach { (name, value) ->
                if (!Regex("""\b$value\.dp\b""").containsMatchIn(themeText)) {
                    drifted += "$section.$name: spec ${value}dp findes ikke som literal i Theme.kt"
                }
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
