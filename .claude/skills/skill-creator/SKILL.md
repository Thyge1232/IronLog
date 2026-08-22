---
name: skill-creator
description: Create, improve, and measure skills. Use for creating, updating, evaluating, and benchmarking agent skill performance.
---

# Skill Creator

Guide the creation, refinement, evaluation, and optimization of skills for AI coding agents.

## Core Principles

1. **One Skill, One Job**: Avoid monolithic skills. Keep skills focused on a single domain, workflow, or role.
2. **Progressive Disclosure**: Keep `SKILL.md` under 500 lines. Push reference documentation, API schemas, and long catalogs into `references/` or companion files loaded on demand.
3. **Explain the 'Why'**: Avoid arbitrary ALL-CAPS rules. Provide clear rationale and failure mode examples so the model can generalize to novel situations.
4. **Concrete Evidence & Tests**: Every skill should define measurable acceptance criteria and verification commands.

---

## Directory Structure of a Skill

```
.claude/skills/<skill-name>/
├── SKILL.md                 # (Required) Main instructions and frontmatter
├── references/              # (Optional) Deep documentation, data schemas, API guides
├── scripts/                 # (Optional) Executable scripts, automation helpers
└── examples/                # (Optional) Reference inputs, golden outputs, diffs
```

---

## Authoring `SKILL.md`

### 1. YAML Frontmatter
The frontmatter is the **most critical part** for discovery. The agent reads this in its routing pass to decide when to activate the skill.

```yaml
---
name: skill-name-kebab-case
description: Clear, action-oriented trigger description. Explain WHAT the skill does and WHEN to activate it (including keywords/tasks).
---
```

### 2. Standard Markdown Sections
- **# Role & Purpose**: Brief 1-2 sentence description of what this role does and its boundaries.
- **## Inputs & Prerequisites**: What files, branches, or data must be read first.
- **## Workflow Steps**: Numbered, deterministic steps to execute.
- **## Verification & Gates**: Exact commands to run before completing (e.g. unit tests, linters, screenshots).
- **## Guardrails (Do's & Don'ts)**: Clear list of boundaries (e.g. "Never push directly", "Do not touch production DB").

---

## Iterative Refinement & Evaluation Loop

1. **Drafting**: Write the initial `SKILL.md` focusing on the happy path.
2. **Trigger Testing**: Test queries to verify the agent activates the skill when intended (and does not over-trigger on unrelated tasks).
3. **Falsification & Edge Cases**: Test with missing files, broken builds, or ambiguous requirements to verify guardrails hold.
4. **Description Optimization**: Tune keywords in the `description` frontmatter to sharpen routing accuracy.
