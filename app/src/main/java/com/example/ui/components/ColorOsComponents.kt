package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ColorOsBlue
import com.example.ui.theme.ColorOsSwitchTrackOffDark
import com.example.ui.theme.ColorOsSwitchTrackOffLight

/**
 * Reusable ColorOS 17 Luminous Flow specular glass edge highlight brush.
 * Produces crisp top and bottom curved specular catchlights matching ColorOS 17 Flow chrome.
 */
fun colorOsFlowRimBrush(
    isDark: Boolean,
    isAccent: Boolean = false
): Brush {
    return when {
        isAccent -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.46f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.22f)
            )
        )
        isDark -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.20f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                Color.White.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.78f)
            )
        )
    }
}

/**
 * Darker smoked-glass interior gradient for ColorOS 17 floating controls so buttons
 * and rims remain crisp and unmistakably visible in both Dark and Light modes.
 */
fun colorOsFlowFillBrush(isDark: Boolean): Brush {
    return if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2B2B2F),
                Color(0xFF212124)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFD8DCE5),
                Color(0xFFCCD1DC)
            )
        )
    }
}

/**
 * Signature ColorOS 17 circular smoked-glass top bar action button with luminous Flow rim.
 */
@Composable
fun ColorOsCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fillBrush = colorOsFlowFillBrush(isDark = isDark)
    val rimBrush = colorOsFlowRimBrush(isDark = isDark)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .shadow(
                elevation = if (isDark) 8.dp else 10.dp,
                shape = CircleShape,
                ambientColor = if (isDark) Color(0x88000000) else Color(0x45000000),
                spotColor = if (isDark) Color(0x99000000) else Color(0x52000000)
            )
            .clip(CircleShape)
            .background(brush = fillBrush, shape = CircleShape)
            .border(
                width = if (isDark) 1.15.dp else 1.4.dp,
                brush = rimBrush,
                shape = CircleShape
            )
            .then(
                if (!isDark) {
                    Modifier.border(
                        width = 0.6.dp,
                        color = Color.Black.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * ColorOS 17 full-capsule glass-rimmed search bar pill modeled directly on the
 * ColorOS 17 Search bar (48dp height, 24dp radius, smoked fill, Flow rim highlight).
 */
@Composable
fun ColorOsSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    autoFocus: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val focusRequester = remember { FocusRequester() }
    val pillFill = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF1F1F22), Color(0xFF18181B))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFDCE0E9), Color(0xFFD2D7E2))
        )
    }
    val rimBrush = colorOsFlowRimBrush(isDark = isDark)

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(brush = pillFill, shape = RoundedCornerShape(24.dp))
            .border(
                width = if (isDark) 1.1.dp else 1.3.dp,
                brush = rimBrush,
                shape = RoundedCornerShape(24.dp)
            )
            .then(
                if (!isDark) {
                    Modifier.border(
                        width = 0.6.dp,
                        color = Color.Black.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(24.dp)
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(ColorOsBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("search_messages_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * ColorOS 17 grouped container card (24dp corner radius, #141416 dark graphite or #FFFFFF light).
 */
@Composable
fun ColorOsGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Understated ColorOS 17 sentence-case section label sitting cleanly above grouped cards
 * (e.g., "Recently captured", "Last 24 hours", "Volume").
 */
@Composable
fun ColorOsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        trailing?.invoke()
    }
}

/**
 * Inset hairline divider separating rows inside a [ColorOsGroupedCard].
 */
@Composable
fun ColorOsDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 18.dp),
        thickness = 0.65.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

/**
 * Authentic Oppo ColorOS 17 capsule toggle switch with #1677FF active blue track
 * and pure white floating thumb.
 */
@Composable
fun ColorOsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val offTrack = if (isDark) ColorOsSwitchTrackOffDark else ColorOsSwitchTrackOffLight

    val trackColor by animateColorAsState(
        targetValue = if (checked) ColorOsBlue else offTrack,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "coloros_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "coloros_switch_thumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Authentic ColorOS 17 circular radio indicator (electric blue ring with white inner dot when selected).
 */
@Composable
fun ColorOsRadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val unselectedBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) ColorOsBlue else Color.Transparent)
            .border(
                width = if (selected) 0.dp else 1.5.dp,
                color = if (selected) Color.Transparent else unselectedBorder,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

data class ColorOsRadioOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Signature ColorOS 17 3-column segmented radio card (modeled directly on the
 * Ring / Vibrate / Silent card in ColorOS 17 Sound & vibration settings).
 */
@Composable
fun <T> ColorOsSegmentedRadioCard(
    options: List<ColorOsRadioOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    ColorOsGroupedCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option.value == selectedValue
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            role = Role.RadioButton,
                            onClick = { onSelect(option.value) }
                        )
                        .padding(vertical = 6.dp)
                        .testTag(option.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(Modifier.height(2.dp))
                    ColorOsRadioIndicator(selected = isSelected)
                }

                if (index < options.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(0.65.dp)
                            .fillMaxHeight(0.75f)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
        }
    }
}

/**
 * Thick rounded-pill ColorOS 17 discrete step slider (modeled on the Volume sliders
 * in ColorOS 17 Sound & vibration settings).
 */
@Composable
fun ColorOsSteppedSlider(
    selectedIndex: Int,
    stepCount: Int,
    onStepSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val trackBg = if (isDark) ColorOsSwitchTrackOffDark else ColorOsSwitchTrackOffLight
    val fraction = if (stepCount <= 1) 1f else selectedIndex.toFloat() / (stepCount - 1).toFloat()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(stepCount) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val target = (ratio * (stepCount - 1)).toInt().let { base ->
                        val next = (base + 1).coerceAtMost(stepCount - 1)
                        val baseRatio = base.toFloat() / (stepCount - 1)
                        val nextRatio = next.toFloat() / (stepCount - 1)
                        if (kotlin.math.abs(ratio - nextRatio) < kotlin.math.abs(ratio - baseRatio)) next else base
                    }
                    onStepSelected(target)
                }
            }
            .pointerInput(stepCount) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val target = kotlin.math.round(ratio * (stepCount - 1)).toInt()
                        .coerceIn(0, stepCount - 1)
                    onStepSelected(target)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidth = maxWidth
        val trackHeight = 24.dp
        val minFillWidth = 28.dp
        val fillWidth by animateDpAsState(
            targetValue = minFillWidth + (totalWidth - minFillWidth) * fraction,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "coloros_slider_fill"
        )

        // Inactive pill track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(trackBg)
        )

        // Active blue pill track with inset pure-white knob on the right end
        Box(
            modifier = Modifier
                .width(fillWidth)
                .height(trackHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(ColorOsBlue),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Small crisp rounded-square app glyph badge matching ColorOS 17 Notification history rows.
 */
@Composable
fun ColorOsAppMiniBadge(
    appName: String,
    isPinned: Boolean,
    modifier: Modifier = Modifier
) {
    val accentPalette = listOf(
        Color(0xFFE53955), // Crimson (like BitChord)
        Color(0xFF5865F2), // Blurple (like Discord)
        Color(0xFF1677FF), // ColorOS Blue
        Color(0xFF00B894), // Emerald
        Color(0xFFFF8F00), // Amber
        Color(0xFF7C4DFF)  // Indigo
    )
    val badgeColor = if (isPinned) {
        ColorOsBlue
    } else {
        accentPalette[kotlin.math.abs(appName.hashCode()) % accentPalette.size]
    }
    val initial = appName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = badgeColor,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier.size(20.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}
