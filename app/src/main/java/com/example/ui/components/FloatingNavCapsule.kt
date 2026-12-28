package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

enum class NoxTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    CUSTOMIZE(R.string.nav_customize, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_customize"),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

private val NAV_SLOT_WIDTH = 64.dp
private val NAV_SLOT_HEIGHT = 48.dp
private val NAV_SLOT_GAP = 6.dp

@Composable
fun FloatingNavCapsule(
    selectedTab: NoxTab,
    onSelectTab: (NoxTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    val selectedIndex = NoxTab.entries.indexOf(selectedTab).coerceAtLeast(0)
    val indicatorOffsetX by animateDpAsState(
        targetValue = (NAV_SLOT_WIDTH + NAV_SLOT_GAP) * selectedIndex,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessHigh
        ),
        label = "nav_indicator_slide"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        cs.background.copy(alpha = 0.85f),
                        cs.background
                    )
                )
            )
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = cs.surfaceContainer.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                // Smooth sliding active pill indicator behind icons
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffsetX)
                        .width(NAV_SLOT_WIDTH)
                        .height(NAV_SLOT_HEIGHT)
                        .clip(CircleShape)
                        .background(cs.primary)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    NoxTab.entries.forEachIndexed { index, tab ->
                        val selected = tab == selectedTab
                        val iconColor by animateColorAsState(
                            targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            animationSpec = spring(stiffness = Spring.StiffnessHigh),
                            label = "nav_icon_tint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = 0.75f,
                                stiffness = Spring.StiffnessHigh
                            ),
                            label = "nav_icon_scale"
                        )

                        Box(
                            modifier = Modifier
                                .padding(end = if (index < NoxTab.entries.lastIndex) NAV_SLOT_GAP else 0.dp)
                                .testTag(tab.testTag)
                                .width(NAV_SLOT_WIDTH)
                                .height(NAV_SLOT_HEIGHT)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!selected) haptics.tap()
                                    onSelectTab(tab)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = iconColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
