package com.georgearn.showtracker.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

internal val GlassNavBarHeight = 64.dp
internal val GlassNavBarMargin = 12.dp
private val BarPadding = 6.dp

/** Spring shared by the sliding indicator and icon pop: settles quickly with a small overshoot. */
private val BarSpring = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)

/**
 * Floating capsule nav bar in frosted glass (Haze): a heavy blur of the screen behind it, tinted
 * with the surface colour so labels stay legible, a hairline rim lit from the top, and a soft
 * shadow. The selected tab is marked by one pill that slides between tabs.
 */
@Composable
internal fun GlassNavBar(
    hazeState: HazeState,
    destinations: List<TopLevelDestination>,
    currentRoute: Route?,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val frost = remember(colors.surface) {
        HazeBlurStyle {
            blurRadius(24.dp)
            noiseFactor(0.06f)
            backgroundColor(colors.surface)
            colorEffects(listOf(HazeColorEffect.tint(colors.surface.copy(alpha = 0.55f))))
        }
    }
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassNavBarHeight)
            // Claims every touch inside the capsule (rim and gaps included) without consuming it,
            // so taps there never reach the screen scrolling underneath; the tab items still get theirs.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
    ) {
        Box(
            Modifier
                .matchParentSize()
                .shadow(20.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
                .clip(CircleShape)
                .hazeBlur(HazeInput.Sources(hazeState), frost)
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))),
                    CircleShape
                )
        )

        val itemWidth = (maxWidth - BarPadding * 2) / destinations.size
        if (selectedIndex >= 0) {
            val indicatorX by animateDpAsState(
                targetValue = BarPadding + itemWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "navIndicatorX"
            )
            Box(
                Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(vertical = BarPadding)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.18f))
            )
        }

        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = BarPadding),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val contentColor by animateColorAsState(
                    if (selected) colors.primary else colors.onSurfaceVariant,
                    label = "navItemColor"
                )
                val iconScale by animateFloatAsState(if (selected) 1.12f else 1f, BarSpring, label = "navIconScale")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = BarPadding)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(dest) }
                        )
                        .semantics { this.selected = selected },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.scale(iconScale)
                        )
                        Text(dest.label, style = MaterialTheme.typography.labelSmall, color = contentColor)
                    }
                }
            }
        }
    }
}
