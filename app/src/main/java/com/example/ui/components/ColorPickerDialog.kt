package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ColorPresetEntity
import com.example.model.NoxColors
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    title: String,
    initialHex: String,
    recentHexes: List<String>,
    savedPresets: List<ColorPresetEntity>,
    onDismiss: () -> Unit,
    onSelectHex: (String) -> Unit,
    onSavePreset: (String, String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onApplyToAll: ((String) -> Unit)? = null,
    onResetDefault: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    val startColor = NoxColors.parseHex(initialHex)
    val startArgb = startColor.toArgb()
    var red by remember { mutableFloatStateOf(((startArgb shr 16) and 0xFF).toFloat()) }
    var green by remember { mutableFloatStateOf(((startArgb shr 8) and 0xFF).toFloat()) }
    var blue by remember { mutableFloatStateOf((startArgb and 0xFF).toFloat()) }
    var hexInput by remember { mutableStateOf(NoxColors.toHex(startColor)) }
    var presetName by remember { mutableStateOf("") }

    val rawColor = NoxColors.fromRgb(red.toInt(), green.toInt(), blue.toInt())
    val animatedColor by animateColorAsState(
        targetValue = rawColor,
        animationSpec = tween(140),
        label = "picker_preview_color"
    )
    val currentHex = NoxColors.toHex(rawColor)

    fun syncFromHex(hex: String) {
        val c = NoxColors.parseHex(hex)
        val a = c.toArgb()
        red = ((a shr 16) and 0xFF).toFloat()
        green = ((a shr 8) and 0xFF).toFloat()
        blue = (a and 0xFF).toFloat()
        hexInput = NoxColors.toHex(c)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(30.dp),
            color = cs.surfaceContainer,
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Subtle top handle bar
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(cs.onSurfaceVariant.copy(alpha = 0.25f))
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = title.uppercase(),
                            fontFamily = NType82FontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 20.sp,
                            letterSpacing = 1.2.sp,
                            color = cs.onSurface
                        )
                        Text(
                            text = currentHex,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable {
                                haptics.tap()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = cs.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Pure AMOLED live preview banner (zero border)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(AmoledBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "10:10",
                            fontFamily = NType82FontFamily,
                            fontSize = 44.sp,
                            lineHeight = 46.sp,
                            letterSpacing = 2.sp,
                            color = animatedColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(animatedColor)
                            )
                            Text(
                                text = currentHex,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = animatedColor.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Presets
                Text(
                    text = "PRESETS",
                    fontFamily = NType82FontFamily,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoxColors.presets.forEach { preset ->
                        ModernColorSwatch(
                            hex = preset.hex,
                            selected = currentHex.equals(preset.hex, ignoreCase = true),
                            onClick = {
                                haptics.tap()
                                syncFromHex(preset.hex)
                            }
                        )
                    }
                }

                if (recentHexes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "RECENT",
                        fontFamily = NType82FontFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.5.sp,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        recentHexes.take(6).forEach { hex ->
                            ModernColorSwatch(
                                hex = hex,
                                selected = currentHex.equals(hex, ignoreCase = true),
                                sizeDp = 34,
                                onClick = {
                                    haptics.tap()
                                    syncFromHex(hex)
                                }
                            )
                        }
                    }
                }

                if (savedPresets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "SAVED",
                        fontFamily = NType82FontFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.5.sp,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedPresets.forEach { preset ->
                            val isSelected = currentHex.equals(preset.hex, true)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                                modifier = Modifier.clickable {
                                    haptics.tap()
                                    syncFromHex(preset.hex)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(NoxColors.parseHex(preset.hex))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = preset.name,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = if (isSelected) cs.onPrimary else cs.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Delete preset",
                                        tint = if (isSelected) cs.onPrimary.copy(alpha = 0.75f) else cs.onSurfaceVariant,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(13.dp)
                                            .clickable {
                                                haptics.click()
                                                onDeletePreset(preset.hex)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Sleek custom RGB gradient sliders (borderless, no chunky bars)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SlimGradientRgbSlider(
                            channel = "R",
                            value = red,
                            startColor = NoxColors.fromRgb(0, green.toInt(), blue.toInt()),
                            endColor = NoxColors.fromRgb(255, green.toInt(), blue.toInt()),
                            labelColor = Color(0xFFFF4D4D),
                            onChange = {
                                red = it
                                hexInput = NoxColors.toHex(NoxColors.fromRgb(red.toInt(), green.toInt(), blue.toInt()))
                            },
                            onChangeFinished = { haptics.tap() }
                        )
                        SlimGradientRgbSlider(
                            channel = "G",
                            value = green,
                            startColor = NoxColors.fromRgb(red.toInt(), 0, blue.toInt()),
                            endColor = NoxColors.fromRgb(red.toInt(), 255, blue.toInt()),
                            labelColor = Color(0xFF42CF78),
                            onChange = {
                                green = it
                                hexInput = NoxColors.toHex(NoxColors.fromRgb(red.toInt(), green.toInt(), blue.toInt()))
                            },
                            onChangeFinished = { haptics.tap() }
                        )
                        SlimGradientRgbSlider(
                            channel = "B",
                            value = blue,
                            startColor = NoxColors.fromRgb(red.toInt(), green.toInt(), 0),
                            endColor = NoxColors.fromRgb(red.toInt(), green.toInt(), 255),
                            labelColor = Color(0xFF569DFF),
                            onChange = {
                                blue = it
                                hexInput = NoxColors.toHex(NoxColors.fromRgb(red.toInt(), green.toInt(), blue.toInt()))
                            },
                            onChangeFinished = { haptics.tap() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Borderless filled pill inputs for HEX & Preset Name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledPillField(
                        label = "HEX",
                        value = hexInput,
                        onValueChange = { input ->
                            val clean = if (input.startsWith("#")) input.take(7) else "#${input.take(6)}"
                            hexInput = clean.uppercase()
                            if (NoxColors.isValidHex(hexInput)) {
                                syncFromHex(hexInput)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilledPillField(
                        label = "SAVE AS",
                        value = presetName,
                        onValueChange = { presetName = it.take(14) },
                        placeholder = "Label",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .clickable {
                                haptics.click()
                                onSavePreset(currentHex, presetName.ifBlank { currentHex })
                                presetName = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.BookmarkAdd,
                            contentDescription = "Save color preset",
                            tint = cs.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Borderless action bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onResetDefault != null) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    haptics.click()
                                    onResetDefault()
                                    onDismiss()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "RESET",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                    if (onApplyToAll != null) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    haptics.click()
                                    onApplyToAll(currentHex)
                                    onDismiss()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "ALL",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            haptics.confirm()
                            onSelectHex(currentHex)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                    ) {
                        Text(
                            "APPLY",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernColorSwatch(
    hex: String,
    selected: Boolean,
    sizeDp: Int = 38,
    onClick: () -> Unit
) {
    val swatchColor = NoxColors.parseHex(hex)
    val checkTint = if (swatchColor.luminance() > 0.6f) AmoledBlack else PureWhite
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(swatchColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected color",
                tint = checkTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SlimGradientRgbSlider(
    channel: String,
    value: Float,
    startColor: Color,
    endColor: Color,
    labelColor: Color,
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val thumbSize = 20.dp
    val thumbPx = with(density) { thumbSize.toPx() }
    val fraction = (value / 255f).coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = channel,
            fontFamily = NType82FontFamily,
            fontSize = 14.sp,
            color = labelColor,
            modifier = Modifier.width(16.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        onChange((f * 255f).roundToInt().toFloat())
                        onChangeFinished()
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                            onChange((f * 255f).roundToInt().toFloat())
                        },
                        onDragEnd = { onChangeFinished() }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(startColor, endColor)))
            )
            val offsetX = ((trackWidthPx - thumbPx) * fraction).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, 0) }
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(PureWhite)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(labelColor)
            )
        }
        Text(
            text = value.toInt().toString().padStart(3, '0'),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = cs.onSurfaceVariant,
            modifier = Modifier.width(28.dp)
        )
    }
}

@Composable
private fun FilledPillField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            color = cs.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = cs.onSurface
            ),
            cursorBrush = SolidColor(cs.primary),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    inner()
                }
            }
        )
    }
}
