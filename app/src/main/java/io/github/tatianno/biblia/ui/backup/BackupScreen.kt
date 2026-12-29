package io.github.tatianno.biblia.ui.backup

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.backup.Backup
import io.github.tatianno.biblia.data.backup.RestorePlan
import io.github.tatianno.biblia.ui.components.BackButton
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MIME_TYPE = "application/json"

@Composable
fun BackupScreen(
    counts: StudyCounts?,
    status: BackupStatus,
    onExport: (Uri) -> Unit,
    onRead: (Uri) -> Unit,
    onImport: (Backup) -> Unit,
    onNoFilePicker: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
) {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MIME_TYPE),
    ) { uri -> uri?.let(onExport) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onRead) }
    val idle = status != BackupStatus.Working

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                stringResource(R.string.backup),
                Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(bottom = 40.dp),
            ) {
                Heading(R.string.backup_export_title)
                Paragraph(stringResource(R.string.backup_export_text))
                Paragraph(stringResource(R.string.backup_no_password))
                counts?.let {
                    val hasStudies = it.highlights + it.notes > 0
                    Paragraph(
                        if (hasStudies) {
                            stringResource(R.string.backup_now, countsText(it.highlights, it.notes))
                        } else {
                            stringResource(R.string.backup_nothing)
                        },
                    )
                    Button(
                        onClick = {
                            launch(onNoFilePicker) { exportLauncher.launch(fileName()) }
                        },
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .heightIn(min = 48.dp),
                        enabled = idle && hasStudies,
                    ) { Text(stringResource(R.string.backup_export)) }
                }

                Heading(R.string.backup_import_title)
                Paragraph(stringResource(R.string.backup_import_text))
                OutlinedButton(
                    // Muitos aplicativos não informam o tipo do arquivo, então todos são aceitos.
                    onClick = {
                        launch(onNoFilePicker) { importLauncher.launch(arrayOf("*/*")) }
                    },
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .heightIn(min = 48.dp),
                    enabled = idle,
                ) { Text(stringResource(R.string.backup_import)) }
            }
        }
    }
    StatusDialog(status, onImport, onDismiss)
}

private inline fun launch(onNoFilePicker: () -> Unit, action: () -> Unit) {
    try {
        action()
    } catch (_: ActivityNotFoundException) {
        onNoFilePicker()
    }
}

private fun fileName(): String =
    "biblia-backup-${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())}.json"

@Composable
private fun StatusDialog(
    status: BackupStatus,
    onImport: (Backup) -> Unit,
    onDismiss: () -> Unit,
) {
    when (status) {
        BackupStatus.Idle, BackupStatus.Working -> Unit
        is BackupStatus.Exported -> MessageDialog(
            stringResource(R.string.backup_exported),
            countsText(status.counts.highlights, status.counts.notes),
            onDismiss,
        )
        is BackupStatus.ReadyToImport -> BackupDialog(
            title = stringResource(R.string.backup_confirm_title),
            text = previewText(status.backup),
            onDismiss = onDismiss,
            confirmLabel = R.string.backup_confirm,
            onConfirm = { onImport(status.backup) },
            dismissLabel = R.string.cancel,
        )
        is BackupStatus.Imported -> MessageDialog(
            stringResource(R.string.backup_imported),
            resultText(status.result),
            onDismiss,
        )
        is BackupStatus.Failed -> MessageDialog(
            stringResource(R.string.backup_failed),
            stringResource(status.error.message),
            onDismiss,
        )
    }
}

private val BackupError.message: Int
    get() = when (this) {
        BackupError.WRITE -> R.string.backup_error_write
        BackupError.READ -> R.string.backup_error_read
        BackupError.INVALID -> R.string.backup_error_invalid
        BackupError.NEWER -> R.string.backup_error_newer
        BackupError.EMPTY -> R.string.backup_error_empty
        BackupError.NO_FILE_PICKER -> R.string.backup_error_no_picker
    }

@Composable
private fun countsText(highlights: Int, notes: Int): String {
    val parts = buildList {
        if (highlights > 0) {
            add(pluralStringResource(R.plurals.highlighted_verses, highlights, highlights))
        }
        if (notes > 0) add(pluralStringResource(R.plurals.notes_count, notes, notes))
    }
    return if (parts.size == 2) {
        stringResource(R.string.two_items, parts[0], parts[1])
    } else {
        parts.firstOrNull().orEmpty()
    }
}

@Composable
private fun previewText(backup: Backup): String {
    val date = DateFormat.getDateInstance(DateFormat.LONG, Locale.forLanguageTag("pt-BR"))
        .format(Date(backup.createdAt))
    val counts = countsText(backup.highlights.size, backup.notes.size)
    val text = stringResource(R.string.backup_preview, date, counts)
    if (backup.skipped == 0) return text
    val skipped = pluralStringResource(R.plurals.backup_skipped, backup.skipped, backup.skipped)
    return "$text\n\n$skipped"
}

@Composable
private fun resultText(result: RestorePlan): String {
    if (result.isEmpty) return stringResource(R.string.backup_nothing_new)
    val added = countsText(result.newHighlights.size, result.newNotes.size)
    val updated = countsText(result.updatedHighlights.size, result.updatedNotes.size)
    return buildList {
        if (added.isNotEmpty()) add(stringResource(R.string.backup_added, added))
        if (updated.isNotEmpty()) add(stringResource(R.string.backup_updated, updated))
    }.joinToString("\n")
}

@Composable
private fun MessageDialog(title: String, text: String, onDismiss: () -> Unit) =
    BackupDialog(title, text, onDismiss, R.string.ok, onDismiss)

@Composable
private fun BackupDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    confirmLabel: Int,
    onConfirm: () -> Unit,
    dismissLabel: Int? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onConfirm) { Text(stringResource(confirmLabel)) } },
        dismissButton = dismissLabel?.let {
            { TextButton(onDismiss) { Text(stringResource(it)) } }
        },
        title = { Text(title) },
        text = { Text(text) },
        containerColor = BibliaThemeTokens.extras.chromeBackground,
    )
}

@Composable
private fun Heading(text: Int) {
    Text(
        stringResource(text),
        Modifier
            .padding(top = 24.dp, bottom = 4.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun Paragraph(text: String) {
    Text(
        text,
        Modifier.padding(vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    )
}
