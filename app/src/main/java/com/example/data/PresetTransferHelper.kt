package com.example.data

import com.example.model.ClockStyle
import com.example.model.NoxColors
import com.example.model.NoxPreferences
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

@JsonClass(generateAdapter = true)
data class ExportedPresetDto(
    val name: String,
    val clockStyleId: String,
    val clockColorHex: String,
    val clockScale: Float = 1.0f,
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = true,
    val showAmPm: Boolean = true,
    val widgetsJson: String = "[]"
)

@JsonClass(generateAdapter = true)
data class PresetBundleDto(
    val version: Int = 1,
    val app: String = "Nox Stanby",
    val presets: List<ExportedPresetDto>
)

object PresetTransferHelper {
    private const val MAX_IMPORT_BYTES = 512 * 1024
    private const val MAX_IMPORT_COUNT = 100

    private val moshi: Moshi = Moshi.Builder().build()
    private val bundleAdapter = moshi.adapter(PresetBundleDto::class.java)

    fun exportToJson(
        presets: List<LayoutPresetEntity>,
        currentPrefs: NoxPreferences,
        encodeCurrentWidgets: () -> String
    ): String {
        val dtos = if (presets.isNotEmpty()) {
            presets.map {
                ExportedPresetDto(
                    name = it.name,
                    clockStyleId = it.clockStyleId,
                    clockColorHex = it.clockColorHex,
                    clockScale = it.clockScale,
                    is24Hour = it.is24Hour,
                    showSeconds = it.showSeconds,
                    showAmPm = it.showAmPm,
                    widgetsJson = it.widgetsJson
                )
            }
        } else {
            listOf(
                ExportedPresetDto(
                    name = currentPrefs.clockStyle.displayName,
                    clockStyleId = currentPrefs.clockStyle.id,
                    clockColorHex = currentPrefs.clockColorHex,
                    clockScale = currentPrefs.clockScale,
                    is24Hour = currentPrefs.is24Hour,
                    showSeconds = currentPrefs.showSeconds,
                    showAmPm = currentPrefs.showAmPm,
                    widgetsJson = encodeCurrentWidgets()
                )
            )
        }
        return bundleAdapter.indent("  ").toJson(PresetBundleDto(presets = dtos))
    }

    fun importFromJson(rawJson: String): Result<List<LayoutPresetEntity>> {
        if (rawJson.length > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("Preset file is too large"))
        }
        return runCatching {
            val bundle = bundleAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Invalid preset file format")
            if (bundle.presets.isEmpty()) {
                throw IllegalArgumentException("No presets found in file")
            }
            bundle.presets.take(MAX_IMPORT_COUNT).mapIndexed { index, dto ->
                val cleanName = dto.name.trim().take(24).ifBlank { "Imported ${index + 1}" }
                val cleanStyle = ClockStyle.fromId(dto.clockStyleId).id
                val cleanHex = if (NoxColors.isValidHex(dto.clockColorHex)) {
                    val raw = dto.clockColorHex.trim().uppercase()
                    if (raw.startsWith("#")) raw else "#$raw"
                } else {
                    "#FFFFFF"
                }
                val cleanWidgets = dto.widgetsJson.trim().ifBlank { "[]" }
                LayoutPresetEntity(
                    name = cleanName,
                    clockStyleId = cleanStyle,
                    clockColorHex = cleanHex,
                    clockScale = dto.clockScale.coerceIn(0.6f, 1.5f),
                    is24Hour = dto.is24Hour,
                    showSeconds = dto.showSeconds,
                    showAmPm = dto.showAmPm,
                    widgetsJson = cleanWidgets,
                    createdAt = System.currentTimeMillis() + index
                )
            }
        }
    }
}
