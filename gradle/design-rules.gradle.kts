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
    val baseline: String? = null,
    /** Optional multi-line confirmation predicate; when set, a hit only fails if it returns true. */
    val confirmsViolation: ((lines: List<String>, idx: Int) -> Boolean)? = null
)

private val localeCallPattern = Regex(
    """\.(?:lowercase|uppercase)\s*\(|\bString\.format\s*\(|"(?:[^"\\]|\\.)*"\s*\.format\s*\("""
)
private val localeArgPrefix = Regex("""^\s*(?:java\.util\.)?Locale\.""")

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
    ),
    DesignRule(
        id = "DIALOG-ironlog-only",
        why = "Dialogs outside ui/components/ bypass IronLogConfirmDialog/IronLogDialogs tokens, " +
            "button ordering and DialogShape (28dp).",
        pattern = Regex("""\b(?:AlertDialog|DatePickerDialog)\s*\("""),
        exemptPaths = listOf(
            "ui/components/IronLogConfirmDialog.kt",
            "ui/components/IronLogDialogs.kt"
        )
    ),
    DesignRule(
        id = "SNACKBAR-ironlog-only",
        why = "Snackbars outside ui/components/IronLogSnackbar.kt miss SnackbarContainer, action " +
            "contrast and bottom-bar inset handling.",
        pattern = Regex("""\bSnackbar(?:Host)?\s*\("""),
        exemptPaths = listOf(
            "ui/components/IronLogSnackbar.kt",
            "test/screenshots/"
        ),
        baseline = "design-rules-snackbar-baseline.txt"
    ),
    DesignRule(
        id = "SHAPE-tokens-only",
        why = "Raw RoundedCornerShape(N.dp / percent = ...) outside ui/theme/ fragments the " +
            "five-step shape scale; use InputShape/ActionShape/GroupShape/PillShape or grouped*Shape.",
        pattern = Regex("""\bRoundedCornerShape\s*\(\s*(?:\d+\.dp|percent\s*=)"""),
        exemptPaths = listOf("ui/theme/"),
        baseline = "design-rules-shape-baseline.txt"
    ),
    DesignRule(
        id = "ICON-lucide-only",
        why = "Material Icons outside Lucide fragment stroke weight and icon vocabulary; migrate " +
            "to Lucide icons.",
        pattern = Regex("""androidx\.compose\.material\.icons"""),
        exemptPaths = emptyList()
    ),
    DesignRule(
        id = "LOCALE-explicit",
        why = "Implicit default-locale formatting or casing breaks on non-US devices (e.g. " +
            "comma decimals in da-DK). Pass Locale.US or Locale.ENGLISH explicitly.",
        pattern = localeCallPattern,
        exemptPaths = listOf("test/screenshots/"),
        confirmsViolation = { lines, idx ->
            val trimmed = lines[idx].trim()
            if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
                false
            } else {
                val window = lines.subList(idx, minOf(lines.size, idx + 3)).joinToString(" ")
                localeCallPattern.findAll(lines[idx]).any { match ->
                    val afterParen = window.substring(match.range.last + 1)
                    !localeArgPrefix.containsMatchIn(afterParen)
                }
            }
        }
    )
)

/** Ceilings after one run: down to the measured hits, never up; a file at zero leaves the list. */
data class RatchetPlan(
    /** Rel path -> ceiling to keep; a file absent here has a ceiling of 0. */
    val ceilings: Map<String, Int>,
    /** Every ceiling that moved, rel path -> new ceiling (0 = line removed). */
    val lowered: Map<String, Int>,
    val text: String
)

fun ratchetBaseline(baselineText: String, hitsPerFile: Map<String, Int>): RatchetPlan {
    val lines = baselineText.lines().map { it.trim() }
    val header = lines.filter { it.startsWith("#") }
    val committed = lines
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .associate { entry ->
            val ceiling = entry.substringAfterLast(':').trim().toIntOrNull()
                ?: throw GradleException("designRules: bad baseline line in $entry")
            entry.substringBeforeLast(':').trim() to ceiling
        }

    val ceilings = (committed.keys + hitsPerFile.keys).sorted().mapNotNull { rel ->
        val ceiling = committed[rel] ?: 0
        val hits = hitsPerFile[rel] ?: 0
        when {
            // A new file or a file above its ceiling is a violation elsewhere; never write it up.
            hits > ceiling -> if (ceiling == 0) null else rel to ceiling
            hits == 0 -> null
            else -> rel to hits
        }
    }.toMap()

    val lowered = committed
        .filter { (rel, ceiling) -> (ceilings[rel] ?: 0) < ceiling }
        .mapValues { (rel, _) -> ceilings[rel] ?: 0 }
    // Keep the file's own line endings so a ratchet run is a one-line diff, not a whole-file one.
    val newline = if (baselineText.contains("\r\n")) "\r\n" else "\n"
    val text = (header + ceilings.map { (rel, n) -> "$rel:$n" })
        .joinToString(newline, postfix = newline)
    return RatchetPlan(ceilings, lowered, text)
}

/** Writes the lowered ceilings back; the whole write path is what the self-test checks. */
fun ratchetBaselineFile(file: File, hitsPerFile: Map<String, Int>): RatchetPlan {
    val plan = ratchetBaseline(file.readText(), hitsPerFile)
    if (plan.text != file.readText()) file.writeText(plan.text)
    return plan
}

