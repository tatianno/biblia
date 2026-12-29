package io.github.tatianno.biblia.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reading_preferences",
)

enum class ThemeMode {
    LIGHT,
    DARK,
    SEPIA,
    SYSTEM,
}

/** Altura da linha em relação ao tamanho da letra. */
enum class LineSpacing(val factor: Float) {
    COMPACT(1.42f),
    NORMAL(1.6f),
    WIDE(1.85f),
}

/** Modelos da imagem de versículo. */
enum class ImageTemplate { PAPER, SEPIA, NIGHT, LEATHER }

enum class ImageFormat { SQUARE, VERTICAL }

data class ReadingSettings(
    val translationId: String = DEFAULT_TRANSLATION_ID,
    val lastBookId: Int = DEFAULT_BOOK_ID,
    val lastChapter: Int = DEFAULT_CHAPTER,
    val fontSizeSp: Float = DEFAULT_FONT_SIZE_SP,
    val lineSpacing: LineSpacing = LineSpacing.NORMAL,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val imageTemplate: ImageTemplate = ImageTemplate.PAPER,
    val imageFormat: ImageFormat = ImageFormat.SQUARE,
) {
    companion object {
        const val DEFAULT_TRANSLATION_ID = "blivre"
        const val DEFAULT_BOOK_ID = 1
        const val DEFAULT_CHAPTER = 1
        const val DEFAULT_FONT_SIZE_SP = 18f
        const val MIN_FONT_SIZE_SP = 14f
        const val MAX_FONT_SIZE_SP = 30f
    }
}

class ReadingPreferences(private val context: Context) {

    private object Keys {
        val TRANSLATION_ID = stringPreferencesKey("translation_id")
        val LAST_BOOK_ID = intPreferencesKey("last_book_id")
        val LAST_CHAPTER = intPreferencesKey("last_chapter")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val IMAGE_TEMPLATE = stringPreferencesKey("image_template")
        val IMAGE_FORMAT = stringPreferencesKey("image_format")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<ReadingSettings> = context.readingDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.LIGHT
        val rawFontSize = prefs[Keys.FONT_SIZE_SP] ?: ReadingSettings.DEFAULT_FONT_SIZE_SP
        ReadingSettings(
            translationId = prefs[Keys.TRANSLATION_ID] ?: ReadingSettings.DEFAULT_TRANSLATION_ID,
            lastBookId = prefs[Keys.LAST_BOOK_ID] ?: ReadingSettings.DEFAULT_BOOK_ID,
            lastChapter = prefs[Keys.LAST_CHAPTER] ?: ReadingSettings.DEFAULT_CHAPTER,
            fontSizeSp = rawFontSize.coerceIn(
                ReadingSettings.MIN_FONT_SIZE_SP,
                ReadingSettings.MAX_FONT_SIZE_SP,
            ),
            lineSpacing = LineSpacing.entries.firstOrNull { it.name == prefs[Keys.LINE_SPACING] }
                ?: LineSpacing.NORMAL,
            themeMode = themeMode,
            imageTemplate = ImageTemplate.entries.firstOrNull { it.name == prefs[Keys.IMAGE_TEMPLATE] }
                ?: ImageTemplate.PAPER,
            imageFormat = ImageFormat.entries.firstOrNull { it.name == prefs[Keys.IMAGE_FORMAT] }
                ?: ImageFormat.SQUARE,
        )
    }

    suspend fun saveLastLocation(bookId: Int, chapter: Int) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.LAST_BOOK_ID] = bookId
            prefs[Keys.LAST_CHAPTER] = chapter
        }
    }

    suspend fun saveTranslation(translationId: String) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.TRANSLATION_ID] = translationId
        }
    }

    suspend fun saveFontSize(fontSizeSp: Float) {
        val clamped = fontSizeSp.coerceIn(
            ReadingSettings.MIN_FONT_SIZE_SP,
            ReadingSettings.MAX_FONT_SIZE_SP,
        )
        context.readingDataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE_SP] = clamped
        }
    }

    suspend fun saveLineSpacing(lineSpacing: LineSpacing) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.LINE_SPACING] = lineSpacing.name
        }
    }

    suspend fun saveImageTemplate(template: ImageTemplate) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.IMAGE_TEMPLATE] = template.name
        }
    }

    suspend fun saveImageFormat(format: ImageFormat) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.IMAGE_FORMAT] = format.name
        }
    }

    suspend fun saveThemeMode(themeMode: ThemeMode) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }
}
