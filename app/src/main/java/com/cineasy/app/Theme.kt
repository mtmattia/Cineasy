package com.cineasy.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Palette della Cina antica: carta di riso, inchiostro, cinabro, giada, ocra imperiale, indaco. */
object Ancient {
    val Rice = Color(0xFFF4EBD9)      // 宣纸 carta di riso
    val Paper = Color(0xFFFBF6EC)     // carta chiara per le schede
    val Ink = Color(0xFF2B2622)       // 墨 inchiostro
    val InkSoft = Color(0xFF6B5E52)
    val Cinnabar = Color(0xFFB23A2E)  // 朱砂 cinabro / lacca rossa
    val Jade = Color(0xFF4F8A72)      // 玉 giada
    val Ochre = Color(0xFFC8923A)     // 赭石 ocra imperiale
    val Indigo = Color(0xFF34506B)    // 靛青 indaco
    val Mist = Color(0xFFE7DCC6)

    // Colori per i grafici: stessa famiglia, più saturi (palette validata per daltonismo)
    val ChartMain = Color(0xFFC0392B)
    val ChartScritto = Color(0xFF2F64A0)
    val ChartOrale = Color(0xFF2E8F6B)
}

private val scheme = lightColorScheme(
    primary = Ancient.Cinnabar, onPrimary = Ancient.Paper,
    secondary = Ancient.Jade, onSecondary = Ancient.Paper,
    tertiary = Ancient.Ochre, onTertiary = Ancient.Ink,
    background = Ancient.Rice, onBackground = Ancient.Ink,
    surface = Ancient.Paper, onSurface = Ancient.Ink,
    surfaceVariant = Ancient.Mist, onSurfaceVariant = Ancient.InkSoft,
    outline = Ancient.InkSoft,
)

private val shapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
)

@Composable
fun CineasyTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme, shapes = shapes, content = content)
