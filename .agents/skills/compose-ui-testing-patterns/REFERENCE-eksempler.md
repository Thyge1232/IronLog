## Interaction state with MutableInteractionSource

When interaction state is the concern, read
[the interaction-state procedure](references/interaction-state.md) completely
before writing or reviewing the test. It requires direct, injected interaction
state rather than fragile pointer simulation.

## Keyboard and focus

For keyboard, TV, and desktop UI, drive navigation with the same input model users use (keys/D-pad), not clicks alone. Assert focused semantics, not colors or scale; reserve screenshots for visual focus treatment.
If the inspected composable exposes no input surface that can change the state,
name the missing host or parent interaction seam before proposing a key-driven
test; do not assume a selector or control exists in the supplied UI.

Details—focus graph, `FocusRequester`, restoration, key handlers, and test patterns: [`compose-focus-navigation`](../compose-focus-navigation/SKILL.md).

## Screenshot tests

Use screenshots for visual contracts that semantics cannot prove:

- Layout spacing/alignment.
- Themed colors, typography, elevation, shadows.
- Image composition, gradients, overlays.
- Focus highlight appearance.
- Loading skeletons or dense visual states.

Keep screenshot state deterministic:

- Use fixed state data.
- Freeze clocks or animation progress when possible.
- Replace network/image loading with fake or preview handlers.
- Avoid asserting dynamic text such as current time unless controlled.

### When screenshot defaults change

- Keep an intentionally changed named preset or default in the test and update
  its baseline. Do not substitute a raw value to retain the old image; preserve
  assertions and tolerances unless independently justified.
- Keep an explicit fixed value when that fixed resolution or geometry is the
  contract.
- Verify recording separately from comparison: inspect the expected artifact
  paths and intentional baseline diff. Read the exact output path from the test,
  confirm that artifact exists, and name that literal path in the verification
  evidence. When a verification log reports a pass, state what passed and then
  check recording independently; a passing comparison does not prove that
  recording wrote the artifact. If the artifact or baseline diff is
  unavailable, report that gap rather than claiming recording succeeded. Keep
  tool-specific commands in the repository runbook. In a findings-only review,
  state what evidence is missing; do not add remediation or rerun steps.

## Fake images and platform services

When image content is irrelevant, fake the loader and assert the requested model if that is the behavior. The exact hook depends on your image library; a project helper might look like this:

```kotlin
val requestedModels = mutableListOf<Any?>()

// Example helper, not a Compose API.
setContentWithFakeImageLoader { request ->
    requestedModels += request.data
    errorPainter()
}
```

When image appearance matters, provide a deterministic local painter/bitmap instead of network data.
