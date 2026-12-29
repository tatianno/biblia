package io.github.tatianno.biblia

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule

/** Espera o texto aparecer com a capa de abertura já fechada, pois ela recebe os toques. */
@OptIn(ExperimentalTestApi::class)
fun ComposeTestRule.waitForText(text: String) {
    waitUntilDoesNotExist(hasTestTag("cover"), 10_000)
    waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)
}
