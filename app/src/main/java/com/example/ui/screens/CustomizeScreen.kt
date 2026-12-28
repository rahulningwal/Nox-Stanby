package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CitySearchResult
import com.example.data.ColorPresetEntity
import com.example.data.LayoutPresetEntity
import com.example.data.WorldClockCityEntity
import com.example.model.ClockAlignment
import com.example.model.ClockOrientation
import com.example.model.ClockStyle
import com.example.model.NoxColors
import com.example.model.NoxPreferences
import com.example.model.StandbyDoubleTapAction
import com.example.model.StandbyLayoutMode
import com.example.model.TemperatureUnit
import com.example.model.WidgetInstance
import com.example.model.WidgetSpacing
import com.example.model.WidgetType
import com.example.ui.clocks.ClockRenderer
import com.example.ui.components.ClockStylePickerSheet
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.NoxCard
import com.example.ui.components.NoxHairlineDivider
import com.example.ui.components.NoxSectionHeader
import com.example.ui.components.NoxSliderRow
import com.example.ui.components.NoxSwitchRow
import com.example.ui.components.StandbyDisplayCanvas
import com.example.ui.components.SwipeableStandbyPreview
import com.example.ui.components.rememberNoxHaptics
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PureWhite
import com.example.ui.widgets.WidgetLiveData

