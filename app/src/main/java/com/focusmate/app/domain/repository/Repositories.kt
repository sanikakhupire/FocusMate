package com.focusmate.app.domain.repository

import com.focusmate.app.domain.model.AuthUser
import com.focusmate.app.domain.model.FocusSession
import com.focusmate.app.domain.model.FriendProfile
import com.focusmate.app.domain.model.MockTestResult
import com.focusmate.app.domain.model.RevisionItem
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.model.StudyRoom
import com.focusmate.app.domain.model.SyllabusSubject
import com.focusmate.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface FocusRepository {
    fun observeSessionsSince(startMillis: Long): Flow<List<FocusSession>>
    suspend fun recordSession(durationMinutes: Int, modeLabel: String)
}

interface PlannerRepository {
    fun observeGoals(): Flow<List<StudyGoal>>
    suspend fun addGoal(title: String, subject: String)
    suspend fun toggleGoal(id: Long, isCompleted: Boolean)
    suspend fun deleteGoal(id: Long)

    fun observeSyllabusSubjects(): Flow<List<SyllabusSubject>>
    suspend fun ensureDefaultSyllabus()
    suspend fun addSyllabusSubject(name: String, totalTopics: Int)
    suspend fun updateSyllabusCompletedTopics(id: Long, completedTopics: Int)
    suspend fun deleteSyllabusSubject(id: Long)

    fun observeRevisions(): Flow<List<RevisionItem>>
    suspend fun addRevision(topic: String, subject: String)
    suspend fun markRevisionReviewed(id: Long)
    suspend fun deleteRevision(id: Long)

    fun observeMockTests(): Flow<List<MockTestResult>>
    suspend fun addMockTest(title: String, score: Double, maxScore: Double)
    suspend fun deleteMockTest(id: Long)
}

interface UserPreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    fun setExamTarget(target: String)
    fun setDailyTargetMinutes(minutes: Int)
    fun setAppBlockerEnabled(enabled: Boolean)
    fun setStrictModeEnabled(enabled: Boolean)
    fun setFocusRemindersEnabled(enabled: Boolean)
    fun setBlockedPackages(packages: Set<String>)
}

interface AuthRepository {
    fun observeAuthState(): Flow<AuthUser?>
    suspend fun signIn(email: String, password: String): Result<AuthUser>
    suspend fun signUp(displayName: String, email: String, password: String, examTarget: String): Result<AuthUser>
    fun signOut()
}

interface SocialRepository {
    fun observeStudyRooms(): Flow<List<StudyRoom>>
    suspend fun createStudyRoom(name: String, subject: String): Result<Unit>
    suspend fun toggleJoinRoom(roomId: String, currentlyJoined: Boolean): Result<Unit>
    fun observeFriends(): Flow<List<FriendProfile>>
    suspend fun addFriendByEmail(email: String): Result<Unit>
}
