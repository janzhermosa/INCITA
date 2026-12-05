package app.p3rl.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.p3rl.model.Stat
import app.p3rl.resources.Res
import app.p3rl.resources.archivo_black
import app.p3rl.resources.montserrat
import app.p3rl.resources.montserrat_italic
import org.jetbrains.compose.resources.Font

internal object Palette {
    val Ink = Color(0xFF0A0820)
    val Night = Color(0xFF150F3A)
    val Violet = Color(0xFF3A1D7A)
    val Coral = Color(0xFFFF4D6D)
    val Mint = Color(0xFF3CF2C8)
    val Gold = Color(0xFFFFD84A)
    val PaleGold = Color(0xFFFFF3B8)
    val Disc = Color(0xFF120B2E)

    fun of(s: Stat): Color = when (s) {
        Stat.Charm -> Color(0xFFFF6FA8)
        Stat.Courage -> Color(0xFFFFB23F)
        Stat.Academics -> Color(0xFF4FA3FF)
    }
}

internal class Fonts(val display: FontFamily, val body: FontFamily, val bodyItalic: FontFamily)

@Composable
internal fun rememberFonts(): Fonts {
    val display = FontFamily(Font(Res.font.archivo_black))
    val body = FontFamily(
        Font(Res.font.montserrat, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(Res.font.montserrat, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    )
    val italic = FontFamily(
        Font(Res.font.montserrat_italic, FontWeight.SemiBold, FontStyle.Italic, FontVariation.Settings(FontVariation.weight(600))),
        Font(Res.font.montserrat_italic, FontWeight.ExtraBold, FontStyle.Italic, FontVariation.Settings(FontVariation.weight(800))),
    )
    return Fonts(display, body, italic)
}
