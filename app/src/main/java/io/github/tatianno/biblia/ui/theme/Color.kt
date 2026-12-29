package io.github.tatianno.biblia.ui.theme

import androidx.compose.ui.graphics.Color

// Identidade clássica: capa em corino preto e letras douradas
val LeatherBlack = Color(0xFF1B1917)
val LeatherSurface = Color(0xFF25221E)
val AntiqueGold = Color(0xFFB89348)
val ClassicGold = Color(0xFFC9A45C)
val SoftGold = Color(0xFFD4B46A)
val DeepGold = Color(0xFF8A6A28)
val SepiaGold = Color(0xFF855E22)

// Tema Claro (padrão — papel branco suave / quase pastel + tinta preta)
val LightPaper = Color(0xFFFAF8F4)
val LightSurface = Color(0xFFF4F0E8)
val LightSurfaceElevated = Color(0xFFEAE3D5)
val LightInk = Color(0xFF1E1C19)
val LightInkMuted = Color(0xFF686054)
val LightRule = Color(0xFFD9D0C0)

// Tema Sépia (leituras longas e estudo)
val SepiaPaper = Color(0xFFF2E8D2)
val SepiaSurface = Color(0xFFEADFCA)
val SepiaSurfaceElevated = Color(0xFFE1D3B8)
val SepiaInk = Color(0xFF33291E)
val SepiaInkMuted = Color(0xFF6E5D48)
val SepiaRule = Color(0xFFCEBE9F)

// Tema Escuro (opcional — "Corino Noturno" suave)
val DarkPaper = Color(0xFF1A1815)
val DarkSurface = Color(0xFF23201C)
val DarkSurfaceElevated = Color(0xFF2D2924)
val DarkInk = Color(0xFFE2DBD0)
val DarkInkMuted = Color(0xFFA79D8E)
val DarkRule = Color(0xFF3B352D)

// Paleta de grifos suaves (5 cores)
enum class HighlightColor(
    val label: String,
    val hex: String,
    val lightColor: Color,
    val darkColor: Color,
) {
    GOLD(
        label = "Ouro",
        hex = "#F3E1A0",
        lightColor = Color(0xFFF3E1A0),
        darkColor = Color(0xFF4F421E),
    ),
    PEACH(
        label = "Pêssego",
        hex = "#F3CFC0",
        lightColor = Color(0xFFF3CFC0),
        darkColor = Color(0xFF523026),
    ),
    SAGE(
        label = "Sálvia",
        hex = "#CDE2C6",
        lightColor = Color(0xFFCDE2C6),
        darkColor = Color(0xFF2B4028),
    ),
    SKY(
        label = "Celeste",
        hex = "#C9DCEB",
        lightColor = Color(0xFFC9DCEB),
        darkColor = Color(0xFF24394A),
    ),
    LAVENDER(
        label = "Lavanda",
        hex = "#DDD3E6",
        lightColor = Color(0xFFDDD3E6),
        darkColor = Color(0xFF3B3048),
    );

    fun colorFor(isDark: Boolean): Color = if (isDark) darkColor else lightColor

    companion object {
        fun fromHex(hex: String): HighlightColor =
            entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: GOLD
    }
}
