package com.example.ironlog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Delete
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.example.ironlog.ui.theme.ActionShape
import com.example.ironlog.ui.theme.InputShape
import com.example.ironlog.ui.theme.IronLogNumpadDigit
import com.example.ironlog.ui.theme.IronLogTimerValue
import com.example.ironlog.ui.theme.LocalIsDarkTheme
import com.example.ironlog.ui.theme.PrimaryActionHeight
import com.example.ironlog.ui.theme.SecondaryActionHeight
import com.example.ironlog.ui.theme.SheetShape
import com.example.ironlog.ui.theme.SignalRole
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.ironLogScaleIndependentFloor
import com.example.ironlog.ui.theme.perform
import com.example.ironlog.ui.theme.signalPalette
import kotlin.math.floor

// The key's role, not its colour. Contrast is ensured per role.
enum class NumpadKeyRole { DIGIT, BACKSPACE, STEP, NEXT, DONE }

// Height-adaptive layout mode for numpad and lists.
enum class WindowLayoutMode {
    PortraitStandard,
    PortraitCompactHeight,
    LandscapeSideDock
}

internal fun resolveWindowLayoutMode(widthDp: Dp, heightDp: Dp): WindowLayoutMode = when {
    heightDp < 480.dp && widthDp >= 560.dp -> WindowLayoutMode.LandscapeSideDock
    heightDp < 700.dp -> WindowLayoutMode.PortraitCompactHeight
    else -> WindowLayoutMode.PortraitStandard
}

@Composable
internal fun rememberWindowLayoutMode(): WindowLayoutMode {
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val config = LocalConfiguration.current
    val widthDp = with(density) { containerSize.width.toDp() }
        .takeIf { it > 0.dp } ?: config.screenWidthDp.dp
    val heightDp = with(density) { containerSize.height.toDp() }
        .takeIf { it > 0.dp } ?: config.screenHeightDp.dp
    return resolveWindowLayoutMode(widthDp, heightDp)
}

private val NumpadKeyGap = 8.dp
private val NumpadContextMinWidth = 72.dp
internal val NumpadSideDockWidth: Dp = 304.dp
internal val NumpadCompactKeyHeight: Dp = SecondaryActionHeight
internal val NumpadStandardKeyHeight: Dp = PrimaryActionHeight
private val LandscapeScrollThresholdHeight: Dp = 320.dp
private const val BackspaceRepeatDelayMs = 70L
private const val StepRepeatDelayMs = 90L

// Four key rows plus padding. Overlays reserve this + [NumpadEchoHeight]; 640dp still shows one set row.
val NumpadHeight: Dp = PrimaryActionHeight * 4 + NumpadKeyGap * 4 + 32.dp

internal fun numpadContentHeight(layoutMode: WindowLayoutMode): Dp = when (layoutMode) {
    WindowLayoutMode.PortraitStandard -> NumpadHeight
    WindowLayoutMode.PortraitCompactHeight -> NumpadCompactKeyHeight * 4 + NumpadKeyGap * 4 + 16.dp
    WindowLayoutMode.LandscapeSideDock -> 0.dp
}

// Compact single-line echo strip (~44dp at 1.0x), scales with fontScale.
val NumpadEchoHeight: Dp
    @Composable get() = with(LocalDensity.current) {
        IronLogTimerValue.lineHeight.toDp()
    } + 4.dp

@Immutable
data class NumpadConfig(
    val decimalSeparatorEnabled: Boolean = true,
    val contextStepAdd: String? = null,
    val contextStepSub: String? = null,
    // What is being edited ("KG", "REPS", "RPE"). null hides the strip.
    val echoLabel: String? = null,
    // The value as typed so far. Shown at the pad's own scale, not the cell's.
    val echoValue: String? = null,
    // True while the first keystroke replaces the prefilled value.
    val isValueSelected: Boolean = false,
    // Which cell is being typed in ("Bench Press · Set 2").
    val echoContext: String? = null,
    // A typed value far above previous lifts: shown without blocking the value.
    val echoWarning: String? = null,
    val showNextButton: Boolean = true,
    val showDoneButton: Boolean = true,
    // Neutral: builder NEXT goes to the next field, not the next set.
    val nextLabel: String = "Next",
    val doneLabel: String = "Save",
    // Closes the pad without writing the typed value. null hides the action.
    val cancelLabel: String = "Cancel",
    val onKeyPress: (String) -> Unit,
    val onBackspace: () -> Unit,
    val onContextAdd: (() -> Unit)? = null,
    val onContextSub: (() -> Unit)? = null,
    val onNext: (() -> Unit)? = null,
    val onDone: (() -> Unit)? = null,
    val onCancel: (() -> Unit)? = null
)

