package io.github.tatianno.biblia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tatianno.biblia.ui.BibleApp
import io.github.tatianno.biblia.ui.reader.ReaderViewModel
import io.github.tatianno.biblia.ui.theme.BibliaTheme
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens

class MainActivity : ComponentActivity() {
    private val viewModel: ReaderViewModel by viewModels { ReaderViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            // Até as preferências carregarem, fica à vista só o fundo "papel" da janela.
            settings?.let { reading ->
                BibliaTheme(reading.themeMode) {
                    SystemBarIcons(dark = !BibliaThemeTokens.extras.isDark)
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            state?.let {
                                BibleApp(
                                    state = it,
                                    fontSizeSp = reading.fontSizeSp,
                                    onOpenChapter = viewModel::open,
                                    onHighlight = viewModel::highlight,
                                    onClearHighlight = viewModel::clearHighlight,
                                )
                            }
                        }
                    }
                }
            }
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
}
