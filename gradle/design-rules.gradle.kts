// DESIGN RULES — syntactic conventions a compiler cannot check, enforced by one Gradle task.
// Rule rationale lives in the `why` field, printed with every failure; docs in DESIGN.md.
// Not Android Lint: lintAnalyzeDebug crashes on this project (see the footer).

data class DesignRule(
    val id: String,
    /** What breaks when this is violated. Printed with every failure. */
    val why: String,
    val pattern: Regex,
    /** Paths (relative, forward slashes) under which the rule does NOT apply. */
    val exemptPaths: List<String>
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
    )
)

tasks.register("designRules") {
    group = "verification"
    description = "Checks the design conventions in CLAUDE.md that a compiler cannot."

    val sourceRoot = file("src/main/java/com/example/mymenuapp")
    // Declared so Gradle can skip the task when nothing changed, and re-run when it did.
    inputs.dir(sourceRoot).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.upToDateWhen { true }

    doLast {
        if (!sourceRoot.exists()) {
            throw GradleException("designRules: source root not found: $sourceRoot")
        }

        val allowMarker = Regex("""design-rules:allow\s+([A-Za-z0-9-]+)""")
        val failures = mutableListOf<String>()
        val allowed = mutableMapOf<String, Int>()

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

                        failures += "  ${rule.id}  $rel:${idx + 1}\n      ${line.trim()}"
                    }
                }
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
        logger.lifecycle("designRules: ${designRules.size} rules, no violations.")
    }
}

// Deliberately NOT hooked to `check`: it drags in AGP's Android Lint, whose `lintAnalyzeDebug`
// crashes on this project (AGP 8.7.3 tooling predates Kotlin 2.2.20's analysis API).
// `verifyDesign` in app/build.gradle.kts aggregates this task and the screenshot goldens instead.
