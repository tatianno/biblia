package io.github.tatianno.biblia

import android.content.ClipboardManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.text.LinkAnnotation
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
class HighlightFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val container = (context.applicationContext as BibleApplication).container

    /** Usa Judas 1 e deixa o capítulo sem grifos antes e depois de cada teste. */
    private val cleanChapter = object : ExternalResource() {
        override fun before() = runBlocking {
            container.readingPreferences.saveLastLocation(JUDE, 1)
            clear()
        }

        override fun after() = runBlocking { clear() }

        private suspend fun clear() =
            container.userStudyRepository.clearVerseHighlights(JUDE, 1, (1..25).toList())
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(cleanChapter).around(compose)

    private fun tapVerse(verse: Int) {
        compose.onNodeWithTag("chapter_text").performFirstLinkClick {
            (it.item as? LinkAnnotation.Clickable)?.tag == verse.toString()
        }
        compose.waitForIdle()
    }

    private fun savedHighlights() = runBlocking {
        container.userStudyRepository.observeChapterHighlights(JUDE, 1).first()
            .associate { it.verse to it.colorHex }
    }

    private fun waitForHighlights(expected: Map<Int, String>) {
        compose.waitUntil(5_000) { savedHighlights() == expected }
        compose.waitForIdle()
    }

    @Test
    fun highlightsChangesAndClears() {
        compose.waitUntilAtLeastOneExists(hasText("Judas, servo", substring = true), 10_000)

        tapVerse(1)
        compose.onNodeWithText("Judas 1:1").assertExists()
        compose.onNodeWithText("Limpar grifo").assertIsNotEnabled()
        tapVerse(2)
        compose.onNodeWithText("Judas 1:1–2").assertExists()
        compose.onNodeWithContentDescription("Grifar com Ouro").performClick()
        waitForHighlights(mapOf(1 to "#F3E1A0", 2 to "#F3E1A0"))
        compose.onNodeWithText("Judas 1:1–2").assertDoesNotExist()

        tapVerse(2)
        compose.onNodeWithContentDescription("Grifar com Ouro").assertIsSelected()
        compose.onNodeWithContentDescription("Grifar com Celeste").performClick()
        waitForHighlights(mapOf(1 to "#F3E1A0", 2 to "#C9DCEB"))

        tapVerse(1)
        compose.onNodeWithText("Limpar grifo").performClick()
        waitForHighlights(mapOf(2 to "#C9DCEB"))
    }

    @Test
    fun tappingAgainOrBackClosesSelection() {
        compose.waitUntilAtLeastOneExists(hasText("Judas, servo", substring = true), 10_000)
        tapVerse(1)
        tapVerse(1)
        compose.onNodeWithText("Copiar").assertDoesNotExist()

        tapVerse(2)
        compose.activityRule.scenario.recreate()
        compose.waitUntilAtLeastOneExists(hasText("Judas 1:2"), 10_000)
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Judas 1:2").assertDoesNotExist()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Próximo capítulo: Apocalipse 1"))
    }

    @Test
    fun copiesVerseWithReference() {
        compose.waitUntilAtLeastOneExists(hasText("Judas, servo", substring = true), 10_000)
        tapVerse(2)
        compose.onNodeWithText("Copiar").performClick()
        // O Android só entrega a área de transferência a quem está com o foco da janela.
        var copied: String? = null
        compose.waitUntil(10_000) {
            compose.activityRule.scenario.onActivity {
                copied = it.getSystemService(ClipboardManager::class.java)
                    .primaryClip?.getItemAt(0)?.text?.toString()
            }
            copied != null
        }
        assertEquals(
            "Misericórdia a vós, e a paz e o amor vos sejam multiplicados.\nJudas 1:2 (Bíblia Livre)",
            copied,
        )
    }

    private companion object {
        const val JUDE = 65
    }
}
