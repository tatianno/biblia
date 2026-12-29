package io.github.tatianno.biblia.ui.cover

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.ui.components.CoverCorner
import io.github.tatianno.biblia.ui.components.GoldBrush
import io.github.tatianno.biblia.ui.components.coverEmblem
import io.github.tatianno.biblia.ui.components.coverFrame
import io.github.tatianno.biblia.ui.theme.LeatherBlack
import kotlin.math.min

/** Capa de Bíblia clássica, em corino preto com douração, mostrada ao abrir o app. */
@Composable
fun CoverScreen(onTap: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cover_description)
    val leather = ImageBitmap.imageResource(R.drawable.leather)
    val texture = remember(leather) {
        ShaderBrush(ImageShader(leather, TileMode.Repeated, TileMode.Repeated))
    }
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            // A capa fica com os toques, para que não cheguem à leitura atrás dela.
            .pointerInput(onTap) { detectTapGestures { onTap() } }
            .background(LeatherBlack)
            .background(texture)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(LeatherBlack.copy(alpha = 0.25f), Color(0xD10E0D0B)),
                        center = Offset(size.width * 0.45f, size.height * 0.36f),
                        radius = size.maxDimension * 0.7f,
                    ),
                )
            }
            .safeDrawingPadding()
            .clearAndSetSemantics {
                contentDescription = description
                testTag = "cover"
            },
        contentAlignment = Alignment.Center,
    ) {
        // As medidas seguem o desenho original, feito para 360 x 780.
        val unit = min(maxWidth / 360.dp, maxHeight / 560.dp).coerceIn(0.5f, 1.5f)
        val corner = remember { CoverCorner() }
        Canvas(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
            coverFrame(unit, corner)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(150.dp * unit)) { coverEmblem() }
            CoverText(R.string.cover_title, 58.dp * unit, Modifier.padding(top = 14.dp * unit))
            CoverText(R.string.cover_subtitle, 30.dp * unit)
            Canvas(
                Modifier
                    .padding(top = 18.dp * unit)
                    .width(120.dp * unit)
                    .height(10.dp * unit),
            ) { fillet() }
        }
        // Com a tela deitada não sobra lugar para o nome da tradução.
        if (maxHeight > 560.dp) {
            Box(Modifier.align(Alignment.BottomCenter)) {
                CoverText(
                    R.string.translation_name,
                    15.dp * unit,
                    Modifier.padding(bottom = 62.dp),
                )
            }
        }
    }
}

@Composable
private fun CoverText(text: Int, size: Dp, modifier: Modifier = Modifier) {
    // Letras de capa: não crescem com o tamanho de fonte do sistema.
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        stringResource(text),
        modifier,
        style = TextStyle(
            brush = GoldBrush,
            fontFamily = FontFamily.Serif,
            fontSize = fontSize,
            lineHeight = fontSize * 1.2f,
        ),
    )
}

private fun DrawScope.fillet() {
    val half = size.height / 2
    val stroke = 1.dp.toPx()
    drawLine(GoldBrush, Offset(0f, half), Offset(center.x - 2 * half, half), stroke)
    drawLine(GoldBrush, Offset(center.x + 2 * half, half), Offset(size.width, half), stroke)
    val diamond = Path().apply {
        moveTo(center.x, 0f)
        lineTo(center.x + half, half)
        lineTo(center.x, size.height)
        lineTo(center.x - half, half)
        close()
    }
    drawPath(diamond, GoldBrush)
}
