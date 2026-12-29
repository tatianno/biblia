package io.github.tatianno.biblia.data.bible

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TranslationEntity::class,
        BookEntity::class,
        VerseEntity::class,
        VerseFtsEntity::class,
    ],
    // Igual ao SCHEMA_VERSION de data-pipeline/build_bible_db.py.
    version = 3,
    exportSchema = false,
)
abstract class BibleDatabase : RoomDatabase() {

    abstract fun bibleDao(): BibleDao

    companion object {
        const val DATABASE_NAME = "bible.db"
        private const val ASSET_PATH = "databases/bible.db"

        @Volatile
        private var instance: BibleDatabase? = null

        fun getInstance(context: Context): BibleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BibleDatabase::class.java,
                    DATABASE_NAME,
                )
                    .createFromAsset(ASSET_PATH)
                    // Só tem texto bíblico: em versão nova, o arquivo do app substitui o antigo.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
