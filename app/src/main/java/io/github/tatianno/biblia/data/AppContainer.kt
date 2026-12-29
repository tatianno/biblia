package io.github.tatianno.biblia.data

import android.content.Context
import io.github.tatianno.biblia.data.bible.BibleDatabase
import io.github.tatianno.biblia.data.preferences.ReadingPreferences
import io.github.tatianno.biblia.data.repository.BackupRepository
import io.github.tatianno.biblia.data.repository.BibleRepository
import io.github.tatianno.biblia.data.repository.UserStudyRepository
import io.github.tatianno.biblia.data.user.UserDatabase

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val bibleDatabase: BibleDatabase by lazy {
        BibleDatabase.getInstance(appContext)
    }

    private val userDatabase: UserDatabase by lazy {
        UserDatabase.getInstance(appContext)
    }

    val bibleRepository: BibleRepository by lazy {
        BibleRepository(bibleDatabase.bibleDao())
    }

    val userStudyRepository: UserStudyRepository by lazy {
        UserStudyRepository(userDatabase.userStudyDao())
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(appContext.contentResolver, userDatabase.userStudyDao(), bibleRepository)
    }

    val readingPreferences: ReadingPreferences by lazy {
        ReadingPreferences(appContext)
    }
}
