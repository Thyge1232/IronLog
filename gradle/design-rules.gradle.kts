// ═════════════════════════════════════════════════════════════════
// DESIGN RULES — the repo's own conventions, made structural
// ═════════════════════════════════════════════════════════════════
//
// START-HER.md §2 explains why the worktrees exist, and the sentence is the whole argument for
// this file too: "Reglerne var ikke nok, fordi problemet ikke var disciplin men delt tilstand."
// Two agents both followed CLAUDE.md correctly and still clobbered each other, so the fix was to
// change the structure rather than ask for more care.
//
// K13 has the same shape. It is written down, it is correct, and Theme.kt records it being broken
// and caught by hand — "raw fontSize in the cell would violate K13, so a named token is the
// SSOT-safe fix" is a note written AFTER an audit found one. A rule that is only enforced when
// somebody happens to audit that screen is a rule that holds everywhere nobody looked.
//
// WHY A GRADLE TASK AND NOT ANDROID LINT
//
// Android Lint would put squigglies in the IDE, which is genuinely better feedback. It also needs
// a second Gradle module, the `com.android.lint` plugin and `lint-api` artifacts whose versions
// track AGP and break on upgrade. These three rules are syntactic — they ask "does this token
// appear where it should not" — and get no benefit from a PSI/UAST tree. So the cost buys nothing
// here. If a rule ever needs to understand types or resolve a symbol, that is the signal to move
// to a real lint module, and this file should be deleted rather than extended.
//
// SUPPRESSION
//
// Put `design-rules:allow <RULE-ID> — <reason>` in a comment on the offending line or the line
// above it. A reason is not optional in review even though the regex cannot enforce one: an
// allowlist without reasons decays into a second, invisible set of rules.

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
        // `fontSize =` and Vico's `textSize =`, but ONLY when assigned a NUMERIC LITERAL.
        //
        // The first version of this rule matched any assignment and immediately flagged eight
        // `textSize = IronLogAxisLabel.fontSize` call sites in AnalyticsScreen — which is the
        // exact pattern the rule exists to encourage. A rule that fails the correct answer
        // teaches people to suppress it. Matching on the literal is what K13 actually says.
        //
        // Deliberately NOT letterSpacing, lineHeight or autoSize's minFontSize: those tune a
        // style a token already chose, and 25 of them are doing legitimate work. K13 is about
        // the SIZE OF THE TYPE, not every .sp in the tree.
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

                        // Suppression may sit on the line itself, or anywhere in the contiguous
                        // comment block directly above it. The block form is what actually gets
                        // used: every exception in this repo needs a paragraph of reasoning, not
                        // a trailing phrase, and a one-line lookback silently missed all four of
                        // the first ones written against it.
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

// Deliberately NOT hooked to `check`.
//
// `check` was the obvious host and it is unusable: it drags in AGP's own Android Lint, and
// `lintAnalyzeDebug` CRASHES on this project — "Found class KaFunctionCall, but interface was
// expected", thrown from `ComposableFlowOperatorDetector` while analysing BackupPayload.kt. That
// is the same fault line as the screenshot plugin (see libs.versions.toml): AGP 8.7.3's bundled
// tooling predates Kotlin 2.2.20's analysis API. It is pre-existing and has nothing to do with
// anything here — but it means hanging a new guard on `check` hangs it on a red task.
//
// `verifyDesign` in app/build.gradle.kts aggregates this and the screenshot goldens instead.
