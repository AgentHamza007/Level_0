package com.example.thunder

import androidx.compose.ui.graphics.Color

/** Converts a hex string like "#BC13FE" or "BC13FE" to a Compose Color. */
fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(
            if (hex.startsWith("#")) hex else "#$hex"
        ))
    } catch (e: Exception) {
        Color.Gray
    }
}

/** 12-color neon palette for category creation. */
val COLOR_PALETTE = listOf(
    "#BC13FE", "#00BFFF", "#39FF14", "#FF6B35",
    "#FF1744", "#FFD700", "#00E5FF", "#FF4081",
    "#76FF03", "#FFAB40", "#E040FB", "#18FFFF"
)
