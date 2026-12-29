package io.github.tatianno.biblia.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.user.NoteWithLinks
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import io.github.tatianno.biblia.ui.theme.HighlightColor

/** Com a tela deitada sobra pouca altura para o texto, então os nomes das cores saem. */
private val CompactHeight = 480.dp

/**
 * Painel com as ações dos versículos selecionados. Não bloqueia a leitura: dá para tocar
 * em outros versículos com ele aberto.
 *
 * @param selectedColors cores presentes na seleção; `null` indica versículo sem grifo.
 * @param notes anotações que tocam algum dos versículos selecionados.
 */
@Composable
fun VerseActions(
    reference: String,
    selectedColors: Set<HighlightColor?>,
    notes: List<NoteWithLinks>,
    onNoteClick: (Long) -> Unit,
    onAnnotate: () -> Unit,
    onColorClick: (HighlightColor) -> Unit,
    onCopy: () -> Unit,
    onImage: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
) {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val compact = with(LocalDensity.current) { windowHeight.toDp() } < CompactHeight
    Surface(
        color = BibliaThemeTokens.extras.chromeBackground,
        contentColor = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 12.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    reference,
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClose) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        stringResource(R.string.close_selection),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (notes.isNotEmpty()) {
                Column(
                    Modifier
                        .heightIn(max = if (compact) 48.dp else 108.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                ) {
                    notes.forEach { NoteRow(it) { onNoteClick(it.note.id) } }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HighlightColor.entries.forEach { color ->
                    ColorOption(
                        color = color,
                        selected = selectedColors.singleOrNull() == color,
                        showLabel = !compact,
                        onClick = { onColorClick(color) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            HorizontalDivider(
                Modifier.padding(horizontal = 12.dp, vertical = if (compact) 2.dp else 8.dp),
                color = MaterialTheme.colorScheme.outline,
            )
            Row(Modifier.fillMaxWidth()) {
                Action(R.drawable.ic_note, R.string.annotate, true, onAnnotate, Modifier.weight(1f))
                Action(R.drawable.ic_copy, R.string.copy, true, onCopy, Modifier.weight(1f))
                Action(R.drawable.ic_image, R.string.image, true, onImage, Modifier.weight(1f))
                Action(
                    R.drawable.ic_erase,
                    R.string.clear_highlight,
                    enabled = selectedColors.any { it != null },
                    onClick = onClear,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NoteRow(note: NoteWithLinks, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = stringResource(R.string.open_note),
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_note),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            note.note.title ?: note.note.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
        )
    }
}

@Composable
private fun ColorOption(
    color: HighlightColor,
    selected: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.highlight_with, color.label)
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color.colorFor(BibliaThemeTokens.extras.isDark))
                .border(
                    if (selected) 2.5.dp else 1.dp,
                    if (selected) colors.primary else colors.onBackground.copy(alpha = 0.14f),
                    CircleShape,
                ),
        )
        if (showLabel) {
            Text(
                color.label,
                Modifier.clearAndSetSemantics { },
                color = colors.onSurfaceVariant,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun Action(
    icon: Int,
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.38f)
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null)
        Text(
            stringResource(label),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
