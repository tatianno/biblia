package io.github.tatianno.biblia.ui.image

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.preferences.ImageFormat
import io.github.tatianno.biblia.data.preferences.ImageTemplate
import io.github.tatianno.biblia.ui.components.BackButton
import io.github.tatianno.biblia.ui.theme.ClassicGold
import io.github.tatianno.biblia.ui.theme.LeatherBlack
import io.github.tatianno.biblia.ui.theme.LeatherSurface
import io.github.tatianno.biblia.ui.theme.LightInk
import io.github.tatianno.biblia.ui.theme.LightPaper
import io.github.tatianno.biblia.ui.theme.SepiaInk
import io.github.tatianno.biblia.ui.theme.SepiaPaper
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class TemplateOption(
    val template: ImageTemplate,
    val label: Int,
    val paper: Color,
    val ink: Color,
)

private val TemplateOptions = listOf(
    TemplateOption(ImageTemplate.PAPER, R.string.image_paper, LightPaper, LightInk),
    TemplateOption(ImageTemplate.SEPIA, R.string.image_sepia, SepiaPaper, SepiaInk),
    TemplateOption(ImageTemplate.NIGHT, R.string.image_night, LeatherBlack, Color(0xFFE8E1D5)),
    TemplateOption(ImageTemplate.LEATHER, R.string.image_leather, LeatherSurface, ClassicGold),
)

private data class ImageRequest(
    val content: VerseImageContent,
    val template: ImageTemplate,
    val format: ImageFormat,
)

private sealed interface Preview {
    data object Loading : Preview
    data object TooLong : Preview

    /** A imagem mostrada é a mesma que será compartilhada. */
    data class Ready(val image: ImageBitmap, val request: ImageRequest) : Preview
}

@Composable
fun VerseImageScreen(
    content: VerseImageContent,
    template: ImageTemplate,
    format: ImageFormat,
    onTemplateChange: (ImageTemplate) -> Unit,
    onFormatChange: (ImageFormat) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val renderer = remember(context) { VerseImageRenderer(context) }
    val request = ImageRequest(content, template, format)
    val preview by produceState<Preview>(Preview.Loading, request) {
        // A imagem anterior continua à vista até a nova ficar pronta.
        value = withContext(Dispatchers.Default) {
            renderer.render(content, template, format)?.let { Preview.Ready(it, request) }
                ?: Preview.TooLong
        }
    }
    var sharing by remember { mutableStateOf(false) }
    val shareTitle = stringResource(R.string.image_title)
    val failure = stringResource(R.string.image_failed)

    fun share(image: ImageBitmap) {
        sharing = true
        scope.launch {
            try {
                shareImage(context, saveImage(context, image, content.reference), shareTitle)
            } catch (_: IOException) {
                Toast.makeText(context, failure, Toast.LENGTH_LONG).show()
            } finally {
                sharing = false
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                shareTitle,
                Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val previewContent: @Composable (Modifier) -> Unit = {
                PreviewArea(preview, content, format, it)
            }
            val controls: @Composable (Modifier) -> Unit = { modifier ->
                Controls(
                    template = template,
                    format = format,
                    onTemplateChange = onTemplateChange,
                    onFormatChange = onFormatChange,
                    // Só vale a imagem das opções atuais, não a que ainda está sendo trocada.
                    image = (preview as? Preview.Ready)
                        ?.takeIf { it.request == request && !sharing }
                        ?.image,
                    onShare = ::share,
                    modifier = modifier,
                )
            }
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize()) {
                    previewContent(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    controls(Modifier.weight(1f))
                }
            } else {
                val controlsHeight = maxHeight * 0.6f
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    previewContent(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    controls(
                        Modifier
                            .widthIn(max = 560.dp)
                            .heightIn(max = controlsHeight),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewArea(
    preview: Preview,
    content: VerseImageContent,
    format: ImageFormat,
    modifier: Modifier,
) {
    Box(modifier.padding(horizontal = 24.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        when (preview) {
            Preview.Loading -> Unit
            Preview.TooLong -> Text(
                stringResource(
                    if (format == ImageFormat.SQUARE) {
                        R.string.image_too_long_square
                    } else {
                        R.string.image_too_long
                    },
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
            )
            is Preview.Ready -> Image(
                preview.image,
                stringResource(R.string.image_preview, content.reference, content.text),
                Modifier.border(1.dp, MaterialTheme.colorScheme.outline),
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
            )
        }
    }
}

@Composable
private fun Controls(
    template: ImageTemplate,
    format: ImageFormat,
    onTemplateChange: (ImageTemplate) -> Unit,
    onFormatChange: (ImageFormat) -> Unit,
    image: ImageBitmap?,
    onShare: (ImageBitmap) -> Unit,
    modifier: Modifier,
) {
    val garamond = remember { FontFamily(Font(R.font.eb_garamond_regular)) }
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
    ) {
        Label(R.string.image_template)
        Row(
            Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TemplateOptions.forEach { option ->
                Option(
                    label = option.label,
                    selected = option.template == template,
                    paper = option.paper,
                    onClick = { onTemplateChange(option.template) },
                ) {
                    Text(
                        "Aa",
                        Modifier.clearAndSetSemantics { },
                        color = option.ink,
                        fontFamily = garamond,
                        fontSize = 26.sp,
                    )
                }
            }
        }
        Label(R.string.image_format, Modifier.padding(top = 8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FormatOption(R.string.image_square, format == ImageFormat.SQUARE) {
                onFormatChange(ImageFormat.SQUARE)
            }
            FormatOption(R.string.image_vertical, format == ImageFormat.VERTICAL) {
                onFormatChange(ImageFormat.VERTICAL)
            }
        }
        Button(
            onClick = { image?.let(onShare) },
            modifier = Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            enabled = image != null,
        ) { Text(stringResource(R.string.image_share)) }
    }
}

@Composable
private fun Label(text: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(text),
        modifier.padding(bottom = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun RowScope.Option(
    label: Int,
    selected: Boolean,
    paper: Color,
    onClick: () -> Unit,
    sample: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(paper)
                .selectionBorder(selected),
            contentAlignment = Alignment.Center,
        ) { sample() }
        Text(
            stringResource(label),
            Modifier.padding(vertical = 6.dp),
            color = if (selected) colors.onBackground else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun RowScope.FormatOption(label: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.background else colors.primaryContainer)
            .selectionBorder(selected)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Modifier.selectionBorder(selected: Boolean): Modifier {
    val colors = MaterialTheme.colorScheme
    return border(
        if (selected) 2.5.dp else 1.dp,
        if (selected) colors.primary else colors.outline,
        RoundedCornerShape(12.dp),
    )
}
