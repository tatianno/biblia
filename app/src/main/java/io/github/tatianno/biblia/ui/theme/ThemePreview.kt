package io.github.tatianno.biblia.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.data.preferences.ThemeMode

private data class SampleVerse(
    val number: Int,
    val text: String,
    val highlight: HighlightColor? = null,
    val hasNote: Boolean = false,
)

private val sampleVerses = listOf(
    SampleVerse(
        number = 16,
        text = "Porque Deus amou ao mundo de tal maneira, que deu o seu Filho unigênito; para que todo aquele que nele crê não pereça, mas tenha a vida eterna.",
        highlight = HighlightColor.GOLD,
        hasNote = true,
    ),
    SampleVerse(
        number = 17,
        text = "Porque Deus não mandou seu Filho ao mundo para que condenasse ao mundo; mas sim para que o mundo por ele fosse salvo;",
    ),
    SampleVerse(
        number = 18,
        text = "Quem nele crer não é condenado; mas quem não crê já está condenado; pois não tem crido no nome do unigênito Filho de Deus.",
        highlight = HighlightColor.SAGE,
    ),
    SampleVerse(
        number = 19,
        text = "E esta é a condenação: que a luz veio ao mundo, e as pessoas amaram mais as trevas que a luz, porque suas obras eram más.",
    ),
)

@Composable
private fun ThemeShowcase(themeMode: ThemeMode, subtitle: String) {
    BibliaTheme(themeMode = themeMode) {
        val colors = MaterialTheme.colorScheme
        val extras = BibliaThemeTokens.extras

        Surface(color = colors.background, modifier = Modifier.width(360.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Faixa superior inspirada na capa em corino preto e letras douradas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(extras.coverBlack)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "BÍBLIA SAGRADA",
                        color = extras.coverGold,
                        style = MaterialTheme.typography.labelLarge.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFC8C0B2),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                ) {
                    // Cabeçalho do capítulo + filete dourado
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = "João 3",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.onBackground,
                        )
                        Text(
                            text = "Bíblia Livre",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(thickness = 1.dp, color = colors.primary.copy(alpha = 0.65f))
                    Spacer(modifier = Modifier.height(16.dp))

                    // Amostra dos versículos
                    sampleVerses.forEach { verse ->
                        val bg = verse.highlight?.colorFor(extras.isDark) ?: Color.Transparent
                        val annotated = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (verse.hasNote) extras.noteIndicator else colors.onSurfaceVariant,
                                    baselineShift = BaselineShift.Superscript,
                                ),
                            ) {
                                append("${verse.number}")
                                if (verse.hasNote) append("•")
                                append(" ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = colors.onBackground,
                                    background = bg,
                                ),
                            ) {
                                append(verse.text)
                            }
                        }

                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.75.dp, color = colors.outline)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Amostra das 5 cores de grifo
                    Text(
                        text = "CORES DE GRIFO",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HighlightColor.entries.forEach { item ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(item.colorFor(extras.isDark))
                                        .border(
                                            width = 0.75.dp,
                                            color = colors.outline,
                                            shape = CircleShape,
                                        ),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Barra inferior discreta de exemplo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(extras.chromeBackground)
                            .border(0.75.dp, colors.outline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("‹ Jo 2", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                        Text("• 16 tem nota", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                        Text("Jo 4 ›", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Preview(name = "1. Claro (Padrão)", showBackground = true)
@Composable
private fun PreviewLightTheme() {
    ThemeShowcase(themeMode = ThemeMode.LIGHT, subtitle = "Claro")
}

@Preview(name = "2. Sépia (Estudo)", showBackground = true)
@Composable
private fun PreviewSepiaTheme() {
    ThemeShowcase(themeMode = ThemeMode.SEPIA, subtitle = "Sépia")
}

@Preview(name = "3. Escuro (Opcional)", showBackground = true)
@Composable
private fun PreviewDarkTheme() {
    ThemeShowcase(themeMode = ThemeMode.DARK, subtitle = "Escuro")
}
