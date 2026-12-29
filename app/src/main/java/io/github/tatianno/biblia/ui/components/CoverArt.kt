package io.github.tatianno.biblia.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import io.github.tatianno.biblia.ui.theme.ClassicGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Douração usada na capa e na imagem de corino. */
val GoldBrush = Brush.linearGradient(
    0f to Color(0xFFD9BC7C),
    0.45f to ClassicGold,
    0.7f to Color(0xFFE2C88D),
    1f to Color(0xFFA98540),
)

private const val CORNER_LINE = "M10 72V46C30 46 46 30 46 10H72"
private const val CORNER_INNER_LINE = "M10 38C25 38 38 25 38 10"
private const val CORNER_LEAF = "M12 12C20 13 27 19 29 29C19 27 13 20 12 12Z"
private const val RAYS = 48

/** Cantoneira da moldura, numa grade de 80 x 80. */
class CoverCorner {
    val line = parse(CORNER_LINE)
    val innerLine = parse(CORNER_INNER_LINE)
    val leaf = parse(CORNER_LEAF)

    private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()
}

/** Moldura dupla com cantoneiras, ocupando toda a área de desenho. */
fun DrawScope.coverFrame(unit: Float, corner: CoverCorner) {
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
fun DrawScope.coverEmblem() {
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
