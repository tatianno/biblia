package io.github.tatianno.biblia

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.LinkAnnotation
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.tatianno.biblia.ui.theme.HighlightColor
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
class NotesFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val container = (context.applicationContext as BibleApplication).container
    private val studies = container.userStudyRepository

    /** Começa em Judas 1 e deixa o app sem notas nem grifos antes e depois de cada teste. */
    private val cleanStudies = object : ExternalResource() {
        override fun before() = runBlocking {
            container.readingPreferences.saveLastLocation(JUDE, 1)
            clear()
        }

        override fun after() = runBlocking { clear() }

        private suspend fun clear() {
            studies.observeAllNotes().first().forEach { studies.deleteNoteById(it.note.id) }
            studies.observeAllHighlights().first().forEach { studies.deleteHighlightById(it.id) }
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(cleanStudies).around(compose)

    private fun waitFor(text: String) =
        compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)

    private fun tapVerse(verse: Int) {
        compose.onNodeWithTag("chapter_text").performFirstLinkClick {
            (it.item as? LinkAnnotation.Clickable)?.tag == verse.toString()
        }
        compose.waitForIdle()
    }

    private fun notes() = runBlocking { studies.observeAllNotes().first() }

    @Test
    fun createsEditsAndDeletesNote() {
        waitFor("Judas, servo")
        tapVerse(2)
        tapVerse(3)
        tapVerse(5)
        compose.onNodeWithText("Anotar").performClick()
        waitFor("Judas 1:2–3, 5")
        compose.onNodeWithText("Salvar").assertIsNotEnabled()
        compose.onNodeWithTag("note_title").performTextInput("Título de teste")
        compose.onNodeWithTag("note_body").performTextInput("Corpo de teste")
        compose.activityRule.scenario.recreate()
        waitFor("Corpo de teste")
        compose.onNodeWithText("Salvar").performClick()
        waitFor("2•")

        val saved = notes().single()
        assertEquals("Título de teste", saved.note.title)
        assertEquals("Corpo de teste", saved.note.body)
        assertEquals(setOf(2, 3, 5), saved.verses)

        // Um versículo no meio do trecho também leva à nota.
        tapVerse(3)
        compose.onNodeWithText("Título de teste").performClick()
        waitFor("Corpo de teste")
        compose.onNodeWithTag("note_body").performTextReplacement("Outro corpo")
        compose.onNodeWithText("Salvar").performClick()
        waitFor("Judas, servo")
        assertEquals("Outro corpo", notes().single().note.body)
        assertEquals(setOf(2, 3, 5), notes().single().verses)

        tapVerse(5)
        compose.onNodeWithText("Título de teste").performClick()
        waitFor("Outro corpo")
        compose.onNodeWithContentDescription("Excluir anotação").performClick()
        compose.onNodeWithText("Excluir").performClick()
        waitFor("Judas, servo")
        assertEquals(0, notes().size)
    }

    @Test
    fun asksBeforeDiscarding() {
        waitFor("Judas, servo")
        tapVerse(1)
        compose.onNodeWithText("Anotar").performClick()
        waitFor("Judas 1:1")
        compose.onNodeWithTag("note_body").performTextInput("Rascunho")
        compose.onNodeWithContentDescription("Fechar").performClick()
        compose.onNodeWithText("Continuar editando").performClick()
        compose.onNodeWithText("Rascunho").assertExists()
        compose.onNodeWithContentDescription("Fechar").performClick()
        compose.onNodeWithText("Sair sem salvar").performClick()
        waitFor("Judas, servo")
        assertEquals(0, notes().size)
    }

    @Test
    fun studiesListFiltersAndOpensPassage() {
        runBlocking {
            studies.setVerseHighlights(PSALMS, 119, listOf(105), HighlightColor.GOLD.hex)
            studies.setVerseHighlights(JUDE, 1, listOf(1, 2), HighlightColor.SKY.hex)
            studies.saveNote(title = null, body = "Nota solta", bookId = JUDE, chapter = 1, verses = listOf(3))
        }
        waitFor("Judas, servo")
        compose.onNodeWithContentDescription("Meus estudos").performClick()
        waitFor("Salmos 119:105")
        compose.onNodeWithText("Judas 1:1–2").assertIsDisplayed()

        compose.onNodeWithContentDescription("Mostrar só Celeste").performClick()
        compose.onNodeWithText("Salmos 119:105").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mostrar só Lavanda").performClick()
        compose.onNodeWithText("Nenhum grifo na cor Lavanda").assertIsDisplayed()

        compose.onNodeWithText("Anotações").performClick()
        compose.onNodeWithText("Nota solta").assertIsDisplayed()
        compose.onNodeWithText("Grifos").performClick()
        compose.onNodeWithText("Todos").performClick()
        compose.onNodeWithText("Salmos 119:105").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Próximo capítulo: Salmos 120"), 10_000)
        waitFor("Nun: Tua palavra")
    }

    private companion object {
        const val PSALMS = 19
        const val JUDE = 65
    }
}