@Composable
fun CustomNumpad(
    config: NumpadConfig,
    modifier: Modifier = Modifier,
    layoutMode: WindowLayoutMode = rememberWindowLayoutMode()
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val isLandscapeDock = layoutMode == WindowLayoutMode.LandscapeSideDock
    val keyHeight = when (layoutMode) {
        WindowLayoutMode.PortraitStandard -> NumpadStandardKeyHeight
        WindowLayoutMode.PortraitCompactHeight, WindowLayoutMode.LandscapeSideDock -> NumpadCompactKeyHeight
    }
    val topPadding = 8.dp
    val bottomPadding = when (layoutMode) {
        WindowLayoutMode.PortraitStandard -> 24.dp
        WindowLayoutMode.PortraitCompactHeight, WindowLayoutMode.LandscapeSideDock -> 8.dp
    }
    val density = LocalDensity.current
    val containerHeightPx = LocalWindowInfo.current.containerSize.height
    val configHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val windowHeightDp = with(density) { containerHeightPx.toDp() }
        .takeIf { it > 0.dp } ?: configHeightDp
    val needsLandscapeScroll = isLandscapeDock && windowHeightDp < LandscapeScrollThresholdHeight

    Surface(
        modifier = modifier.then(
            if (isLandscapeDock) Modifier.width(NumpadSideDockWidth).fillMaxHeight()
            else Modifier.fillMaxWidth()
        ),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = SheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isLandscapeDock) Modifier.fillMaxHeight() else Modifier)
                .then(if (needsLandscapeScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(start = 16.dp, top = topPadding, end = 16.dp, bottom = bottomPadding)
        ) {
            NumpadEchoStrip(
                echoLabel = config.echoLabel,
                echoValue = config.echoValue,
                isValueSelected = config.isValueSelected,
                echoContext = config.echoContext,
                echoWarning = config.echoWarning,
                cancelLabel = config.cancelLabel,
                onCancel = config.onCancel,
                compact = isLandscapeDock
            )

            NumpadKeyGrid(
                decimalSeparatorEnabled = config.decimalSeparatorEnabled,
                contextStepAdd = config.contextStepAdd,
                contextStepSub = config.contextStepSub,
                showNextButton = config.showNextButton,
                showDoneButton = config.showDoneButton,
                nextLabel = config.nextLabel,
                doneLabel = config.doneLabel,
                keyMinHeight = keyHeight,
                fillVerticalSpace = isLandscapeDock && !needsLandscapeScroll,
                onKeyPress = config.onKeyPress,
                onBackspace = config.onBackspace,
                onContextAdd = config.onContextAdd,
                onContextSub = config.onContextSub,
                onNext = config.onNext,
                onDone = config.onDone
            )
        }
    }
}

