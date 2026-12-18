package com.aura.fx.effects.fx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.aura.fx.R

/**
 * Google Sans Flex with its roundness axis (ROND) turned up: the soft, bold numerals Pixel uses
 * for its expressive clocks and battery readouts.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun rememberRoundedFont(weight: Int = 700, width: Float = 100f): FontFamily = remember(weight, width) {
    FontFamily(
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.width(width),
                FontVariation.Setting("ROND", 100f),
            ),
        )
    )
}