tasks.register("designRulesRatchetSelfTest") {
    group = "verification"
    description = "Proves the GRID ratchet lowers a ceiling, drops zero lines and never raises one."

    doLast {
        val dir = java.nio.file.Files.createTempDirectory("design-rules-ratchet").toFile()
        try {
            val baseline = File(dir, "grid-baseline.txt")
            baseline.writeText("# hoved\nui/A.kt:3\nui/B.kt:1\nui/C.kt:2\n")

            val plan = ratchetBaselineFile(
                baseline,
                mapOf("ui/A.kt" to 1, "ui/B.kt" to 0, "ui/C.kt" to 3, "ui/New.kt" to 2)
            )
            val expected = "# hoved\nui/A.kt:1\nui/C.kt:2\n"
            check(baseline.readText() == expected) {
                "ratchet wrote:\n${baseline.readText()}\nexpected:\n$expected"
            }
            check(plan.lowered == mapOf("ui/A.kt" to 1, "ui/B.kt" to 0)) {
                "lowered = ${plan.lowered}"
            }

            baseline.writeText("ui/C.kt:2\n")
            ratchetBaselineFile(baseline, mapOf("ui/C.kt" to 3))
            check(baseline.readText() == "ui/C.kt:2\n") {
                "ratchet raised a ceiling: ${baseline.readText()}"
            }

            baseline.writeText("ui/C.kt:2\n")
            val equal = ratchetBaselineFile(baseline, mapOf("ui/C.kt" to 2))
            check(baseline.readText() == "ui/C.kt:2\n" && equal.lowered.isEmpty()) {
                "ratchet moved an unchanged ceiling: ${baseline.readText()}"
            }
        } finally {
            dir.deleteRecursively()
        }
        logger.lifecycle("designRulesRatchetSelfTest: 4/4 checks OK")
    }
}

tasks.register("designRules") {
    group = "verification"
    description = "Checks the design conventions in CLAUDE.md that a compiler cannot."

    // Baseline keys are the path under each root; the screenshot tests carry a `test/` prefix so
    // they can never share a key with production code.
    val roots = listOf(
        file("src/main/java/com/example/mymenuapp") to "",
        file("src/test/java/com/example/mymenuapp/screenshots") to "test/screenshots/"
    )
    // Declared so Gradle can skip the task when nothing changed, and re-run when it did.
    roots.forEach { (root, _) -> inputs.dir(root).withPathSensitivity(PathSensitivity.RELATIVE) }
    designRules.mapNotNull { it.baseline }.map { rootProject.file("gradle/$it") }
        .forEach { inputs.file(it).withPathSensitivity(PathSensitivity.RELATIVE).optional() }
    outputs.upToDateWhen { true }

    doLast {
        val sources = roots.flatMap { (root, prefix) ->
            if (!root.exists()) {
                throw GradleException("designRules: source root not found: $root")
            }
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .map { prefix + it.relativeTo(root).invariantSeparatorsPath to it }
                .toList()
        }

        val allowMarker = Regex("""design-rules:allow\s+([A-Za-z0-9-]+)""")
        val failures = mutableListOf<String>()
        val allowed = mutableMapOf<String, Int>()
        val ratchet = mutableMapOf<String, MutableMap<String, MutableList<Int>>>()

        sources.forEach { (rel, f) ->
            val lines = f.readLines()

            designRules.forEach { rule ->
                if (rule.exemptPaths.any { rel.startsWith(it) }) return@forEach

                lines.forEachIndexed { idx, line ->
                    if (!rule.pattern.containsMatchIn(line)) return@forEachIndexed
                    if (rule.confirmsViolation?.invoke(lines, idx) == false) return@forEachIndexed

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

        designRules.filter { it.baseline != null }.forEach { rule ->
            val id = rule.id
            val perFile: MutableMap<String, MutableList<Int>> = ratchet[id] ?: mutableMapOf()
            val name = rule.baseline
                ?: throw GradleException("designRules: $id has no baseline file")
            val baselineFile = rootProject.file("gradle/$name")
            if (!baselineFile.exists()) {
                throw GradleException("designRules: baseline missing for $id: $baselineFile")
            }

            // `ratchet` only records files with at least one hit, so absent means zero.
            val hitsPerFile = perFile.mapValues { it.value.size }
            val plan = ratchetBaseline(baselineFile.readText(), hitsPerFile)

            hitsPerFile.toSortedMap().forEach { (rel, hits) ->
                val ceiling = plan.ceilings[rel] ?: 0
                if (hits > ceiling) {
                    failures += "  $id  $rel  $hits line(s), baseline $ceiling — " +
                        "lines ${perFile.getValue(rel).joinToString()}"
                }
            }

            val written = failures.isEmpty() && plan.text != baselineFile.readText()
            if (written) ratchetBaselineFile(baselineFile, hitsPerFile)
            logger.lifecycle(
                "designRules: $id — ${hitsPerFile.values.sum()} line(s) found, " +
                    "${plan.ceilings.values.sum()} ceiling, ${plan.lowered.size} file(s) " +
                    "ratcheted down" +
                    if (written) ", baseline written: gradle/$name" else ""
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
// `verifyDesign` in app/build.gradle.kts aggregates this task, its ratchet self-test and the goldens.