private enum class CustomizeSubTab(val label: String) {
    CLOCK("CLOCK"),
    WIDGETS("WIDGETS"),
    COLORS("COLORS"),
    PRESETS("PRESETS")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    prefs: NoxPreferences,
    nightModeActive: Boolean,
    liveData: WidgetLiveData,
    layoutPresets: List<LayoutPresetEntity>,
    customColors: List<ColorPresetEntity>,
    worldClockCities: List<WorldClockCityEntity>,
    cityResults: List<CitySearchResult>,
    weatherStatus: String?,
    onSetClockStyle: (ClockStyle) -> Unit,
    onCycleClock: (Int) -> Unit,
    showSwipeTutorial: Boolean = false,
    onTutorialCompleted: () -> Unit = {},
    onSetClockOrientation: (ClockOrientation) -> Unit,
    onSetIs24Hour: (Boolean) -> Unit,
    onSetShowSeconds: (Boolean) -> Unit,
    onSetShowAmPm: (Boolean) -> Unit,
    onSetClockScale: (Float) -> Unit,
    onSetStandbyUnifiedScale: (Float) -> Unit,
    onSetClockOffset: (Float, Float) -> Unit,
    onSetClockOpacity: (Float) -> Unit,
    onSetClockAlignment: (ClockAlignment) -> Unit,
    onSetStandbyLayoutMode: (StandbyLayoutMode) -> Unit,
    onSetShowStandbyDivider: (Boolean) -> Unit,
    onSetWidgetSpacing: (WidgetSpacing) -> Unit,
    onSetClockGlowEnabled: (Boolean) -> Unit,
    onSetStandbyPaddingDp: (Int) -> Unit,
    onSetStandbyClockRatio: (Float) -> Unit,
    onSetSwapClockWidgets: (Boolean) -> Unit,
    onSetLowBatteryRedTint: (Boolean) -> Unit,
    onSetStandbyDoubleTapAction: (StandbyDoubleTapAction) -> Unit,
    onSetClockColor: (String) -> Unit,
    onApplyColorToAll: (String) -> Unit,
    onResetColors: () -> Unit,
    onSaveCustomColor: (String, String) -> Unit,
    onDeleteCustomColor: (String) -> Unit,
    onAddWidget: (WidgetType) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String, Int) -> Unit,
    onReorderWidget: (Int, Int) -> Unit,
    onSetWidgetColor: (String, String) -> Unit,
    onUpdateWidget: (String, (WidgetInstance) -> WidgetInstance) -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onRefreshWeather: () -> Unit,
    onSetWeatherUnit: (TemperatureUnit) -> Unit,
    onAddWorldClock: (String, String) -> Unit,
    onRemoveWorldClock: (Int) -> Unit,
    onSetTimerDuration: (Int) -> Unit,
    onSaveLayoutPreset: (String) -> Unit,
    onApplyLayoutPreset: (LayoutPresetEntity) -> Unit,
    onDeleteLayoutPreset: (Int) -> Unit,
    onExportPresetsJson: () -> String,
    onImportPresetsJson: (String, (Result<Int>) -> Unit) -> Unit,
    onResetClockWidgets: () -> Unit,
    onResetLayout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedSubTab by remember { mutableStateOf(CustomizeSubTab.CLOCK) }
    var showClockColorPicker by remember { mutableStateOf(false) }

    val exportPresetsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = onExportPresetsJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open file")
        }.onSuccess {
            android.widget.Toast.makeText(context, "Presets exported to File Manager", android.widget.Toast.LENGTH_SHORT).show()
        }.onFailure {
            android.widget.Toast.makeText(context, "Export failed", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val importPresetsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read file")
        }.onSuccess { json ->
            onImportPresetsJson(json) { res ->
                res.onSuccess { count ->
                    android.widget.Toast.makeText(context, "Imported $count preset${if (count == 1) "" else "s"}", android.widget.Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    android.widget.Toast.makeText(context, err.message ?: "Invalid preset file", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }.onFailure {
            android.widget.Toast.makeText(context, "Import failed", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    var showAllStylesSheet by remember { mutableStateOf(false) }
    var colorPickerWidget by remember { mutableStateOf<WidgetInstance?>(null) }
    var presetName by remember { mutableStateOf("") }

    if (showAllStylesSheet) {
        ClockStylePickerSheet(
            selectedStyle = prefs.clockStyle,
            colorHex = prefs.clockColorHex,
            is24Hour = prefs.is24Hour,
            orientation = prefs.clockOrientation,
            now = liveData.now,
            onSelectStyle = onSetClockStyle,
            onDismiss = { showAllStylesSheet = false }
        )
    }

    if (showClockColorPicker) {
        ColorPickerDialog(
            title = "Clock Color",
            initialHex = prefs.clockColorHex,
            recentHexes = prefs.recentColorHexes,
            savedPresets = customColors,
            onDismiss = { showClockColorPicker = false },
            onSelectHex = onSetClockColor,
            onSavePreset = onSaveCustomColor,
            onDeletePreset = onDeleteCustomColor,
            onApplyToAll = onApplyColorToAll,
            onResetDefault = onResetColors
        )
    }

    colorPickerWidget?.let { widget ->
        ColorPickerDialog(
            title = "${widget.type.displayName} Color",
            initialHex = widget.colorHex,
            recentHexes = prefs.recentColorHexes,
            savedPresets = customColors,
            onDismiss = { colorPickerWidget = null },
            onSelectHex = { hex -> onSetWidgetColor(widget.id, hex) },
            onSavePreset = onSaveCustomColor,
            onDeletePreset = onDeleteCustomColor,
            onApplyToAll = onApplyColorToAll,
            onResetDefault = { onSetWidgetColor(widget.id, "#FFFFFF") }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CUSTOMIZE",
                    fontFamily = NType82FontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 24.sp,
                    letterSpacing = 1.4.sp,
                    color = cs.onBackground
                )
                IconButton(
                    onClick = {
                        haptics.click()
                        onResetLayout()
                    },
                    modifier = Modifier.testTag("customize_reset_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reset layout", tint = cs.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pinned Standby preview (always pure AMOLED black; swipe up/down to switch clock face)
            SwipeableStandbyPreview(
                clockStyle = prefs.clockStyle,
                onCycleClock = onCycleClock,
                showGestureTutorial = showSwipeTutorial,
                onTutorialCompleted = onTutorialCompleted,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.05f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(AmoledBlack)
                    .testTag("customize_live_preview")
            ) {
                StandbyDisplayCanvas(
                    prefs = prefs,
                    liveData = liveData,
                    landscape = true,
                    nightModeActive = nightModeActive,
                    compact = true,
                    interactiveWidgets = false
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainer)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CustomizeSubTab.entries.forEach { tab ->
                    val active = tab == selectedSubTab
                    val tabBg by animateColorAsState(
                        targetValue = if (active) cs.primary else Color.Transparent,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "subtab_bg"
                    )
                    val tabFg by animateColorAsState(
                        targetValue = if (active) cs.onPrimary else cs.onSurfaceVariant,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "subtab_fg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(tabBg)
                            .clickable {
                                if (!active) haptics.tap()
                                selectedSubTab = tab
                            }
                            .testTag("customize_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = tabFg
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedSubTab,
                transitionSpec = {
                    val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { w -> dir * (w / 8) })
                        .togetherWith(
                            fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { w -> -dir * (w / 10) }
                        )
                },
                label = "customize_subtab_transition",
                modifier = Modifier.weight(1f)
            ) { currentSubTab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 112.dp)
                ) {
                    when (currentSubTab) {
                        CustomizeSubTab.CLOCK -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp, bottom = 8.dp, start = 4.dp, end = 0.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(NothingRed)
                                )
                                Text(
                                    text = "STYLES",
                                    fontFamily = NType82FontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.6.sp,
                                    color = cs.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.click()
                                        showAllStylesSheet = true
                                    }
                                    .testTag("clock_styles_more_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "MORE",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp,
                                        color = cs.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "See all clock styles",
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ClockStyle.entries, key = { it.id }) { style ->
                                val selected = prefs.clockStyle == style
                                val cardBg by animateColorAsState(
                                    targetValue = if (selected) cs.primary else cs.surfaceContainer,
                                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                                    label = "inline_style_bg"
                                )
                                val labelColor by animateColorAsState(
                                    targetValue = if (selected) cs.onPrimary else cs.onSurface,
                                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                                    label = "inline_style_fg"
                                )

                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = cardBg,
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable {
                                            haptics.tap()
                                            onSetClockStyle(style)
                                        }
                                        .testTag("clock_style_${style.id}")
                                ) {
                                    Column(modifier = Modifier.padding(7.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(AmoledBlack),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ClockRenderer(
                                                style = style,
                                                dateTime = liveData.now,
                                                is24Hour = prefs.is24Hour,
                                                showSeconds = false,
                                                showAmPm = false,
                                                color = NoxColors.parseHex(prefs.clockColorHex),
                                                orientation = prefs.clockOrientation,
                                                scale = 0.60f,
                                                compact = true,
                                                animateTransitions = false
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(7.dp),
                                                color = Color.White.copy(alpha = 0.12f),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            ) {
                                                Text(
                                                    text = style.shortLabel,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 8.sp,
                                                    color = PureWhite.copy(alpha = 0.85f),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = NothingRed,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(
                                            text = style.displayName,
                                            fontFamily = NType82FontFamily,
                                            fontSize = 13.sp,
                                            color = labelColor,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        NoxSectionHeader(title = "2-in-1 Size")
                        NoxCard {
                            val unifiedPct = (prefs.standbyUnifiedScale * 100).toInt()
                            val isDefaultUnified = kotlin.math.abs(prefs.standbyUnifiedScale - 1.0f) < 0.01f
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.surfaceContainerHigh
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Schedule,
                                                    contentDescription = null,
                                                    tint = cs.onSurface,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "+",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    color = cs.onSurfaceVariant
                                                )
                                                Icon(
                                                    imageVector = Icons.Outlined.Widgets,
                                                    contentDescription = null,
                                                    tint = cs.onSurface,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Clock & Widgets",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onSurface
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!isDefaultUnified) {
                                            Surface(
                                                shape = CircleShape,
                                                color = cs.surfaceContainerHigh,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        haptics.tap()
                                                        onSetStandbyUnifiedScale(1.0f)
                                                    }
                                                    .testTag("unified_size_reset")
                                            ) {
                                                Text(
                                                    text = "100%",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    color = cs.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "$unifiedPct%",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = cs.onSurface
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Slider(
                                    value = prefs.standbyUnifiedScale,
                                    onValueChange = onSetStandbyUnifiedScale,
                                    valueRange = 0.65f..1.40f,
                                    onValueChangeFinished = { haptics.tap() },
                                    modifier = Modifier.testTag("unified_standby_size_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = cs.primary,
                                        activeTrackColor = cs.primary,
                                        inactiveTrackColor = cs.outlineVariant
                                    )
                                )
                            }
                        }

                        NoxSectionHeader(title = "Orientation")
                        NoxCard {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClockOrientation.entries.forEach { orient ->
                                    SelectablePill(
                                        label = orient.label.uppercase(),
                                        selected = prefs.clockOrientation == orient,
                                        onClick = {
                                            haptics.tap()
                                            onSetClockOrientation(orient)
                                        }
                                    )
                                }
                            }
                        }

                        NoxSectionHeader(title = "Standby Layout")
                        NoxCard {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("LAYOUT MODE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StandbyLayoutMode.entries.forEach { mode ->
                                        SelectablePill(
                                            label = mode.label.uppercase(),
                                            selected = prefs.standbyLayoutMode == mode,
                                            onClick = { onSetStandbyLayoutMode(mode) }
                                        )
                                    }
                                }
                                Text("CLOCK ALIGN", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ClockAlignment.entries.forEach { align ->
                                        SelectablePill(
                                            label = align.label.uppercase(),
                                            selected = prefs.clockAlignment == align,
                                            onClick = { onSetClockAlignment(align) }
                                        )
                                    }
                                }
                                Text("WIDGET SPACING", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WidgetSpacing.entries.forEach { spacing ->
                                        SelectablePill(
                                            label = spacing.label.uppercase(),
                                            selected = prefs.widgetSpacing == spacing,
                                            onClick = { onSetWidgetSpacing(spacing) }
                                        )
                                    }
                                }
                                Text("DOUBLE TAP", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StandbyDoubleTapAction.entries.forEach { action ->
                                        SelectablePill(
                                            label = action.label.uppercase(),
                                            selected = prefs.standbyDoubleTapAction == action,
                                            onClick = { onSetStandbyDoubleTapAction(action) }
                                        )
                                    }
                                }
                            }
                            NoxHairlineDivider()
                            NoxSwitchRow(
                                title = "Divider Line",
                                checked = prefs.showStandbyDivider,
                                onCheckedChange = onSetShowStandbyDivider
                            )
                            NoxHairlineDivider()
                            NoxSwitchRow(
                                title = "Swap Sides",
                                checked = prefs.swapClockWidgets,
                                onCheckedChange = onSetSwapClockWidgets
                            )
                            NoxHairlineDivider()
                            NoxSwitchRow(
                                title = "Low Battery Red",
                                checked = prefs.lowBatteryRedTint,
                                onCheckedChange = onSetLowBatteryRedTint
                            )
                            NoxHairlineDivider()
                            NoxSliderRow(
                                title = "Edge Margin",
                                valueLabel = "${prefs.standbyPaddingDp}dp",
                                value = prefs.standbyPaddingDp.toFloat(),
                                valueRange = 12f..56f,
                                onValueChange = { onSetStandbyPaddingDp(it.toInt()) }
                            )
                            NoxHairlineDivider()
                            NoxSliderRow(
                                title = "Split Ratio",
                                valueLabel = "${String.format("%.2f", prefs.standbyClockRatio)}x",
                                value = prefs.standbyClockRatio,
                                valueRange = 0.85f..1.75f,
                                onValueChange = onSetStandbyClockRatio
                            )
                        }

                        NoxSectionHeader(title = "Format")
                        NoxCard {
                            NoxSwitchRow(title = "24-Hour", checked = prefs.is24Hour, onCheckedChange = onSetIs24Hour)
                            NoxHairlineDivider()
                            NoxSwitchRow(title = "Seconds", checked = prefs.showSeconds, onCheckedChange = onSetShowSeconds)
                            NoxHairlineDivider()
                            NoxSwitchRow(title = "AM / PM", checked = prefs.showAmPm, onCheckedChange = onSetShowAmPm)
                            NoxHairlineDivider()
                            NoxSwitchRow(title = "Glow", checked = prefs.clockGlowEnabled, onCheckedChange = onSetClockGlowEnabled)
                            NoxHairlineDivider()
                            NoxSliderRow(
                                title = "Opacity",
                                valueLabel = "${(prefs.clockOpacity * 100).toInt()}%",
                                value = prefs.clockOpacity,
                                valueRange = 0.35f..1.0f,
                                onValueChange = onSetClockOpacity
                            )
                            NoxHairlineDivider()
                            NoxSliderRow(
                                title = "Size",
                                valueLabel = "${(prefs.clockScale * 100).toInt()}%",
                                value = prefs.clockScale,
                                valueRange = 0.65f..1.45f,
                                onValueChange = onSetClockScale
                            )
                            NoxHairlineDivider()
                            NoxSliderRow(
                                title = "Offset X",
                                valueLabel = "${prefs.clockOffsetX.toInt()}dp",
                                value = prefs.clockOffsetX,
                                valueRange = -80f..80f,
                                onValueChange = { onSetClockOffset(it, prefs.clockOffsetY) }
                            )
                            NoxHairlineDivider()
                            NoxSliderRow(
                                title = "Offset Y",
                                valueLabel = "${prefs.clockOffsetY.toInt()}dp",
                                value = prefs.clockOffsetY,
                                valueRange = -80f..80f,
                                onValueChange = { onSetClockOffset(prefs.clockOffsetX, it) }
                            )
                        }
                    }

                    CustomizeSubTab.WIDGETS -> {
                        CustomizeWidgetsTab(
                            prefs = prefs,
                            worldClockCities = worldClockCities,
                            cityResults = cityResults,
                            weatherStatus = weatherStatus,
                            onAddWidget = onAddWidget,
                            onRemoveWidget = onRemoveWidget,
                            onMoveWidget = onMoveWidget,
                            onReorderWidget = onReorderWidget,
                            onPickWidgetColor = { colorPickerWidget = it },
                            onUpdateWidget = onUpdateWidget,
                            onSearchCities = onSearchCities,
                            onSelectCity = onSelectCity,
                            onRefreshWeather = onRefreshWeather,
                            onSetWeatherUnit = onSetWeatherUnit,
                            onAddWorldClock = onAddWorldClock,
                            onRemoveWorldClock = onRemoveWorldClock,
                            onSetTimerDuration = onSetTimerDuration,
                            onResetClockWidgets = onResetClockWidgets
                        )
                    }

                    CustomizeSubTab.COLORS -> {
                        NoxSectionHeader(title = "Clock Color", accentDot = true)
                        NoxCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    NoxColors.presets.forEach { preset ->
                                        val selected = prefs.clockColorHex.equals(preset.hex, ignoreCase = true)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(NoxColors.parseHex(preset.hex))
                                                    .clickable {
                                                        haptics.tap()
                                                        onSetClockColor(preset.hex)
                                                    }
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = preset.name.substringAfter(" ").uppercase(),
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) cs.onSurface else cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            haptics.click()
                                            showClockColorPicker = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("RGB / HEX", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Button(
                                        onClick = {
                                            haptics.click()
                                            onApplyColorToAll(prefs.clockColorHex)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceContainerHigh, contentColor = cs.onSurface),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("APPLY ALL", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                                    }
                                }
                                Button(
                                    onClick = {
                                        haptics.click()
                                        onResetColors()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceContainerHigh, contentColor = cs.onSurfaceVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("RESET", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp)
                                }
                            }
                        }

                        NoxSectionHeader(title = "Widgets")
                        NoxCard {
                            if (prefs.widgets.isEmpty()) {
                                Text(
                                    "No widgets added",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            } else {
                                prefs.widgets.sortedBy { it.order }.forEachIndexed { idx, widget ->
                                    if (idx > 0) NoxHairlineDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.click()
                                                colorPickerWidget = widget
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(widget.type.displayName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(widget.colorHex, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = cs.onSurfaceVariant)
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(NoxColors.parseHex(widget.colorHex))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CustomizeSubTab.PRESETS -> {
                        NoxSectionHeader(title = "Save Layout", accentDot = true)
                        NoxCard {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = presetName,
                                    onValueChange = { presetName = it.take(24) },
                                    label = { Text("Name", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = cs.primary,
                                        unfocusedBorderColor = cs.outline,
                                        focusedTextColor = cs.onSurface,
                                        unfocusedTextColor = cs.onSurface
                                    )
                                )
                                Button(
                                    onClick = {
                                        haptics.click()
                                        onSaveLayoutPreset(presetName)
                                        presetName = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
                                ) {
                                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SAVE", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }

                        NoxSectionHeader(title = "File Manager")
                        NoxCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptics.click()
                                        exportPresetsLauncher.launch("nox-stanby-presets.json")
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.surfaceContainerHigh,
                                        contentColor = cs.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("export_presets_button")
                                ) {
                                    Text("EXPORT", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        haptics.click()
                                        importPresetsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("import_presets_button")
                                ) {
                                    Text("IMPORT", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }

                        NoxSectionHeader(title = "Saved (${layoutPresets.size})")
                        if (layoutPresets.isEmpty()) {
                            NoxCard {
                                Text(
                                    text = "No saved presets",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                layoutPresets.forEach { preset ->
                                    NoxCard {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.click()
                                                    onApplyLayoutPreset(preset)
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(NoxColors.parseHex(preset.clockColorHex))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = cs.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = {
                                                haptics.click()
                                                onDeleteLayoutPreset(preset.id)
                                            }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete preset", tint = NothingRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}
