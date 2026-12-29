package io.github.tatianno.biblia

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.LinkAnnotation
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.tatianno.biblia.data.preferences.ImageFormat
import io.github.tatianno.biblia.data.preferences.ImageTemplate
import io.github.tatianno.biblia.ui.image.VerseImageContent
import io.github.tatianno.biblia.ui.image.VerseImageRenderer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class VerseImageTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val container = (context.applicationContext as BibleApplication).container
    private val preferences = container.readingPreferences

    @Volatile
    private var shared: Intent? = null

    /** Fica no lugar do menu de compartilhamento do sistema e guarda o que ele receberia. */
    private val shareSheet = object : Instrumentation.ActivityMonitor() {
        override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
            if (intent.action != Intent.ACTION_CHOOSER) return null
            shared = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
            return Instrumentation.ActivityResult(Activity.RESULT_OK, null)
        }
    }

    private val defaults = object : ExternalResource() {
        override fun before() {
            reset()
            instrumentation.addMonitor(shareSheet)
        }

        override fun after() {
            instrumentation.removeMonitor(shareSheet)
            reset()
        }

        private fun reset() = runBlocking {
            preferences.saveLastLocation(65, 1)
            preferences.saveImageTemplate(ImageTemplate.PAPER)
            preferences.saveImageFormat(ImageFormat.SQUARE)
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(defaults).around(compose)

    @Test
    fun sharesTheSelectedVerseAsImage() {
        compose.waitForText("Judas, servo")
        compose.onNodeWithTag("chapter_text").performFirstLinkClick {
            (it.item as? LinkAnnotation.Clickable)?.tag == "2"
        }
        compose.waitForIdle()
        compose.onNodeWithText("Imagem").performClick()
        compose.waitForText("Compartilhar imagem")
        compose.onNodeWithText("Corino").performScrollTo().performClick()
        compose.onNodeWithText("Vertical").performScrollTo().performClick()
        compose.waitUntil(10_000) {
            runBlocking { preferences.settings.first() }.run {
                imageTemplate == ImageTemplate.LEATHER && imageFormat == ImageFormat.VERTICAL
            }
        }
        compose.onNodeWithText("Corino").assertIsSelected()
        compose.waitUntilAtLeastOneExists(hasText("Compartilhar") and isEnabled(), 10_000)
        compose.onNodeWithText("Compartilhar").performScrollTo().performClick()
        compose.waitUntil(10_000) { shared != null }
        assertEquals("image/png", shared?.type)
        assertNotEquals(0, shared!!.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertEquals(1080 to 1920, sharedSize())
    }

    private fun sharedSize(): Pair<Int, Int> {
        val uri = IntentCompat.getParcelableExtra(shared!!, Intent.EXTRA_STREAM, Uri::class.java)
        val bitmap = context.contentResolver.openInputStream(uri!!).use(BitmapFactory::decodeStream)
        return bitmap!!.width to bitmap.height
    }

    @Test
    fun everyTemplateFitsAnyVerse() = runBlocking {
        val renderer = VerseImageRenderer(context)
        val books = container.bibleRepository.observeBooks().first { it.isNotEmpty() }
        val esther = books.first { it.name == "Ester" }
        val verses = container.bibleRepository.getChapterVerses("blivre", esther.id, 8)
        val longest = verses.maxBy { it.text.length }.text
        for (template in ImageTemplate.entries) {
            for (format in ImageFormat.entries) {
                for (text in listOf("Jesus chorou.", longest)) {
                    val content = VerseImageContent(text, "1 Tessalonicenses 5:16–18, 21", "Bíblia Livre", 176)
                    val image = renderer.render(content, template, format)
                    assertNotNull("$template $format ${text.length}", image)
                    assertCornersAreOpaque(image!!.asAndroidBitmap())
                }
                val chapter = VerseImageContent(verses.joinToString(" ") { it.text }, "Ester 8", "", 1)
                assertNull(renderer.render(chapter, template, format))
            }
        }
    }

    private fun assertCornersAreOpaque(bitmap: Bitmap) {
        assertEquals(255, bitmap.getPixel(0, 0) ushr 24)
        assertEquals(255, bitmap.getPixel(bitmap.width - 1, bitmap.height - 1) ushr 24)
    }
}
