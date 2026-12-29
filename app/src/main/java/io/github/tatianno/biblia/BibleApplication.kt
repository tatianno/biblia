package io.github.tatianno.biblia

import android.app.Application
import io.github.tatianno.biblia.data.AppContainer

class BibleApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
