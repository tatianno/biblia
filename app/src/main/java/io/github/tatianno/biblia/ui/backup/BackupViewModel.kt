package io.github.tatianno.biblia.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tatianno.biblia.BibleApplication
import io.github.tatianno.biblia.data.backup.Backup
import io.github.tatianno.biblia.data.backup.InvalidBackupException
import io.github.tatianno.biblia.data.backup.NewerBackupException
import io.github.tatianno.biblia.data.backup.RestorePlan
import io.github.tatianno.biblia.data.repository.BackupRepository
import io.github.tatianno.biblia.data.repository.UserStudyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudyCounts(val highlights: Int, val notes: Int)

enum class BackupError { WRITE, READ, INVALID, NEWER, EMPTY, NO_FILE_PICKER }

sealed interface BackupStatus {
    data object Idle : BackupStatus
    data object Working : BackupStatus
    data class Exported(val counts: StudyCounts) : BackupStatus

    /** Arquivo lido, à espera da confirmação. */
    data class ReadyToImport(val backup: Backup) : BackupStatus
    data class Imported(val result: RestorePlan) : BackupStatus
    data class Failed(val error: BackupError) : BackupStatus
}

class BackupViewModel(
    private val backupRepository: BackupRepository,
    userStudyRepository: UserStudyRepository,
) : ViewModel() {

    val counts: StateFlow<StudyCounts?> = combine(
        userStudyRepository.observeAllHighlights(),
        userStudyRepository.observeAllNotes(),
    ) { highlights, notes -> StudyCounts(highlights.size, notes.size) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _status = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val status: StateFlow<BackupStatus> = _status.asStateFlow()

    fun export(uri: Uri) = work(BackupError.WRITE) {
        val backup = backupRepository.export(uri)
        BackupStatus.Exported(StudyCounts(backup.highlights.size, backup.notes.size))
    }

    fun read(uri: Uri) = work(BackupError.READ) {
        val backup = backupRepository.read(uri)
        if (backup.isEmpty) {
            BackupStatus.Failed(BackupError.EMPTY)
        } else {
            BackupStatus.ReadyToImport(backup)
        }
    }

    fun import(backup: Backup) = work(BackupError.READ) {
        BackupStatus.Imported(backupRepository.restore(backup))
    }

    fun onNoFilePicker() {
        _status.value = BackupStatus.Failed(BackupError.NO_FILE_PICKER)
    }

    fun dismiss() {
        _status.value = BackupStatus.Idle
    }

    private fun work(fallback: BackupError, action: suspend () -> BackupStatus) {
        if (_status.value == BackupStatus.Working) return
        _status.value = BackupStatus.Working
        viewModelScope.launch {
            _status.value = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: InvalidBackupException) {
                BackupStatus.Failed(BackupError.INVALID)
            } catch (_: NewerBackupException) {
                BackupStatus.Failed(BackupError.NEWER)
            } catch (_: Exception) {
                // Cada provedor de arquivos falha com exceções próprias.
                BackupStatus.Failed(fallback)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BibleApplication).container
                BackupViewModel(container.backupRepository, container.userStudyRepository)
            }
        }
    }
}
