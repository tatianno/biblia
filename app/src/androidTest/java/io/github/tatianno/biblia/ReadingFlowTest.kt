package io.github.tatianno.biblia

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ReadingFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    private val startAtGenesis = object : ExternalResource() {
        override fun before() = runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            (context.applicationContext as BibleApplication).container.readingPreferences
                .saveLastLocation(1, 1)
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(startAtGenesis).around(compose)

    private fun waitForVerse(text: String) =
        compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)

    @Test
    fun choosesPassageAndRestoresIt() {
        waitForVerse("No princípio criou Deus")

        compose.onNodeWithText("Gênesis 1").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Antigo Testamento"))
        compose.onNodeWithTag("books_list").performScrollToNode(hasText("Salmos"))
        compose.onNodeWithText("Salmos").performClick()
        compose.waitUntilAtLeastOneExists(hasText("150 capítulos"))
        compose.onNodeWithTag("chapters_grid").performScrollToNode(hasContentDescription("Capítulo 23"))
        compose.onNodeWithContentDescription("Capítulo 23").performClick()
        waitForVerse("O SENHOR é meu pastor")

        compose.activityRule.scenario.recreate()
        waitForVerse("O SENHOR é meu pastor")
        compose.onNodeWithText("Salmos 23").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Salmos"))
        compose.onNodeWithText("Salmos").assertIsSelected()
    }

    @Test
    fun movesBetweenChaptersAndBooks() {
        waitForVerse("No princípio criou Deus")
        compose.onNodeWithContentDescription("Próximo capítulo: Gênesis 2").performClick()
        waitForVerse("E foram concluídos os céus")
        compose.onNodeWithContentDescription("Capítulo anterior: Gênesis 1").performClick()
        waitForVerse("No princípio criou Deus")

        // Obadias tem um só capítulo: abre direto e os vizinhos são outros livros.
        compose.onNodeWithText("Gênesis 1").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Antigo Testamento"))
        compose.onNodeWithTag("books_list").performScrollToNode(hasText("Obadias"))
        compose.onNodeWithText("Obadias").performClick()
        waitForVerse("Visão de Obadias")
        compose.onNodeWithContentDescription("Próximo capítulo: Jonas 1").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Jonas 1"))
        compose.onNodeWithContentDescription("Capítulo anterior: Obadias 1").assertExists()
    }
}
