package io.github.tatianno.biblia

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SearchFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val container = (context.applicationContext as BibleApplication).container

    private val startAtJude = object : ExternalResource() {
        override fun before() = runBlocking { container.readingPreferences.saveLastLocation(65, 1) }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(startAtJude).around(compose)

    private fun waitFor(text: String) =
        compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)

    @Test
    fun findsOpensAndReturnsToTheSameList() {
        waitFor("Judas, servo")
        compose.onNodeWithContentDescription("Buscar").performClick()
        waitFor("Encontre um versículo")
        compose.onNodeWithTag("search_field").performTextInput("PASTOR")
        waitFor("93 versículos")
        compose.onNodeWithTag("search_results").performScrollToNode(hasText("Salmos 23:1"))
        compose.onNodeWithText("Salmos 23:1").performClick()
        waitFor("Ele me faz deitar em pastos verdes")

        compose.onNodeWithContentDescription("Buscar").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Salmos 23:1"), 10_000)
        compose.onNodeWithText("Salmos 23:1").assertIsDisplayed()

        compose.onNodeWithTag("search_field").performTextReplacement("xyzw")
        waitFor("Nenhum versículo encontrado")
        compose.onNodeWithContentDescription("Limpar busca").performClick()
        waitFor("Encontre um versículo")

        // Sair pela seta descarta a busca.
        compose.onNodeWithTag("search_field").performTextInput("ovelha")
        waitFor("Gênesis")
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Buscar"), 10_000)
        compose.onNodeWithContentDescription("Buscar").performClick()
        waitFor("Encontre um versículo")
    }

    @Test
    fun searchRules() = runBlocking {
        suspend fun search(text: String) = container.bibleRepository.searchVerses("blivre", text)
        assertEquals(search("coração").total, search("CORACAO").total)
        // Palavra curta vale inteira: com "fez" e "feriu" seriam mais de 2.500.
        assertEquals(235, search("fé").total)
        // Sem a palavra inteira, o começo dela já serve.
        assertTrue(search("vlx").total == 0)
        assertTrue(search("gên").total > 0)
        assertEquals(0, search("\"").total)
        val common = search("Deus")
        assertEquals(500, common.verses.size)
        assertTrue(common.total > 3_000)
        assertEquals("Salmos 46:3", search("águas rujam").verses.single().run { "$bookName $chapter:$verse" })
    }
}
