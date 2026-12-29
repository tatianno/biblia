package io.github.tatianno.biblia

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.tatianno.biblia.data.backup.InvalidBackupException
import io.github.tatianno.biblia.data.backup.NewerBackupException
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val container =
        (instrumentation.targetContext.applicationContext as BibleApplication).container
    private val studies = container.userStudyRepository
    private val backups = container.backupRepository
    private val file = File(instrumentation.targetContext.cacheDir, "backup-teste.json")

    /** Faz as vezes do seletor de arquivos do sistema, devolvendo sempre o arquivo de teste. */
    private val filePicker = object : Instrumentation.ActivityMonitor() {
        override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? =
            when (intent.action) {
                Intent.ACTION_CREATE_DOCUMENT, Intent.ACTION_OPEN_DOCUMENT ->
                    Instrumentation.ActivityResult(
                        Activity.RESULT_OK,
                        Intent().setData(Uri.fromFile(file)),
                    )
                else -> null
            }
    }

    private val cleanStudies = object : ExternalResource() {
        override fun before() {
            runBlocking { container.readingPreferences.saveLastLocation(65, 1) }
            clear()
            instrumentation.addMonitor(filePicker)
        }

        override fun after() {
            instrumentation.removeMonitor(filePicker)
            clear()
            file.delete()
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(cleanStudies).around(compose)

    private fun clear() = runBlocking {
        studies.observeAllNotes().first().forEach { studies.deleteNoteById(it.note.id) }
        studies.observeAllHighlights().first().forEach { studies.deleteHighlightById(it.id) }
    }

    private fun highlights() = runBlocking { studies.observeAllHighlights().first() }
        .map { it.copy(id = 0) }.sortedBy { it.verse }

    private fun notes() = runBlocking { studies.observeAllNotes().first() }.map { item ->
        item.note.copy(id = 0) to item.links.map { it.copy(noteId = 0) }.sortedBy { it.verseStart }
    }

    private fun createStudies() = runBlocking {
        studies.setVerseHighlights(65, 1, listOf(2, 3), "#F3DF9B")
        studies.saveNote(0, "Título \"com aspas\"", "Linha 1\nÇão 🙏 \\ fim", 65, 1, listOf(2, 3, 5))
        studies.saveNote(0, null, "Sem título", 19, 119, listOf(176))
    }

    private fun openBackup() {
        compose.waitForText("Judas, servo")
        compose.onNodeWithContentDescription("Meus estudos").performClick()
        compose.waitForText("Backup")
        compose.onNodeWithText("Backup").performClick()
        compose.waitForText("Escolher arquivo")
    }

    @Test
    fun exportsAndImportsEverything() {
        createStudies()
        val highlights = highlights()
        val notes = notes()
        openBackup()
        compose.waitForText("2 versículos grifados e 2 anotações")
        compose.onNodeWithText("Exportar para arquivo").performScrollTo().performClick()
        compose.waitForText("Backup salvo")
        compose.onNodeWithText("OK").performClick()

        clear()
        compose.waitForText("Ainda não há grifos nem anotações")
        compose.onNodeWithText("Exportar para arquivo").assertIsNotEnabled()
        compose.onNodeWithText("Escolher arquivo").performScrollTo().performClick()
        compose.waitForText("Importar este backup?")
        assertTrue(highlights().isEmpty())
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()
        assertTrue(highlights().isEmpty())

        compose.onNodeWithText("Escolher arquivo").performScrollTo().performClick()
        compose.waitForText("Importar este backup?")
        compose.activityRule.scenario.recreate()
        compose.waitForText("Importar este backup?")
        compose.onNode(hasText("Importar") and hasClickAction()).performClick()
        compose.waitForText("Adicionados: 2 versículos grifados e 2 anotações.")
        assertEquals(highlights, highlights())
        assertEquals(notes.toSet(), notes().toSet())
    }

    @Test
    fun rejectsOtherFiles() {
        openBackup()
        file.writeText("isto não é um backup")
        compose.onNodeWithText("Escolher arquivo").performScrollTo().performClick()
        compose.waitForText("Este arquivo não é um backup do aplicativo")
    }

    @Test
    fun validatesTheFile() {
        fun read(text: String) = runBlocking {
            file.writeText(text)
            backups.read(Uri.fromFile(file))
        }
        fun json(app: String, version: Int, highlights: String = "", notes: String = "") =
            """{"app":"$app","version":$version,"created_at":1,"highlights":[$highlights],"notes":[$notes]}"""
        fun highlight(book: Int, chapter: Int, verse: Int, color: String = "#F3DF9B") =
            """{"book":$book,"chapter":$chapter,"verse":$verse,"color":"$color","created_at":1,"updated_at":1}"""

        val app = "io.github.tatianno.biblia"
        assertThrows(InvalidBackupException::class.java) { read("") }
        assertThrows(InvalidBackupException::class.java) { read("{}") }
        assertThrows(InvalidBackupException::class.java) { read(json("outro", 1)) }
        assertThrows(NewerBackupException::class.java) { read(json(app, 2)) }

        val huge = """{"body":"x","created_at":1,"updated_at":1,"passages":[""" +
            """{"book":1,"chapter":1,"verse_start":1,"verse_end":2000000000}]}"""
        val valid = highlight(65, 1, 2)
        val backup = read(
            json(
                app, 1,
                listOf(
                    valid, highlight(67, 1, 1), highlight(65, 2, 1), highlight(65, 1, 0),
                    highlight(65, 1, 1, "azul"), "{}", "7",
                ).joinToString(","),
                huge,
            ),
        )
        assertEquals(2, backup.highlights.single().verse)
        assertTrue(backup.notes.isEmpty())
        assertEquals(7, backup.skipped)
    }
}
