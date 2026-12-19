package com.example.data

import androidx.compose.ui.graphics.Color

data class AmbientSoundTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val softBgColor: Color,
    val accentColorNight: Color,
    val softBgColorNight: Color,
    val defaultLevel: Float,
)

object AmbientTemplates {
    val all: List<AmbientSoundTemplate> = listOf(
        AmbientSoundTemplate(
            id = "rain",
            title = "Soft Rain",
            subtitle = "Gentle steady drizzle",
            accentColor = Color(0xFF147CE5),
            softBgColor = Color(0xFFE8F2FE),
            accentColorNight = Color(0xFF5CAEFF),
            softBgColorNight = Color(0xFF1A2B42),
            defaultLevel = 0.65f,
        ),
        AmbientSoundTemplate(
            id = "storm",
            title = "Heavy Storm",
            subtitle = "Deep distant thunder",
            accentColor = Color(0xFF475569),
            softBgColor = Color(0xFFEDF1F7),
            accentColorNight = Color(0xFF9FB0C7),
            softBgColorNight = Color(0xFF202A3A),
            defaultLevel = 0.55f,
        ),
        AmbientSoundTemplate(
            id = "brown",
            title = "Brown Noise",
            subtitle = "Warm deep blanket",
            accentColor = Color(0xFF9A5B2C),
            softBgColor = Color(0xFFFBF0E6),
            accentColorNight = Color(0xFFE09A67),
            softBgColorNight = Color(0xFF33261C),
            defaultLevel = 0.60f,
        ),
        AmbientSoundTemplate(
            id = "pink",
            title = "Pink Noise",
            subtitle = "Balanced soft hiss",
            accentColor = Color(0xFFC24675),
            softBgColor = Color(0xFFFCEBF2),
            accentColorNight = Color(0xFFF07DA8),
            softBgColorNight = Color(0xFF341F29),
            defaultLevel = 0.55f,
        ),
        AmbientSoundTemplate(
            id = "white",
            title = "White Noise",
            subtitle = "Pure steady static",
            accentColor = Color(0xFF0E7C86),
            softBgColor = Color(0xFFE6F6F7),
            accentColorNight = Color(0xFF4FD1DC),
            softBgColorNight = Color(0xFF172F33),
            defaultLevel = 0.45f,
        ),
        AmbientSoundTemplate(
            id = "ocean",
            title = "Ocean Waves",
            subtitle = "Slow rolling shore",
            accentColor = Color(0xFF0C74B8),
            softBgColor = Color(0xFFE6F4FC),
            accentColorNight = Color(0xFF55B6F2),
            softBgColorNight = Color(0xFF162C3D),
            defaultLevel = 0.62f,
        ),
        AmbientSoundTemplate(
            id = "fan",
            title = "Bedroom Fan",
            subtitle = "Smooth airy hum",
            accentColor = Color(0xFF2E8555),
            softBgColor = Color(0xFFE6F6EE),
            accentColorNight = Color(0xFF5ED494),
            softBgColorNight = Color(0xFF163024),
            defaultLevel = 0.58f,
        ),
        AmbientSoundTemplate(
            id = "fireplace",
            title = "Fireplace",
            subtitle = "Cozy wood crackle",
            accentColor = Color(0xFFD65A2C),
            softBgColor = Color(0xFFFDEEE8),
            accentColorNight = Color(0xFFFF8F66),
            softBgColorNight = Color(0xFF38221A),
            defaultLevel = 0.60f,
        ),
    )

    fun byId(id: String): AmbientSoundTemplate? = all.firstOrNull { it.id == id }
}

fun encodeMixerLevels(levels: Map<String, Float>): String {
    val entries = levels.filterValues { it > 0.01f }.entries.joinToString(",") { (k, v) ->
        "\"$k\":${"%.2f".format(java.util.Locale.US, v.coerceIn(0f, 1f))}"
    }
    return "{$entries}"
}

fun decodeMixerLevels(json: String): Map<String, Float> {
    val result = mutableMapOf<String, Float>()
    val regex = Regex(""""([a-zA-Z0-9_]+)"\s*:\s*([0-9.]+)""")
    regex.findAll(json).forEach { match ->
        val key = match.groupValues[1]
        val value = match.groupValues[2].toFloatOrNull()?.coerceIn(0f, 1f) ?: 0f
        if (value > 0.01f && AmbientTemplates.byId(key) != null) {
            result[key] = value
        }
    }
    return result
}
