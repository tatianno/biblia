package com.example.biblia

import android.app.Application
import com.example.biblia.data.AppContainer

class BibleApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
