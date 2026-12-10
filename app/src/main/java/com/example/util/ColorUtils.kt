package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

data class BrandColorPreset(
    val name: String,
    val primaryHex: String,
    val secondaryHex: String,
)

object ColorUtils {
    val presets = listOf(
        BrandColorPreset("Royal Sapphire", "#1565C0", "#00897B"),
        BrandColorPreset("Emerald Academy", "#00695C", "#F57C00"),
        BrandColorPreset("Imperial Navy", "#1E3A8A", "#0284C7"),
        BrandColorPreset("Crimson Crest", "#991B1B", "#D97706"),
        BrandColorPreset("Forest Heritage", "#166534", "#0D9488"),
        BrandColorPreset("Indigo Scholar", "#3730A3", "#0891B2"),
    )

    private val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")

    fun isValidHex(hex: String): Boolean = hexRegex.matches(hex.trim())

    fun parseColorOrDefault(hex: String?, default: Color): Color {
        if (hex.isNullOrBlank()) return default
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        if (!hexRegex.matches(normalized)) return default
        return try {
            Color(android.graphics.Color.parseColor(normalized))
        } catch (_: Exception) {
            default
        }
    }

    fun onBrandColor(background: Color): Color =
        if (background.luminance() > 0.45f) Color(0xFF0F172A) else Color.White

    fun formatPkr(amount: Long): String {
        val formatted = "%,d".format(amount)
        return "PKR $formatted"
    }
}
