package io.github.tatianno.biblia.ui.image

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.preferences.ImageFormat
import io.github.tatianno.biblia.data.preferences.ImageTemplate
import io.github.tatianno.biblia.ui.components.CoverCorner
import io.github.tatianno.biblia.ui.components.GoldBrush
import io.github.tatianno.biblia.ui.components.coverEmblem
import io.github.tatianno.biblia.ui.components.coverFrame
import io.github.tatianno.biblia.ui.theme.AntiqueGold
import io.github.tatianno.biblia.ui.theme.ClassicGold
import io.github.tatianno.biblia.ui.theme.DarkInkMuted
import io.github.tatianno.biblia.ui.theme.DeepGold
import io.github.tatianno.biblia.ui.theme.LeatherBlack
import io.github.tatianno.biblia.ui.theme.LightInk
import io.github.tatianno.biblia.ui.theme.LightInkMuted
import io.github.tatianno.biblia.ui.theme.LightPaper
import io.github.tatianno.biblia.ui.theme.SepiaGold
import io.github.tatianno.biblia.ui.theme.SepiaInk
import io.github.tatianno.biblia.ui.theme.SepiaInkMuted
import io.github.tatianno.biblia.ui.theme.SepiaPaper
import io.github.tatianno.biblia.ui.theme.SoftGold

private const val WIDTH = 1080
private const val CENTER = WIDTH / 2f
private const val LINE_HEIGHT = 1.26f

/** Abaixo disso o texto fica difícil de ler na tela de um celular. */
private const val MIN_TEXT_SIZE = 40

private val NightPaper = Color(0xFF151310)
private val NightInk = Color(0xFFE8E1D5)
private val SepiaNumeral = Color(0xFFEADDC1)

/**
 * Desenha a imagem de um versículo segundo `design/modelos-versiculo.svg`. As medidas são em
 * pixels da imagem final e não dependem da tela nem do tamanho de letra do aparelho.
 */
