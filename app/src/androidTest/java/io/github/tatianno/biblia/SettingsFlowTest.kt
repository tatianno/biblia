package io.github.tatianno.biblia

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.tatianno.biblia.data.preferences.LineSpacing
import io.github.tatianno.biblia.data.preferences.ReadingSettings
import io.github.tatianno.biblia.data.preferences.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SettingsFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences =
        (context.applicationContext as BibleApplication).container.readingPreferences

    private val defaults = object : ExternalResource() {
        override fun before() = reset()
        override fun after() = reset()

        private fun reset() = runBlocking {
            preferences.saveLastLocation(65, 1)
            preferences.saveThemeMode(ThemeMode.LIGHT)
            preferences.saveFontSize(ReadingSettings.DEFAULT_FONT_SIZE_SP)
            preferences.saveLineSpacing(LineSpacing.NORMAL)
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(defaults).around(compose)

    private fun saved() = runBlocking { preferences.settings.first() }

    @Test
    fun coverOpensToTheReader() {
        compose.waitUntilDoesNotExist(hasTestTag("cover"), 10_000)
        compose.waitForText("Judas, servo")
        // Girar a tela não mostra a capa de novo.
        compose.activityRule.scenario.recreate()
        compose.waitUntilAtLeastOneExists(hasText("Judas, servo", substring = true), 10_000)
        compose.onNode(hasTestTag("cover")).assertDoesNotExist()
    }

    @Test
    fun savesReadingSettings() {
        compose.waitForText("Judas, servo")
        compose.onNodeWithContentDescription("Ajustes de leitura").performClick()
        compose.waitForText("Tamanho da letra")
        compose.onNodeWithText("Escuro").performClick()
        compose.onNodeWithContentDescription("Maior").performScrollTo().performClick()
        compose.onNode(
            hasContentDescription("Tamanho da letra") and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
        ).performSemanticsAction(SemanticsActions.SetProgress) { it(24f) }
        compose.waitUntil(5_000) {
            saved().run {
                themeMode == ThemeMode.DARK && lineSpacing == LineSpacing.WIDE && fontSizeSp == 24f
            }
        }

        compose.activityRule.scenario.recreate()
        compose.waitForText("Tamanho da letra")
        compose.onNodeWithText("Escuro").assertIsSelected()
        compose.onNodeWithText("24").assertExists()
        assertEquals(24f, saved().fontSizeSp)
    }

    @Test
    fun aboutShowsTheProjectAndCreditsTheTranslation() {
        compose.waitForText("Judas, servo")
        compose.onNodeWithContentDescription("Ajustes de leitura").performClick()
        compose.waitForText("Sobre o aplicativo")
        compose.onNodeWithText("Sobre o aplicativo").performScrollTo().performClick()
        compose.waitForText("Copyright © Diego Santos, Mario Sérgio e Marco Teles")
        compose.onNodeWithText("Licença Creative Commons Atribuição 3.0 Brasil").assertExists()
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        compose.onNodeWithText("Versão $version").assertExists()
        compose.onNodeWithText("github.com/tatianno/biblia").assertExists()
        compose.onNodeWithText("Abrir").assertHasClickAction()
        compose.onNodeWithText("Escrever").assertHasClickAction()
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.waitForText("Judas, servo")
    }
}
