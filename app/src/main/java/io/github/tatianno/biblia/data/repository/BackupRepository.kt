package io.github.tatianno.biblia.data.repository

import android.content.ContentResolver
import android.net.Uri
import io.github.tatianno.biblia.data.backup.Backup
import io.github.tatianno.biblia.data.backup.BackupFormat
import io.github.tatianno.biblia.data.backup.InvalidBackupException
import io.github.tatianno.biblia.data.backup.RestorePlan
import io.github.tatianno.biblia.data.user.UserStudyDao
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class BackupRepository(
    private val contentResolver: ContentResolver,
    private val userStudyDao: UserStudyDao,
    private val bibleRepository: BibleRepository,
) {
    suspend fun export(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val backup = userStudyDao.createBackup(System.currentTimeMillis())
        // O texto fica pronto antes de abrir o arquivo, para não deixar um backup pela metade.
        val bytes = BackupFormat.write(backup).toByteArray()
        // "wt" limpa o arquivo antes, caso a pessoa escolha substituir um que já existe.
        val output = contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
        output.use { it.write(bytes) }
        backup
    }

    suspend fun read(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val chapters = bibleRepository.observeBooks().first { it.isNotEmpty() }
            .associate { it.id to it.chaptersCount }
        val input = contentResolver.openInputStream(uri) ?: throw IOException()
        val bytes = input.use { it.readAtMost(MAX_BYTES) }
        BackupFormat.read(bytes.decodeToString(), chapters)
    }

    suspend fun restore(backup: Backup): RestorePlan = userStudyDao.restore(backup)

    /** O seletor aceita qualquer arquivo, e abrir um vídeo inteiro esgotaria a memória. */
    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = read(buffer)
            if (count < 0) return output.toByteArray()
            output.write(buffer, 0, count)
            if (output.size() > limit) throw InvalidBackupException()
        }
    }

    private companion object {
        const val MAX_BYTES = 20 * 1024 * 1024
    }
}
