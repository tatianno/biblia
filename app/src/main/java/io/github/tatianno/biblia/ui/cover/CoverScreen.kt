package io.github.tatianno.biblia.ui.cover

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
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
import io.github.tatianno.biblia.ui.theme.ClassicGold
import io.github.tatianno.biblia.ui.theme.LeatherBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val GoldBrush = Brush.linearGradient(
    0f to Color(0xFFD9BC7C),
    0.45f to ClassicGold,
    0.7f to Color(0xFFE2C88D),
    1f to Color(0xFFA98540),
)

private const val CORNER_LINE = "M10 72V46C30 46 46 30 46 10H72"
private const val CORNER_INNER_LINE = "M10 38C25 38 38 25 38 10"
private const val CORNER_LEAF = "M12 12C20 13 27 19 29 29C19 27 13 20 12 12Z"
private const val RAYS = 48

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
        val corner = remember { Corner() }
        Canvas(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
            frame(unit, corner)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(150.dp * unit)) { emblem() }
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

private class Corner {
    val line = parse(CORNER_LINE)
    val innerLine = parse(CORNER_INNER_LINE)
    val leaf = parse(CORNER_LEAF)

    private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()
}

private fun DrawScope.frame(unit: Float, corner: Corner) {
    val gap = 7.dp.toPx()
    drawRoundRect(GoldBrush, cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(2.dp.toPx()))
    val inner = Size(size.width - 2 * gap, size.height - 2 * gap)
    drawRoundRect(
        GoldBrush,
        Offset(gap, gap),
        inner,
        CornerRadius(2.dp.toPx()),
        style = Stroke(0.7.dp.toPx()),
    )
    val scale = 1.dp.toPx() * unit
    val right = gap + inner.width
    val bottom = gap + inner.height
    listOf(
        Offset(gap, gap) to 0f,
        Offset(right, gap) to 90f,
        Offset(right, bottom) to 180f,
        Offset(gap, bottom) to 270f,
    ).forEach { (origin, angle) ->
        withTransform({
            translate(origin.x, origin.y)
            rotate(angle, Offset.Zero)
            scale(scale, scale, Offset.Zero)
        }) {
            drawPath(corner.line, ClassicGold, style = Stroke(1.2f, cap = StrokeCap.Round))
            drawPath(corner.innerLine, ClassicGold, style = Stroke(0.7f, cap = StrokeCap.Round))
            drawPath(corner.leaf, ClassicGold)
            drawCircle(ClassicGold, 1.8f, Offset(34f, 34f))
            drawCircle(ClassicGold, 1.5f, Offset(10f, 79f))
            drawCircle(ClassicGold, 1.5f, Offset(79f, 10f))
        }
    }
}

/** Cruz em um círculo com raios, numa grade de 150 x 150. */
private fun DrawScope.emblem() {
    val u = size.width / 150f
    repeat(RAYS) { index ->
        val angle = 2 * PI * index / RAYS
        val direction = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
        val length = when {
            index % 4 == 0 -> 74f
            index % 2 == 0 -> 60f
            else -> 51f
        }
        drawLine(
            GoldBrush,
            center + direction * (43f * u),
            center + direction * (length * u),
            1.1f * u,
            StrokeCap.Round,
        )
    }
    drawCircle(GoldBrush, 36f * u, style = Stroke(1.2f * u))
    drawRect(GoldBrush, center + Offset(-2.5f, -25f) * u, Size(5f, 50f) * u)
    drawRect(GoldBrush, center + Offset(-15.5f, -10f) * u, Size(31f, 5f) * u)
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
