package io.github.tatianno.biblia.ui.notes

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.ui.components.HighlightedText

private const val QUOTE_MAX_LINES = 8

@Composable
fun NoteEditorScreen(
    state: NoteEditorState?,
    onSave: (title: String, body: String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        // O editor só nasce com a nota carregada, para os campos já abrirem preenchidos.
        if (state == null) {
            CloseButton(onClose, Modifier.padding(4.dp))
        } else {
            NoteEditor(state, onSave, onDelete, onClose)
        }
    }
}

@Composable
private fun NoteEditor(
    note: NoteEditorState,
    onSave: (title: String, body: String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val title = rememberTextFieldState(note.title)
    val body = rememberTextFieldState(note.body)
    val changed = title.text.toString() != note.title || body.text.toString() != note.body
    val empty = title.text.isBlank() && body.text.isBlank()
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    val isNew = note.noteId == 0L

    fun close() {
        if (changed && !empty) askDiscard = true else onClose()
    }
    BackHandler(enabled = changed && !empty) { askDiscard = true }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CloseButton(::close)
            Spacer(Modifier.weight(1f))
            if (!isNew) {
                IconButton({ askDelete = true }) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        stringResource(R.string.delete_note),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = { onSave(title.text.toString(), body.text.toString()) },
                modifier = Modifier.padding(start = 8.dp),
                enabled = changed && !empty,
            ) { Text(stringResource(R.string.save)) }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
            ) {
                Text(
                    note.reference,
                    Modifier.padding(top = 12.dp, bottom = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                )
                HighlightedText(note.quote, note.quoteColor, maxLines = QUOTE_MAX_LINES)
                HorizontalDivider(
                    Modifier.padding(vertical = 20.dp),
                    color = MaterialTheme.colorScheme.outline,
                )
                NoteField(
                    title,
                    hint = stringResource(R.string.note_title_hint),
                    style = MaterialTheme.typography.headlineSmall,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.testTag("note_title"),
                )
                val bodyFocus = remember { FocusRequester() }
                NoteField(
                    body,
                    hint = stringResource(R.string.note_body_hint),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 25.sp,
                    ),
                    lineLimits = TextFieldLineLimits.MultiLine(),
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 32.dp)
                        .heightIn(min = 160.dp)
                        .focusRequester(bodyFocus)
                        .testTag("note_body"),
                )
                if (isNew) LaunchedEffect(Unit) { bodyFocus.requestFocus() }
            }
        }
        note.updatedAt?.let { EditedAt(it) }
    }

    if (askDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.discard_question),
            text = stringResource(R.string.discard_warning),
            confirm = stringResource(R.string.discard),
            dismiss = stringResource(R.string.keep_editing),
            onConfirm = onClose,
            onDismiss = { askDiscard = false },
        )
    }
    if (askDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_note_question),
            text = stringResource(R.string.delete_note_warning),
            confirm = stringResource(R.string.delete),
            dismiss = stringResource(R.string.cancel),
            onConfirm = onDelete,
            onDismiss = { askDelete = false },
        )
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick, modifier) {
        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close))
    }
}

@Composable
private fun NoteField(
    state: TextFieldState,
    hint: String,
    style: TextStyle,
    lineLimits: TextFieldLineLimits,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = hint },
        textStyle = style.copy(color = colors.onBackground),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        lineLimits = lineLimits,
        cursorBrush = SolidColor(colors.primary),
        decorator = { field ->
            Box {
                if (state.text.isEmpty()) Text(hint, color = colors.onSurfaceVariant, style = style)
                field()
            }
        },
    )
}

@Composable
private fun EditedAt(timestamp: Long) {
    val date = DateUtils.formatDateTime(
        LocalContext.current,
        timestamp,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
    )
    HorizontalDivider(
        Modifier.padding(horizontal = 24.dp),
        color = MaterialTheme.colorScheme.outline,
    )
    Text(
        stringResource(R.string.note_edited_at, date),
        Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onDismiss) { Text(dismiss) } },
        title = { Text(title) },
        text = { Text(text) },
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    )
}
