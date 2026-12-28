package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.CitySearchResult
import com.example.data.WorldClockCityEntity
import com.example.model.DateFormatOption
import com.example.model.NoxColors
import com.example.model.NoxPreferences
import com.example.model.TemperatureUnit
import com.example.model.WidgetAlignment
import com.example.model.WidgetInstance
import com.example.model.WidgetType
import com.example.system.CalendarMonitor
import com.example.system.MediaSessionBridge
import com.example.ui.components.NoxCard
import com.example.ui.components.NoxHairlineDivider
import com.example.ui.components.NoxSectionHeader
import com.example.ui.components.NoxSwitchRow
import com.example.ui.components.rememberNoxHaptics
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingRed

private val PRESET_WORLD_ZONES = listOf(
    "LONDON" to "Europe/London",
    "NEW YORK" to "America/New_York",
    "TOKYO" to "Asia/Tokyo",
    "MUMBAI" to "Asia/Kolkata",
    "BERLIN" to "Europe/Berlin",
    "SYDNEY" to "Australia/Sydney",
    "DUBAI" to "Asia/Dubai",
    "SINGAPORE" to "Asia/Singapore"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeWidgetsTab(
    prefs: NoxPreferences,
    worldClockCities: List<WorldClockCityEntity>,
    cityResults: List<CitySearchResult>,
    weatherStatus: String?,
    onAddWidget: (WidgetType) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String, Int) -> Unit,
    onReorderWidget: (Int, Int) -> Unit,
    onPickWidgetColor: (WidgetInstance) -> Unit,
    onUpdateWidget: (String, (WidgetInstance) -> WidgetInstance) -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onRefreshWeather: () -> Unit,
    onSetWeatherUnit: (TemperatureUnit) -> Unit,
    onAddWorldClock: (String, String) -> Unit,
    onRemoveWorldClock: (Int) -> Unit,
    onSetTimerDuration: (Int) -> Unit,
    onResetClockWidgets: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = rememberNoxHaptics()
    val sortedWidgets = remember(prefs.widgets) { prefs.widgets.sortedBy { it.order } }
    var expandedWidgetId by remember(prefs.clockStyle) { mutableStateOf<String?>(null) }
    var cityQuery by remember { mutableStateOf("") }
    var permTick by remember { mutableIntStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = cs.surfaceContainerHigh,
            title = {
                Text(
                    text = "Reset ${prefs.clockStyle.displayName}?",
                    color = cs.onSurface
                )
            },
            text = {
                Text(
                    text = if (prefs.clockStyle.defaultsToClockOnly) {
                        "Restore ${prefs.clockStyle.displayName} to time-only. Other clock faces will not be changed."
                    } else {
                        "Restore ${prefs.clockStyle.displayName} to its default widgets. Other clock faces will not be changed."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        showResetConfirm = false
                        expandedWidgetId = null
                        onResetClockWidgets()
                    },
                    modifier = Modifier.testTag("confirm_reset_clock_widgets_button")
                ) {
                    Text(
                        text = "RESET",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = NothingRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(
                        text = "CANCEL",
                        fontFamily = JetBrainsMonoFontFamily,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permTick += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permTick += 1 }
    val hasCalendar = remember(permTick) { CalendarMonitor.hasPermission(context) }
    val hasMediaAccess = remember(permTick) { MediaSessionBridge.isNotificationListenerEnabled(context) }

    NoxSectionHeader(
        title = "Widgets",
        accentDot = true,
        trailing = {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.surfaceContainerHigh
            ) {
                Text(
                    text = prefs.clockStyle.displayName.uppercase(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = when (sortedWidgets.size) {
                0 -> "TIME ONLY · SAVED PER CLOCK"
                1 -> "1 WIDGET · SAVED PER CLOCK"
                else -> "${sortedWidgets.size} WIDGETS · SAVED PER CLOCK"
            },
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
            color = cs.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(34.dp)
                .clickable {
                    haptics.tap()
                    showResetConfirm = true
                }
                .testTag("widgets_reset_clock_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Reset ${prefs.clockStyle.displayName} widgets to default",
                    tint = cs.onSurface,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "RESET DEFAULT",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    color = cs.onSurface,
                    maxLines = 1
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(6.dp))

    if (sortedWidgets.isEmpty()) {
        NoxCard {
            Text(
                text = if (prefs.clockStyle.defaultsToClockOnly) {
                    "Time only — add widgets to customize ${prefs.clockStyle.displayName}"
                } else {
                    "No widgets selected"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sortedWidgets.forEachIndexed { index, widget ->
                var dragAccum by remember(widget.id) { mutableFloatStateOf(0f) }
                val expanded = expandedWidgetId == widget.id

                NoxCard(
                    modifier = Modifier.pointerInput(sortedWidgets.size, index) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.confirm()
                                dragAccum = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccum += dragAmount.y
                                if (dragAccum > 110f && index < sortedWidgets.lastIndex) {
                                    haptics.tap()
                                    onReorderWidget(index, index + 1)
                                    dragAccum = 0f
                                } else if (dragAccum < -110f && index > 0) {
                                    haptics.tap()
                                    onReorderWidget(index, index - 1)
                                    dragAccum = 0f
                                }
                            }
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tap()
                                expandedWidgetId = if (expanded) null else widget.id
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DragHandle,
                            contentDescription = "Reorder widget",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    NoxColors.parseHex(widget.colorHex)
                                        .copy(alpha = if (widget.visible) 1f else 0.35f)
                                )
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (widget.visible) widget.type.displayName else "${widget.type.displayName} (Hidden)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (widget.visible) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            haptics.tap()
                            onUpdateWidget(widget.id) { it.copy(visible = !it.visible) }
                        }) {
                            Icon(
                                imageVector = if (widget.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = if (widget.visible) "Hide widget on this clock" else "Show widget on this clock",
                                tint = if (widget.visible) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = {
                            haptics.click()
                            onRemoveWidget(widget.id)
                        }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_widget),
                                tint = NothingRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (expanded) {
                        NoxHairlineDivider()
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SelectablePill(
                                    label = "COLOR",
                                    selected = false,
                                    onClick = { onPickWidgetColor(widget) }
                                )
                                if (index > 0) {
                                    SelectablePill(
                                        label = "UP",
                                        selected = false,
                                        onClick = { onMoveWidget(widget.id, -1) }
                                    )
                                }
                                if (index < sortedWidgets.lastIndex) {
                                    SelectablePill(
                                        label = "DOWN",
                                        selected = false,
                                        onClick = { onMoveWidget(widget.id, 1) }
                                    )
                                }
                            }
                            CompactSlider(
                                label = "SIZE",
                                valueLabel = "${(widget.scale * 100).toInt()}%",
                                value = widget.scale,
                                range = 0.7f..1.4f,
                                onChange = { s -> onUpdateWidget(widget.id) { it.copy(scale = s) } }
                            )
                            CompactSlider(
                                label = "OPACITY",
                                valueLabel = "${(widget.opacity * 100).toInt()}%",
                                value = widget.opacity,
                                range = 0.3f..1.0f,
                                onChange = { op -> onUpdateWidget(widget.id) { it.copy(opacity = op) } }
                            )
                            CompactSlider(
                                label = "POSITION X",
                                valueLabel = "${widget.offsetX.toInt()}dp",
                                value = widget.offsetX,
                                range = -60f..60f,
                                onChange = { dx -> onUpdateWidget(widget.id) { it.copy(offsetX = dx) } }
                            )
                            CompactSlider(
                                label = "POSITION Y",
                                valueLabel = "${widget.offsetY.toInt()}dp",
                                value = widget.offsetY,
                                range = -60f..60f,
                                onChange = { dy -> onUpdateWidget(widget.id) { it.copy(offsetY = dy) } }
                            )
                            if (widget.offsetX != 0f || widget.offsetY != 0f) {
                                SelectablePill(
                                    label = "CENTER POSITION",
                                    selected = false,
                                    onClick = { onUpdateWidget(widget.id) { it.copy(offsetX = 0f, offsetY = 0f) } }
                                )
                            }
                            Text("ALIGNMENT", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetAlignment.entries.forEach { align ->
                                    SelectablePill(
                                        label = align.label.uppercase(),
                                        selected = widget.alignment == align,
                                        onClick = { onUpdateWidget(widget.id) { it.copy(alignmentId = align.id) } }
                                    )
                                }
                            }

                            when (widget.type) {
                                WidgetType.DATE -> {
                                    Text("FORMAT", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DateFormatOption.entries.forEach { fmt ->
                                            SelectablePill(
                                                label = fmt.label,
                                                selected = widget.dateFormat == fmt,
                                                onClick = { onUpdateWidget(widget.id) { it.copy(dateFormatId = fmt.id) } }
                                            )
                                        }
                                    }
                                }

                                WidgetType.CUSTOM_TEXT -> {
                                    OutlinedTextField(
                                        value = widget.customText,
                                        onValueChange = { txt -> onUpdateWidget(widget.id) { it.copy(customText = txt.take(40)) } },
                                        label = { Text("Text", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) },
                                        supportingText = {
                                            Text(
                                                "Tokens: {day} {month} {date} {week} {year}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.sp,
                                                color = cs.onSurfaceVariant
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = cs.primary,
                                            unfocusedBorderColor = cs.outline,
                                            focusedTextColor = cs.onSurface,
                                            unfocusedTextColor = cs.onSurface
                                        )
                                    )
                                    CompactSlider(
                                        label = "SIZE",
                                        valueLabel = "${widget.customTextSizeSp.toInt()}sp",
                                        value = widget.customTextSizeSp,
                                        range = 12f..30f,
                                        onChange = { sp -> onUpdateWidget(widget.id) { it.copy(customTextSizeSp = sp) } }
                                    )
                                }

                                WidgetType.DAY_NAME, WidgetType.MONTH_NAME -> {
                                    NoxSwitchRow(
                                        title = "Short Label",
                                        checked = widget.useShortLabel,
                                        onCheckedChange = { short -> onUpdateWidget(widget.id) { it.copy(useShortLabel = short) } }
                                    )
                                }

                                WidgetType.CALENDAR -> {
                                    if (!hasCalendar) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Calendar access needed for upcoming events",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = cs.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            SelectablePill(
                                                label = "GRANT",
                                                selected = true,
                                                onClick = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) }
                                            )
                                        }
                                    }
                                }

                                WidgetType.MUSIC -> {
                                    NoxSwitchRow(
                                        title = "Album Art",
                                        checked = widget.showAlbumArt,
                                        onCheckedChange = { show -> onUpdateWidget(widget.id) { it.copy(showAlbumArt = show) } }
                                    )
                                    if (!hasMediaAccess) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Media access needed for playback controls",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = cs.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            SelectablePill(
                                                label = "OPEN",
                                                selected = true,
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

                                WidgetType.TIMER -> {
                                    Text("DURATION", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(60 to "1M", 300 to "5M", 600 to "10M", 1500 to "25M").forEach { (sec, lbl) ->
                                            SelectablePill(
                                                label = lbl,
                                                selected = prefs.timerDefaultSeconds == sec,
                                                onClick = { onSetTimerDuration(sec) }
                                            )
                                        }
                                    }
                                }

                                WidgetType.PROGRESS_BAR -> {
                                    NoxSwitchRow(
                                        title = "Day / Time Bar",
                                        checked = widget.showDayProgress,
                                        onCheckedChange = { v -> onUpdateWidget(widget.id) { it.copy(showDayProgress = v) } }
                                    )
                                    NoxSwitchRow(
                                        title = "Week Bar",
                                        checked = widget.showWeekProgress,
                                        onCheckedChange = { v -> onUpdateWidget(widget.id) { it.copy(showWeekProgress = v) } }
                                    )
                                    NoxSwitchRow(
                                        title = "Month Bar",
                                        checked = widget.showMonthProgress,
                                        onCheckedChange = { v -> onUpdateWidget(widget.id) { it.copy(showMonthProgress = v) } }
                                    )
                                    NoxSwitchRow(
                                        title = "Year Bar",
                                        checked = widget.showYearProgress,
                                        onCheckedChange = { v -> onUpdateWidget(widget.id) { it.copy(showYearProgress = v) } }
                                    )
                                }

                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    NoxSectionHeader(title = "Library")
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WidgetType.entries.forEach { type ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainer,
                modifier = Modifier.clickable {
                    haptics.click()
                    if (type == WidgetType.CALENDAR && !hasCalendar) {
                        calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                    onAddWidget(type)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(14.dp))
                    Text(
                        text = type.displayName.uppercase(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = cs.onSurface
                    )
                }
            }
        }
    }

    NoxSectionHeader(title = "Weather")
    NoxCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TemperatureUnit.entries.forEach { u ->
                        SelectablePill(
                            label = u.symbol,
                            selected = prefs.weatherUnit == u,
                            onClick = { onSetWeatherUnit(u) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptics.click()
                        onRefreshWeather()
                    },
                    border = null,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = cs.surfaceContainerHigh,
                        contentColor = cs.onSurface
                    )
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SYNC", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = cs.onSurface)
                }
            }

            OutlinedTextField(
                value = cityQuery,
                onValueChange = {
                    cityQuery = it
                    onSearchCities(it)
                },
                label = { Text(prefs.weatherCity, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface
                )
            )
            if (weatherStatus != null) {
                Text(weatherStatus, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            cityResults.forEach { res ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            onSelectCity(res)
                            cityQuery = ""
                        }
                ) {
                    Text(
                        text = res.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    NoxSectionHeader(title = "World Clock")
    NoxCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (worldClockCities.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    worldClockCities.forEach { city ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.clickable {
                                haptics.click()
                                onRemoveWorldClock(city.id)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(city.city, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = cs.onSurface)
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove city", tint = cs.onSurfaceVariant, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PRESET_WORLD_ZONES.forEach { (name, zone) ->
                    SelectablePill(
                        label = "+ $name",
                        selected = false,
                        onClick = { onAddWorldClock(name, zone) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) cs.primary else cs.surfaceContainerHigh,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clickable {
                haptics.tap()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 10.sp,
                color = if (selected) cs.onPrimary else cs.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text(valueLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = cs.onSurface)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = { haptics.tap() },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.outlineVariant
            )
        )
    }
}