class VerseImageRenderer(context: Context) {
    private val resources = context.applicationContext.resources
    private val measurer = TextMeasurer(
        createFontFamilyResolver(context.applicationContext),
        Density(1f),
        LayoutDirection.Ltr,
        cacheSize = 0,
    )
    private val family = FontFamily(
        Font(R.font.eb_garamond_regular),
        Font(R.font.eb_garamond_italic, style = FontStyle.Italic),
    )
    private val corner by lazy { CoverCorner() }
    private val leather by lazy {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val tile = BitmapFactory.decodeResource(resources, R.drawable.leather, options)
        ShaderBrush(ImageShader(tile.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }

    /** Devolve `null` quando o texto não cabe em um tamanho legível. */
    fun render(
        content: VerseImageContent,
        template: ImageTemplate,
        format: ImageFormat,
    ): ImageBitmap? {
        val vertical = format == ImageFormat.VERTICAL
        val height = if (vertical) 1920 else WIDTH
        val draw = when (template) {
            ImageTemplate.PAPER -> paper(content, vertical)
            ImageTemplate.SEPIA -> sepia(content, vertical)
            ImageTemplate.NIGHT -> night(content, vertical)
            ImageTemplate.LEATHER -> leather(content, vertical)
        } ?: return null
        val image = ImageBitmap(WIDTH, height)
        CanvasDrawScope().draw(
            Density(1f),
            LayoutDirection.Ltr,
            Canvas(image),
            Size(WIDTH.toFloat(), height.toFloat()),
            draw,
        )
        return image
    }

    private fun paper(content: VerseImageContent, vertical: Boolean): (DrawScope.() -> Unit)? {
        val verse = fit(
            content.text,
            style(LightInk, TextAlign.Center),
            maxWidth = if (vertical) 840 else 848,
            maxHeight = if (vertical) 900 else 640,
            maxSize = if (vertical) 118 else 108,
        ) ?: return null
        return {
            drawRect(LightPaper)
            val total = verse.height + 162
            val top = (size.height - total) / 2 - if (vertical) 0 else 14
            block(verse, CENTER - verse.width / 2, top)
            val rule = top + verse.height + 70
            drawLine(AntiqueGold, Offset(420f, rule), Offset(518f, rule), 2.5f)
            drawLine(AntiqueGold, Offset(562f, rule), Offset(660f, rule), 2.5f)
            drawPath(
                Path().apply {
                    moveTo(CENTER, rule - 9)
                    lineTo(CENTER + 9, rule)
                    lineTo(CENTER, rule + 9)
                    lineTo(CENTER - 9, rule)
                    close()
                },
                AntiqueGold,
            )
            line(content.reference, style(DeepGold), 46, CENTER, rule + 80, 0.5f, 900)
            credit(content, LightInkMuted, CENTER, size.height - if (vertical) 250 else 62, 0.5f)
        }
    }

    private fun sepia(content: VerseImageContent, vertical: Boolean): (DrawScope.() -> Unit)? {
        val verse = fit(
            content.text,
            style(SepiaInk),
            maxWidth = WIDTH - 2 * MARGIN,
            maxHeight = if (vertical) 900 else 640,
            maxSize = if (vertical) 112 else 104,
        ) ?: return null
        return {
            drawRect(SepiaPaper)
            numeral(content.firstVerse, vertical)
            val top = if (vertical) (size.height - verse.height) / 2 - 60 else 112f
            block(verse, MARGIN.toFloat(), top)
            val left = MARGIN.toFloat()
            if (vertical) {
                val baseline = top + verse.height + 110
                line(content.reference, style(SepiaGold), 48, left, baseline, 0f, WIDTH - 2 * MARGIN)
                credit(content, SepiaInkMuted, left, size.height - 250, 0f)
            } else {
                signature(content, SepiaGold, SepiaInkMuted, 48, size.height - 104)
            }
        }
    }

    private fun night(content: VerseImageContent, vertical: Boolean): (DrawScope.() -> Unit)? {
        val verse = fit(
            content.text,
            style(NightInk),
            maxWidth = WIDTH - 2 * MARGIN - 20,
            maxHeight = if (vertical) 820 else 600,
            maxSize = if (vertical) 92 else 84,
        ) ?: return null
        return {
            drawRect(NightPaper)
            val baseline = size.height - if (vertical) 390 else 104
            block(verse, MARGIN.toFloat(), baseline - (if (vertical) 96 else 92) - verse.height)
            signature(content, SoftGold, DarkInkMuted, 44, baseline)
        }
    }

    private fun leather(content: VerseImageContent, vertical: Boolean): (DrawScope.() -> Unit)? {
        val verse = fit(
            content.text,
            style(GoldBrush, TextAlign.Center),
            maxWidth = if (vertical) 800 else 824,
            maxHeight = if (vertical) 840 else 510,
            maxSize = if (vertical) 108 else 98,
        ) ?: return null
        return {
            drawRect(LeatherBlack)
            drawRect(leather)
            drawRect(
                Brush.radialGradient(
                    listOf(LeatherBlack.copy(alpha = 0.35f), Color(0xD60E0D0B)),
                    center = Offset(size.width * 0.45f, size.height * 0.36f),
                    radius = size.maxDimension * 0.7f,
                ),
            )
            // A arte da capa é medida em dp; aqui, 360 dp ocupam a largura da imagem.
            val inner = Size(size.width - 2 * FRAME_MARGIN, size.height - 2 * FRAME_MARGIN)
            val canvas = drawContext.canvas
            canvas.save()
            canvas.translate(FRAME_MARGIN, FRAME_MARGIN)
            CanvasDrawScope().draw(Density(WIDTH / 360f), layoutDirection, canvas, inner) {
                coverFrame(0.57f, corner)
            }
            canvas.restore()

            val emblemCenter = if (vertical) 330f else 205f
            val emblemRadius = if (vertical) 86f else 61f
            inset(
                left = CENTER - emblemRadius,
                top = emblemCenter - emblemRadius,
                right = CENTER - emblemRadius,
                bottom = size.height - emblemCenter - emblemRadius,
            ) { coverEmblem() }

            val areaTop = emblemCenter + emblemRadius
            val areaBottom = size.height - if (vertical) 280 else 148
            val top = areaTop + (areaBottom - areaTop - verse.height - 90) / 2
            block(verse, CENTER - verse.width / 2, top)
            line(content.reference, style(ClassicGold), 44, CENTER, top + verse.height + 84, 0.5f, 800)
            credit(content, ClassicGold, CENTER, size.height - if (vertical) 250 else 112, 0.5f)
        }
    }

    private fun style(color: Color, align: TextAlign = TextAlign.Start) =
        style(SolidColor(color), align)

    private fun style(brush: Brush, align: TextAlign = TextAlign.Start) = TextStyle(
        brush = brush,
        fontFamily = family,
        // Algarismos altos: os antigos da fonte fazem o 1 parecer a letra I.
        fontFeatureSettings = "lnum, kern, liga",
        textAlign = align,
    )

    /** Versículo já composto; a altura vai do alto da primeira linha à base da última. */
    private class Block(val layout: TextLayoutResult, val fontSize: Int) {
        val width = layout.size.width.toFloat()
        val height = (layout.lineCount - 1) * fontSize * LINE_HEIGHT + fontSize * 1.02f
    }

    /** Usa a maior letra que cabe e depois estreita as linhas, para que fiquem equilibradas. */
    private fun fit(
        text: String,
        style: TextStyle,
        maxWidth: Int,
        maxHeight: Int,
        maxSize: Int,
    ): Block? {
        fun measure(fontSize: Int, width: Int) = measurer.measure(
            text,
            style.copy(fontSize = fontSize.sp, lineHeight = (fontSize * LINE_HEIGHT).sp),
            constraints = Constraints(maxWidth = width),
        )

        fun fits(fontSize: Int): Boolean {
            val layout = measure(fontSize, maxWidth)
            return layout.lineCount * fontSize * LINE_HEIGHT <= maxHeight && !layout.breaksWords()
        }

        val fontSize = lastTrue(MIN_TEXT_SIZE, maxSize, ::fits) ?: return null
        val lines = measure(fontSize, maxWidth).lineCount
        // Procura a menor largura, contada como o quanto dá para estreitar.
        val narrowing = lastTrue(0, maxWidth - 1) { cut ->
            val layout = measure(fontSize, maxWidth - cut)
            layout.lineCount <= lines && !layout.breaksWords()
        } ?: 0
        return Block(measure(fontSize, maxWidth - narrowing), fontSize)
    }

    private fun TextLayoutResult.breaksWords(): Boolean {
        val text = layoutInput.text
        return (0 until lineCount - 1).any { line ->
            val last = text[getLineEnd(line) - 1]
            !last.isWhitespace() && last !in "-–—"
        }
    }

    /** Maior valor aceito, sabendo que tudo abaixo de um valor aceito também é. */
    private inline fun lastTrue(first: Int, last: Int, accept: (Int) -> Boolean): Int? {
        if (!accept(first)) return null
        var low = first
        var high = last
        while (low < high) {
            val middle = (low + high + 1) / 2
            if (accept(middle)) low = middle else high = middle - 1
        }
        return low
    }

    private fun DrawScope.block(block: Block, left: Float, top: Float) {
        val baseline = top + block.fontSize * 0.82f
        drawText(block.layout, topLeft = Offset(left, baseline - block.layout.firstBaseline))
    }

    /** Escreve uma linha; [anchor] diz que ponto dela fica em [x]: 0 início, 0.5 meio, 1 fim. */
    private fun DrawScope.line(
        text: String,
        style: TextStyle,
        fontSize: Int,
        x: Float,
        baseline: Float,
        anchor: Float,
        maxWidth: Int,
    ) {
        fun measure(size: Int) = measurer.measure(
            text,
            style.copy(fontSize = size.sp),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            softWrap = false,
            constraints = Constraints(maxWidth = maxWidth),
        )

        val size = lastTrue(MIN_LINE_SIZE, fontSize) { !measure(it).hasVisualOverflow }
        val layout = measure(size ?: MIN_LINE_SIZE)
        drawText(
            layout,
            topLeft = Offset(x - layout.size.width * anchor, baseline - layout.firstBaseline),
        )
    }

    private fun DrawScope.credit(
        content: VerseImageContent,
        color: Color,
        x: Float,
        baseline: Float,
        anchor: Float,
    ) = line(
        content.credit,
        style(color).copy(fontStyle = FontStyle.Italic),
        CREDIT_SIZE,
        x,
        baseline,
        anchor,
        CREDIT_WIDTH,
    )

    /** Referência à esquerda e crédito à direita, na mesma linha. */
    private fun DrawScope.signature(
        content: VerseImageContent,
        color: Color,
        creditColor: Color,
        fontSize: Int,
        baseline: Float,
    ) {
        val width = WIDTH - 2 * MARGIN - CREDIT_WIDTH - 24
        line(content.reference, style(color), fontSize, MARGIN.toFloat(), baseline, 0f, width)
        credit(content, creditColor, (WIDTH - MARGIN).toFloat(), baseline, 1f)
    }

    /** Número do versículo como marca-d'água, encostado na borda direita. */
    private fun DrawScope.numeral(verse: Int, vertical: Boolean) {
        val fontSize = (if (vertical) 1500f else 1120f) * when {
            verse < 10 -> 1f
            verse < 100 -> 0.8f
            else -> 0.58f
        }
        val layout = measurer.measure(
            verse.toString(),
            style(SepiaNumeral).copy(fontSize = fontSize.sp),
            softWrap = false,
        )
        val baseline = if (vertical) size.height * 0.66f else 850f
        drawText(
            layout,
            topLeft = Offset(
                size.width + fontSize * 0.03f - layout.size.width,
                baseline - layout.firstBaseline,
            ),
        )
    }

    private companion object {
        const val MARGIN = 104
        const val FRAME_MARGIN = 46f
        const val CREDIT_SIZE = 36
        const val CREDIT_WIDTH = 240
        const val MIN_LINE_SIZE = 26
    }
}
