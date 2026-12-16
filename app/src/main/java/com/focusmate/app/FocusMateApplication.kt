package com.focusmate.app

import android.app.Application
import com.focusmate.app.core.utils.StudyReminderScheduler
import com.focusmate.app.data.local.FocusMateDatabase
import com.focusmate.app.data.repository.FirebaseAuthRepositoryImpl
import com.focusmate.app.data.repository.FirestoreSocialRepositoryImpl
import com.focusmate.app.data.repository.FocusRepositoryImpl
import com.focusmate.app.data.repository.PlannerRepositoryImpl
import com.focusmate.app.data.repository.UserPreferencesRepositoryImpl
import com.focusmate.app.domain.repository.AuthRepository
import com.focusmate.app.domain.repository.FocusRepository
import com.focusmate.app.domain.repository.PlannerRepository
import com.focusmate.app.domain.repository.SocialRepository
import com.focusmate.app.domain.repository.UserPreferencesRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class AppContainer(application: Application) {
    private val database: FocusMateDatabase by lazy {
        FocusMateDatabase.create(application)
    }

    private val firebaseAuth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    val focusRepository: FocusRepository by lazy {
        FocusRepositoryImpl(database.focusSessionDao())
    }

    val plannerRepository: PlannerRepository by lazy {
        PlannerRepositoryImpl(
            goalDao = database.studyGoalDao(),
            syllabusDao = database.syllabusSubjectDao(),
            revisionDao = database.revisionDao(),
            mockTestDao = database.mockTestDao()
        )
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepositoryImpl(application)
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepositoryImpl(
            auth = firebaseAuth,
            firestore = firestore
        )
    }

    val socialRepository: SocialRepository by lazy {
        FirestoreSocialRepositoryImpl(
            auth = firebaseAuth,
            firestore = firestore
        )
    }
}

class FocusMateApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val remindersEnabled = runBlocking {
            container.userPreferencesRepository.observePreferences().first().focusRemindersEnabled
        }
        StudyReminderScheduler.syncReminderSchedule(this, remindersEnabled)
    }
}
