package com.focusmate.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FocusSessionEntity::class,
        StudyGoalEntity::class,
        SyllabusSubjectEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FocusMateDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun studyGoalDao(): StudyGoalDao
    abstract fun syllabusSubjectDao(): SyllabusSubjectDao

    companion object {
        fun create(context: Context): FocusMateDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                FocusMateDatabase::class.java,
                "focusmate.db"
            ).build()
        }
    }
}
