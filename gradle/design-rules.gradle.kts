// DESIGN RULES — syntactic conventions a compiler cannot check, enforced by one Gradle task.
// Rule rationale lives in the `why` field, printed with every failure; docs in DESIGN.md.
// Not Android Lint: lintAnalyzeDebug crashes on this project (see the footer).

data class DesignRule(
    val id: String,
    /** What breaks when this is violated. Printed with every failure. */
    val why: String,
    val pattern: Regex,
    /** Paths (relative, forward slashes) under which the rule does NOT apply. */
    val exemptPaths: List<String>,
    /** Ratchet file under gradle/ (`path:lines` per file); only counts above a file's ceiling fail. */
    val baseline: String? = null
)

val designRules = listOf(
    DesignRule(
        id = "K13-fontsize",
        why = "A type size at a call site is a tier nobody else can find. Theme.kt owns the " +
            "scale; add a named token there and use it (see IronLogCellValue, IronLogAxisLabel).",
        // `fontSize =` and Vico's `textSize =`, but ONLY a numeric literal: a token reference is
        // the answer this rule wants. letterSpacing/lineHeight are style tuning, not K13.
        pattern = Regex("""\b(fontSize|textSize)\s*=\s*[0-9]"""),
        exemptPaths = listOf("ui/theme/")
    ),
    DesignRule(
        id = "K-color-literal",
        why = "A hex colour outside ui/theme/ is a colour nobody measured. Every value in " +
            "Theme.kt carries a contrast ratio in its comment; a literal here carries none.",
        pattern = Regex("""Color\(0x"""),
        exemptPaths = listOf("ui/theme/")
    ),
    DesignRule(
        id = "HAPTIC-role",
        why = "Components take a TouchRole, never a raw HapticFeedbackType — the same rule " +
            "SignalRole sets for colour. See ui/theme/Haptics.kt for what each role means.",
        pattern = Regex("""\bHapticFeedbackType\b"""),
        exemptPaths = listOf("ui/theme/")
    ),
    DesignRule(
        id = "GRID-4dp",
        why = "Padding and arrangement gaps sit on the 4dp grid (0/4/8/12/16/24/32/48); an " +
            "off-grid value is a rhythm no other screen can reproduce. Sizes stay free.",
        pattern = Regex(
            """(?:\bpadding\(|\bspacedBy\(|\bSpacer\()[^)]*?\b""" +
                """(?!(?:0|4|8|12|16|24|32|48)\.dp\b)\d+\.dp\b"""
        ),
        exemptPaths = listOf("ui/theme/"),
        baseline = "design-rules-grid-baseline.txt"
    )
)

tasks.register("designRules") {
    group = "verification"
    description = "Checks the design conventions in CLAUDE.md that a compiler cannot."

    val sourceRoot = file("src/main/java/com/example/mymenuapp")
    // Declared so Gradle can skip the task when nothing changed, and re-run when it did.
    inputs.dir(sourceRoot).withPathSensitivity(PathSensitivity.RELATIVE)
    designRules.mapNotNull { it.baseline }.map { rootProject.file("gradle/$it") }
        .forEach { inputs.file(it).withPathSensitivity(PathSensitivity.RELATIVE).optional() }
    outputs.upToDateWhen { true }

    doLast {
        if (!sourceRoot.exists()) {
            throw GradleException("designRules: source root not found: $sourceRoot")
        }

        val allowMarker = Regex("""design-rules:allow\s+([A-Za-z0-9-]+)""")
        val failures = mutableListOf<String>()
        val allowed = mutableMapOf<String, Int>()
        val ratchet = mutableMapOf<String, MutableMap<String, MutableList<Int>>>()

        sourceRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { f ->
                val rel = f.relativeTo(sourceRoot).invariantSeparatorsPath
                val lines = f.readLines()

                designRules.forEach { rule ->
                    if (rule.exemptPaths.any { rel.startsWith(it) }) return@forEach

                    lines.forEachIndexed { idx, line ->
                        if (!rule.pattern.containsMatchIn(line)) return@forEachIndexed

                        // Suppression may sit on the line itself or anywhere in the contiguous
                        // comment block directly above it — the block form is what gets used.
                        val ids = mutableListOf<String>()
                        allowMarker.findAll(line).forEach { ids += it.groupValues[1] }
                        var up = idx - 1
                        while (up >= 0) {
                            val t = lines[up].trim()
                            if (!(t.startsWith("//") || t.startsWith("*") || t.startsWith("/*"))) break
                            allowMarker.findAll(lines[up]).forEach { ids += it.groupValues[1] }
                            up--
                        }

                        if (ids.any { it == rule.id }) {
                            allowed[rule.id] = (allowed[rule.id] ?: 0) + 1
                            return@forEachIndexed
                        }

                        if (rule.baseline != null) {
                            val perFile = ratchet.getOrPut(rule.id) { mutableMapOf() }
                            perFile.getOrPut(rel) { mutableListOf() }.add(idx + 1)
                            return@forEachIndexed
                        }

                        failures += "  ${rule.id}  $rel:${idx + 1}\n      ${line.trim()}"
                    }
                }
            }

        ratchet.toSortedMap().forEach { (id, perFile) ->
            val rule = designRules.first { it.id == id }
            val name = rule.baseline
                ?: throw GradleException("designRules: $id has counts but no baseline file")
            val baselineFile = rootProject.file("gradle/$name")
            if (!baselineFile.exists()) {
                throw GradleException("designRules: baseline missing for $id: $baselineFile")
            }
            val baseline = baselineFile.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .associate { entry ->
                    val ceiling = entry.substringAfterLast(':').trim().toIntOrNull()
                        ?: throw GradleException("designRules: bad baseline line in $baselineFile: $entry")
                    entry.substringBeforeLast(':').trim() to ceiling
                }

            perFile.toSortedMap().forEach { (rel, hits) ->
                val ceiling = baseline[rel] ?: 0
                if (hits.size > ceiling) {
                    failures += "  $id  $rel  ${hits.size} line(s), baseline $ceiling — lines ${hits.joinToString()}"
                }
            }
            val below = perFile.count { (rel, hits) -> hits.size < (baseline[rel] ?: 0) }
            logger.lifecycle(
                "designRules: $id — ${perFile.values.sumOf { it.size }} line(s) found, " +
                    "${baseline.values.sum()} in baseline, $below file(s) below baseline"
            )
        }

        allowed.toSortedMap().forEach { (id, n) ->
            logger.lifecycle("designRules: $id — $n allowed exception(s)")
        }

        if (failures.isNotEmpty()) {
            val why = designRules
                .filter { r -> failures.any { it.contains(r.id) } }
                .joinToString("\n\n") { "  ${it.id}\n      ${it.why}" }
            throw GradleException(
                buildString {
                    appendLine("designRules: ${failures.size} violation(s).")
                    appendLine()
                    failures.forEach { appendLine(it) }
                    appendLine()
                    appendLine("Why these rules exist:")
                    appendLine()
                    appendLine(why)
                    appendLine()
                    appendLine(
                        "If a violation is genuinely right, add a comment on that line or the " +
                            "one above it:  // design-rules:allow <RULE-ID> — <reason>"
                    )
                }
            )
        }
        logger.lifecycle("designRules: ${designRules.size} rules, no new violations.")
    }
}

// Deliberately NOT hooked to `check`: it drags in AGP's Android Lint, whose `lintAnalyzeDebug`
// crashes on this project (AGP 8.7.3 tooling predates Kotlin 2.2.20's analysis API).
// `verifyDesign` in app/build.gradle.kts aggregates this task and the screenshot goldens instead.
