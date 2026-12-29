package io.github.tatianno.biblia.data.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HighlightEntity::class,
        NoteEntity::class,
        NoteLinkEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class UserDatabase : RoomDatabase() {

    abstract fun userStudyDao(): UserStudyDao

    companion object {
        const val DATABASE_NAME = "user_data.db"

        @Volatile
        private var instance: UserDatabase? = null

        fun getInstance(context: Context): UserDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    UserDatabase::class.java,
                    DATABASE_NAME,
                )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
