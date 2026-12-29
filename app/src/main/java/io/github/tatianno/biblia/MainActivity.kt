package io.github.tatianno.biblia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tatianno.biblia.ui.BibleApp
import io.github.tatianno.biblia.ui.cover.CoverScreen
import io.github.tatianno.biblia.ui.reader.ReaderViewModel
import io.github.tatianno.biblia.ui.theme.BibliaTheme
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: ReaderViewModel by viewModels { ReaderViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val coldStart = savedInstanceState == null
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var showCover by rememberSaveable { mutableStateOf(coldStart) }
            Box(Modifier.fillMaxSize()) {
                settings?.let { reading ->
                    BibliaTheme(reading.themeMode) {
                        SystemBarIcons(dark = !showCover && !BibliaThemeTokens.extras.isDark)
                        CompositionLocalProvider(
                            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                            ) {
                                state?.let { BibleApp(it, reading, viewModel) }
                            }
                        }
                    }
                }
                Cover(visible = showCover, ready = state != null) { showCover = false }
            }
        }
    }

    /** A capa cobre o carregamento e se abre sozinha; um toque a dispensa antes. */
    @Composable
    private fun Cover(visible: Boolean, ready: Boolean, onClose: () -> Unit) {
        val close by rememberUpdatedState(onClose)
        LaunchedEffect(ready) {
            if (!ready) return@LaunchedEffect
            // O tempo só corre com a capa já na tela, pois o primeiro quadro pode demorar.
            repeat(3) { withFrameNanos { } }
            delay(COVER_MILLIS)
            close()
        }
        AnimatedVisibility(visible, enter = EnterTransition.None, exit = fadeOut(tween(COVER_FADE_MILLIS))) {
            CoverScreen(onTap = { if (ready) close() })
        }
    }

    /** Os ícones do sistema seguem o tema do app, que pode ser diferente do tema do Android. */
    @Composable
    private fun SystemBarIcons(dark: Boolean) {
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = dark
                isAppearanceLightNavigationBars = dark
            }
        }
    }

    private companion object {
        const val COVER_MILLIS = 900L
        const val COVER_FADE_MILLIS = 450
    }
}
