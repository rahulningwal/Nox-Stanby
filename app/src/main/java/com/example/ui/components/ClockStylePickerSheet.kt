package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClockOrientation
import com.example.model.ClockStyle
import com.example.model.NoxColors
import com.example.ui.clocks.ClockRenderer
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PureWhite
import java.time.LocalDateTime

enum class ClockStyleCategory(val label: String) {
    ALL("ALL"),
    VECTOR("VECTOR"),
    DOT_LED("DOT / LED"),
    TYPE("TYPE"),
    CLASSIC("CLASSIC");

    fun matches(style: ClockStyle): Boolean = when (this) {
        ALL -> true
        VECTOR -> style in setOf(
            ClockStyle.RADAR_SWEEP,
            ClockStyle.ORBIT_RINGS,
            ClockStyle.BINARY_GLYPH,
            ClockStyle.CHRONO_GAUGE,
            ClockStyle.MINIMAL_ANALOG,
            ClockStyle.DOT_ANALOG
        )
        DOT_LED -> style in setOf(
            ClockStyle.NOTHING_DOT_MATRIX,
            ClockStyle.RETRO_LED,
            ClockStyle.SQUARE_PIXEL,
            ClockStyle.NTYPE_82
        )
        TYPE -> style in setOf(
            ClockStyle.MINIMAL_DIGITAL,
            ClockStyle.MINIMAL_THIN,
            ClockStyle.VERTICAL_STACKED,
            ClockStyle.AVENDISK,
            ClockStyle.GENIUS_TECHNO
        )
        CLASSIC -> style in setOf(
            ClockStyle.FLIP_CLOCK,
            ClockStyle.CAMILLA_SCRIPT,
            ClockStyle.RICHMOND,
            ClockStyle.VEILED_ORACLE
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockStylePickerSheet(
    selectedStyle: ClockStyle,
    colorHex: String,
    is24Hour: Boolean,
    orientation: ClockOrientation,
    now: LocalDateTime,
    onSelectStyle: (ClockStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeCategory by remember { mutableStateOf(ClockStyleCategory.ALL) }
    val filteredStyles = remember(activeCategory) {
        ClockStyle.entries.filter { activeCategory.matches(it) }
    }
    val previewColor = remember(colorHex) { NoxColors.parseHex(colorHex) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.background,
        contentColor = cs.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(NothingRed)
                    )
                    Text(
                        text = "CLOCK STYLES",
                        fontFamily = NType82FontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.4.sp,
                        color = cs.onBackground
                    )
                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${filteredStyles.size}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("clock_styles_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close clock styles",
                        tint = cs.onSurface
                    )
                }
            }

            // Category Filter Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ClockStyleCategory.entries) { category ->
                    val active = activeCategory == category
                    val bg by animateColorAsState(
                        targetValue = if (active) cs.primary else cs.surfaceContainer,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "cat_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (active) cs.onPrimary else cs.onSurfaceVariant,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "cat_fg"
                    )
                    Surface(
                        shape = CircleShape,
                        color = bg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (!active) haptics.tap()
                                activeCategory = category
                            }
                            .testTag("clock_cat_${category.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = category.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = fg
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Native Grid of Live Clock Style Cards
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredStyles, key = { it.id }) { style ->
                    val selected = style == selectedStyle
                    val cardBg by animateColorAsState(
                        targetValue = if (selected) cs.primary else cs.surfaceContainer,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "style_card_bg"
                    )
                    val titleColor by animateColorAsState(
                        targetValue = if (selected) cs.onPrimary else cs.onSurface,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "style_card_title"
                    )
                    val descColor = if (selected) cs.onPrimary.copy(alpha = 0.72f) else cs.onSurfaceVariant

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                haptics.tap()
                                onSelectStyle(style)
                                onDismiss()
                            }
                            .testTag("sheet_clock_style_${style.id}")
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            // Live AMOLED black clock window
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AmoledBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                ClockRenderer(
                                    style = style,
                                    dateTime = now,
                                    is24Hour = is24Hour,
                                    showSeconds = false,
                                    showAmPm = false,
                                    color = previewColor,
                                    orientation = orientation,
                                    scale = 0.64f,
                                    compact = true,
                                    animateTransitions = false
                                )

                                // Short code badge top-left
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(7.dp)
                                ) {
                                    Text(
                                        text = style.shortLabel,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.sp,
                                        letterSpacing = 0.8.sp,
                                        color = PureWhite.copy(alpha = 0.86f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = NothingRed,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(9.dp))

                            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text(
                                    text = style.displayName,
                                    fontFamily = NType82FontFamily,
                                    fontSize = 14.sp,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = style.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 11.sp,
                                    color = descColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
