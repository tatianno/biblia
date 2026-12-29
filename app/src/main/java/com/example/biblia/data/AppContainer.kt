package com.example.biblia.data

import android.content.Context
import com.example.biblia.data.bible.BibleDatabase
import com.example.biblia.data.preferences.ReadingPreferences
import com.example.biblia.data.repository.BibleRepository
import com.example.biblia.data.repository.UserStudyRepository
import com.example.biblia.data.user.UserDatabase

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

    val readingPreferences: ReadingPreferences by lazy {
        ReadingPreferences(appContext)
    }
}
