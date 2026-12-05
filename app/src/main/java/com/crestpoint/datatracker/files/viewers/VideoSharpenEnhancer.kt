package com.crestpoint.datatracker.files.viewers

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment

data class ClarityProfile(
    val id: Int,
    val label: String,
    val brightnessDelta: Float,
    val contrastDelta: Float,
    val saturationDelta: Float,
    val note: String
)

/**
 * Offline-first clarity and smoothness tuning using Media3 visual effects.
 * Avoids over-crushing shadows/highlights so detail looks cleaner without heavy noise.
 */
@OptIn(UnstableApi::class)
object VideoSharpenEnhancer {

    val profiles: List<ClarityProfile> = listOf(
        ClarityProfile(
            id = 0,
            label = "Off",
            brightnessDelta = 0f,
            contrastDelta = 0f,
            saturationDelta = 0f,
            note = "Original image balance."
        ),
        ClarityProfile(
            id = 1,
            label = "Smooth Clean",
            brightnessDelta = 0.03f,
            contrastDelta = 0.10f,
            saturationDelta = 10f,
            note = "Gentle lift for smooth, natural-looking clarity."
        ),
        ClarityProfile(
            id = 2,
            label = "Crisp HD",
            brightnessDelta = 0.04f,
            contrastDelta = 0.20f,
            saturationDelta = 18f,
            note = "Stronger edge definition and color pop for social clips."
        ),
        ClarityProfile(
            id = 3,
            label = "Bright & Clear",
            brightnessDelta = 0.08f,
            contrastDelta = 0.14f,
            saturationDelta = 14f,
            note = "Lifts dim/shadowy footage while keeping contrast clean."
        )
    )

    fun profileById(id: Int): ClarityProfile =
        profiles.firstOrNull { it.id == id } ?: profiles.first()

    fun effectsFor(profileId: Int): List<Effect> {
        val p = profileById(profileId)
        if (p.id == 0) return emptyList()
        val list = ArrayList<Effect>()
        if (p.brightnessDelta != 0f) list.add(Brightness(p.brightnessDelta.coerceIn(-1f, 1f)))
        if (p.contrastDelta != 0f) list.add(Contrast(p.contrastDelta.coerceIn(-1f, 1f)))
        if (p.saturationDelta != 0f) {
            list.add(HslAdjustment.Builder().adjustSaturation(p.saturationDelta.coerceIn(-100f, 100f)).build())
        }
        return list
    }
}