@Composable
private fun NumpadEchoStrip(
    echoLabel: String?,
    echoValue: String?,
    isValueSelected: Boolean,
    echoContext: String?,
    echoWarning: String?,
    cancelLabel: String,
    onCancel: (() -> Unit)?,
    compact: Boolean = false
) {
    // Cancel stays fixed at the strip's leading edge, away from the numpad and backspace column.
    if (echoLabel != null || onCancel != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) SecondaryActionHeight else NumpadEchoHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            onCancel?.let { cancel ->
                NumpadCancelAction(label = cancelLabel, onClick = cancel)
            }
            if (echoLabel != null) {
                Text(
                    text = echoLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight(650),
                    maxLines = 1
                )
                if (echoContext != null && !compact) {
                    NumpadValueAndContext(
                        echoValue = echoValue,
                        isValueSelected = isValueSelected,
                        echoContext = echoContext,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    NumpadEchoValueText(
                        echoValue = echoValue,
                        isValueSelected = isValueSelected,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }
        Spacer(Modifier.height(NumpadKeyGap))
    }
    echoWarning?.let { warning ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = NumpadKeyGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Lucide.TriangleAlert,
                contentDescription = null,
                tint = numpadWarningColor(),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = warning,
                style = MaterialTheme.typography.bodySmall,
                color = numpadWarningColor(),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun NumpadEchoValueText(
    echoValue: String?,
    isValueSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val maxFontSize = IronLogTimerValue.fontSize
    val rawFloor = ironLogScaleIndependentFloor(
        floorDp = MaterialTheme.typography.headlineSmall.fontSize.value,
        max = maxFontSize
    )
    // Align to TextAutoSize.StepBased's 0.25.sp step so maxFontSize stays reachable at 1.3x fontScale.
    val minFontSize = (floor(rawFloor.value * 4f) / 4f).coerceAtLeast(1f).sp
    val hasDigits = !echoValue.isNullOrEmpty()
    val showSelectionBox = isValueSelected && hasDigits
    val showCaret = !isValueSelected && hasDigits
    val displayText = echoValue?.ifEmpty { "—" } ?: "—"
    val boxModifier = if (showSelectionBox) {
        modifier
            .background(MaterialTheme.colorScheme.primaryContainer, InputShape)
            .padding(horizontal = 4.dp)
    } else {
        modifier
    }
    Row(
        modifier = boxModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            // Em dash when nothing is typed, so the strip keeps its height under the thumb.
            text = displayText,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = IronLogTimerValue,
            color = if (showSelectionBox) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            autoSize = TextAutoSize.StepBased(
                minFontSize = minFontSize,
                maxFontSize = maxFontSize
            )
        )
        if (showCaret) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(24.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

// Gives the value its natural width but reserves space so the context is not squeezed to 0 dp at large text.
@Composable
private fun NumpadValueAndContext(
    echoValue: String?,
    isValueSelected: Boolean,
    echoContext: String,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            NumpadEchoValueText(echoValue = echoValue, isValueSelected = isValueSelected)
            Text(
                text = echoContext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
    ) { measurables, constraints ->
        val gapPx = NumpadKeyGap.roundToPx()
        val childBase = constraints.copy(minWidth = 0, minHeight = 0)
        if (!constraints.hasBoundedWidth) {
            val valuePlaceable = measurables[0].measure(childBase)
            val contextPlaceable = measurables[1].measure(childBase)
            val width = valuePlaceable.width + gapPx + contextPlaceable.width
            val height = maxOf(valuePlaceable.height, contextPlaceable.height, constraints.minHeight)
            return@Layout layout(width, height) {
                valuePlaceable.placeRelative(0, Alignment.CenterVertically.align(valuePlaceable.height, height))
                contextPlaceable.placeRelative(
                    valuePlaceable.width + gapPx,
                    Alignment.CenterVertically.align(contextPlaceable.height, height)
                )
            }
        }
        val avail = (constraints.maxWidth - gapPx).coerceAtLeast(0)
        val desiredContextPx = measurables[1].maxIntrinsicWidth(constraints.maxHeight)
        val reservedContextPx = desiredContextPx.coerceAtMost(
            minOf(NumpadContextMinWidth.roundToPx(), avail / 2)
        )
        val maxValuePx = (avail - reservedContextPx).coerceAtLeast(0)
        val valuePlaceable = measurables[0].measure(childBase.copy(maxWidth = maxValuePx))
        val contextWidth = (avail - valuePlaceable.width).coerceAtLeast(0)
        val contextPlaceable = measurables[1].measure(
            childBase.copy(minWidth = contextWidth, maxWidth = contextWidth)
        )
        val height = maxOf(valuePlaceable.height, contextPlaceable.height, constraints.minHeight)
            .coerceAtMost(constraints.maxHeight)
        layout(constraints.maxWidth, height) {
            valuePlaceable.placeRelative(0, Alignment.CenterVertically.align(valuePlaceable.height, height))
            contextPlaceable.placeRelative(
                valuePlaceable.width + gapPx,
                Alignment.CenterVertically.align(contextPlaceable.height, height)
            )
        }
    }
}

@Composable
private fun NumpadKeyGrid(
    decimalSeparatorEnabled: Boolean,
    contextStepAdd: String?,
    contextStepSub: String?,
    showNextButton: Boolean,
    showDoneButton: Boolean,
    nextLabel: String,
    doneLabel: String,
    keyMinHeight: Dp,
    fillVerticalSpace: Boolean,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onContextAdd: (() -> Unit)?,
    onContextSub: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onDone: (() -> Unit)?
) {
    val onSubClick: () -> Unit = remember(onContextSub) { { onContextSub?.invoke() } }
    val onAddClick: () -> Unit = remember(onContextAdd) { { onContextAdd?.invoke() } }
    val onNextClick: () -> Unit = remember(onNext) { { onNext?.invoke() } }
    val onDoneClick: () -> Unit = remember(onDone) { { onDone?.invoke() } }
    // Mobile digit order (1-2-3 on top, . 0 ⌫ at the bottom), + above −, Next above Save.
    Column(
        modifier = if (fillVerticalSpace) Modifier.fillMaxHeight() else Modifier,
        verticalArrangement = Arrangement.spacedBy(NumpadKeyGap)
    ) {
        val rowModifier = if (fillVerticalSpace) Modifier.weight(1f) else Modifier
        NumpadKeyRow(modifier = rowModifier) {
            DigitKey("1", keyMinHeight, onKeyPress)
            DigitKey("2", keyMinHeight, onKeyPress)
            DigitKey("3", keyMinHeight, onKeyPress)
            StepKey(contextStepAdd, keyMinHeight, onAddClick)
        }
        NumpadKeyRow(modifier = rowModifier) {
            DigitKey("4", keyMinHeight, onKeyPress)
            DigitKey("5", keyMinHeight, onKeyPress)
            DigitKey("6", keyMinHeight, onKeyPress)
            StepKey(contextStepSub, keyMinHeight, onSubClick)
        }
        NumpadKeyRow(modifier = rowModifier) {
            DigitKey("7", keyMinHeight, onKeyPress)
            DigitKey("8", keyMinHeight, onKeyPress)
            DigitKey("9", keyMinHeight, onKeyPress)
            if (showNextButton) {
                NumpadButton(
                    text = nextLabel,
                    modifier = Modifier.weight(1f),
                    keyMinHeight = keyMinHeight,
                    role = NumpadKeyRole.NEXT,
                    onClick = onNextClick
                )
            } else NumpadKeySpacer()
        }
        NumpadKeyRow(modifier = rowModifier) {
            if (decimalSeparatorEnabled) DigitKey(".", keyMinHeight, onKeyPress) else NumpadKeySpacer()
            DigitKey("0", keyMinHeight, onKeyPress)
            NumpadButton(
                modifier = Modifier.weight(1f),
                keyMinHeight = keyMinHeight,
                role = NumpadKeyRole.BACKSPACE,
                contentLabel = "Backspace",
                icon = Lucide.Delete,
                onClick = onBackspace
            )
            if (showDoneButton) {
                NumpadButton(
                    text = doneLabel,
                    modifier = Modifier.weight(1f),
                    keyMinHeight = keyMinHeight,
                    role = NumpadKeyRole.DONE,
                    onClick = onDoneClick
                )
            } else NumpadKeySpacer()
        }
    }
}

// The step key keeps its cell even when the field has no step; ASCII hyphen is normalized to U+2212.
@Composable
private fun RowScope.StepKey(step: String?, keyMinHeight: Dp, onClick: () -> Unit) {
    if (step == null) {
        NumpadKeySpacer()
    } else {
        val displayStep = if (step.startsWith('-')) "\u2212${step.drop(1)}" else step
        NumpadButton(
            text = displayStep,
            modifier = Modifier.weight(1f),
            keyMinHeight = keyMinHeight,
            role = NumpadKeyRole.STEP,
            onClick = onClick
        )
    }
}

@Composable
private fun NumpadKeyRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NumpadKeyGap),
        content = content
    )
}

@Composable
private fun RowScope.DigitKey(key: String, keyMinHeight: Dp, onKeyPress: (String) -> Unit) {
    val onClick = remember(key, onKeyPress) { { onKeyPress(key) } }
    NumpadButton(
        text = key,
        modifier = Modifier.weight(1f),
        keyMinHeight = keyMinHeight,
        onClick = onClick
    )
}

@Composable
private fun RowScope.NumpadKeySpacer() {
    Spacer(Modifier.weight(1f))
}

// Third tier: closes without writing the typed value.
@Composable
private fun NumpadCancelAction(label: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp),
        shape = ActionShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight(650),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// Warning colour against the pad surface; measured ≥ 4.5:1 in both themes.
@Composable
internal fun numpadWarningColor(): Color = signalPalette(SignalRole.WARNING).base

// Container and content always come in pairs from the role.
internal data class NumpadKeyColors(
    val container: Color,
    val content: Color,
    val border: BorderStroke? = null
)

@Composable
internal fun numpadKeyColors(role: NumpadKeyRole): NumpadKeyColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    return when (role) {
        // Frameless digit tiles raised above the pad surface vs. darker tonal action tiles.
        NumpadKeyRole.DIGIT ->
            NumpadKeyColors(
                container = if (isDark) scheme.surfaceContainerHighest else scheme.surfaceBright,
                content = scheme.onSurface
            )

        NumpadKeyRole.STEP, NumpadKeyRole.BACKSPACE, NumpadKeyRole.NEXT ->
            NumpadKeyColors(
                container = if (isDark) scheme.surfaceContainer else scheme.surfaceDim,
                content = scheme.onSurface
            )

        NumpadKeyRole.DONE -> NumpadKeyColors(scheme.primary, scheme.onPrimary)
    }
}

private val NumpadKeyRole.touchRole: TouchRole
    get() = when (this) {
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE -> TouchRole.KEY
        NumpadKeyRole.STEP -> TouchRole.TICK
        NumpadKeyRole.NEXT, NumpadKeyRole.DONE -> TouchRole.COMMIT
    }

@Composable
private fun NumpadButton(
    text: String = "",
    modifier: Modifier = Modifier,
    keyMinHeight: Dp = PrimaryActionHeight,
    role: NumpadKeyRole = NumpadKeyRole.DIGIT,
    // Keys without self-explanatory text (⌫) get a label.
    contentLabel: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val colors = numpadKeyColors(role)
    val haptic = LocalHapticFeedback.current
    val textStyle = when (role) {
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE ->
            IronLogNumpadDigit.copy(fontWeight = FontWeight(650))

        else -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650))
    }
    val repeatable = role == NumpadKeyRole.BACKSPACE || role == NumpadKeyRole.STEP
    if (repeatable) {
        val action = onClick
        RepeatablePressBox(
            onStep = action,
            repeatDelayMs = if (role == NumpadKeyRole.BACKSPACE) BackspaceRepeatDelayMs else StepRepeatDelayMs,
            pressedShape = ActionShape,
            modifier = modifier
                .heightIn(min = keyMinHeight)
                .clip(ActionShape)
                .background(colors.container, ActionShape)
                .semantics(mergeDescendants = true) {
                    this.role = Role.Button
                    if (contentLabel != null) contentDescription = contentLabel
                    onClick(label = contentLabel ?: text) {
                        action()
                        true
                    }
                }
        ) {
            NumpadKeyContent(
                text = text,
                icon = icon,
                textStyle = textStyle,
                contentColor = colors.content
            )
        }
    } else {
        Surface(
            onClick = {
                haptic.perform(role.touchRole)
                onClick()
            },
            modifier = modifier
                .heightIn(min = keyMinHeight)
                .then(
                    if (contentLabel != null) Modifier.semantics { contentDescription = contentLabel }
                    else Modifier
                ),
            shape = ActionShape,
            color = colors.container,
            border = colors.border
        ) {
            NumpadKeyContent(
                text = text,
                icon = icon,
                textStyle = textStyle,
                contentColor = colors.content
            )
        }
    }
}

@Composable
private fun NumpadKeyContent(
    text: String,
    icon: ImageVector?,
    textStyle: androidx.compose.ui.text.TextStyle,
    contentColor: Color
) {
    Box(contentAlignment = Alignment.Center) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Text(
                text = text,
                style = textStyle,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = ironLogScaleIndependentFloor(14f, textStyle.fontSize),
                    maxFontSize = textStyle.fontSize
                )
            )
        }
    }
}
