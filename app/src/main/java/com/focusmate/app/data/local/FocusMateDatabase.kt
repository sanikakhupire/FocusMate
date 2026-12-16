package com.focusmate.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FocusSessionEntity::class,
        StudyGoalEntity::class,
        SyllabusSubjectEntity::class,
        RevisionItemEntity::class,
        MockTestEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FocusMateDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun studyGoalDao(): StudyGoalDao
    abstract fun syllabusSubjectDao(): SyllabusSubjectDao
    abstract fun revisionDao(): RevisionDao
    abstract fun mockTestDao(): MockTestDao

    companion object {
        fun create(context: Context): FocusMateDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                FocusMateDatabase::class.java,
                "focusmate.db"
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
