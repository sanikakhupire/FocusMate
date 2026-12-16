package com.focusmate.app.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.domain.model.MockTestResult
import com.focusmate.app.domain.model.RevisionItem
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.model.SyllabusSubject
import com.focusmate.app.domain.repository.PlannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlannerTab(val label: String) {
    DAILY_GOALS("Goals"),
    SYLLABUS("Syllabus"),
    REVISION("Revision"),
    MOCK_TESTS("Tests")
}

data class PlannerUiState(
    val selectedTab: PlannerTab = PlannerTab.DAILY_GOALS,
    val goals: List<StudyGoal> = emptyList(),
    val syllabusSubjects: List<SyllabusSubject> = emptyList(),
    val revisions: List<RevisionItem> = emptyList(),
    val mockTests: List<MockTestResult> = emptyList(),
    val activeDialogTab: PlannerTab? = null
)

class PlannerViewModel(
    private val plannerRepository: PlannerRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(PlannerTab.DAILY_GOALS)
    private val activeDialogTab = MutableStateFlow<PlannerTab?>(null)

    init {
        viewModelScope.launch {
            plannerRepository.ensureDefaultSyllabus()
        }
    }

    val uiState: StateFlow<PlannerUiState> = combine(
        selectedTab,
        plannerRepository.observeGoals(),
        plannerRepository.observeSyllabusSubjects(),
        plannerRepository.observeRevisions(),
        combine(plannerRepository.observeMockTests(), activeDialogTab) { tests, dialog ->
            tests to dialog
        }
    ) { tab, goals, subjects, revisions, (tests, dialogTab) ->
        PlannerUiState(
            selectedTab = tab,
            goals = goals,
            syllabusSubjects = subjects,
            revisions = revisions,
            mockTests = tests,
            activeDialogTab = dialogTab
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlannerUiState()
    )

    fun selectTab(tab: PlannerTab) {
        selectedTab.value = tab
    }

    fun showAddDialog() {
        activeDialogTab.value = selectedTab.value
    }

    fun dismissDialog() {
        activeDialogTab.value = null
    }

    fun addGoal(title: String, subject: String) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        val trimmedSubject = subject.trim().ifEmpty { "General" }
        activeDialogTab.value = null
        viewModelScope.launch {
            plannerRepository.addGoal(trimmedTitle, trimmedSubject)
        }
    }

    fun toggleGoal(goal: StudyGoal) {
        viewModelScope.launch {
            plannerRepository.toggleGoal(goal.id, !goal.isCompleted)
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            plannerRepository.deleteGoal(goalId)
        }
    }

    fun adjustSyllabusTopics(subject: SyllabusSubject, delta: Int) {
        val updated = (subject.completedTopics + delta).coerceIn(0, subject.totalTopics)
        if (updated == subject.completedTopics) return
        viewModelScope.launch {
            plannerRepository.updateSyllabusCompletedTopics(subject.id, updated)
        }
    }

    fun addSyllabusSubject(name: String, totalTopicsText: String) {
        val trimmedName = name.trim()
        val totalTopics = totalTopicsText.toIntOrNull()?.takeIf { it > 0 } ?: return
        if (trimmedName.isEmpty()) return
        activeDialogTab.value = null
        viewModelScope.launch {
            plannerRepository.addSyllabusSubject(trimmedName, totalTopics)
        }
    }

    fun deleteSyllabusSubject(id: Long) {
        viewModelScope.launch {
            plannerRepository.deleteSyllabusSubject(id)
        }
    }

    fun addRevision(topic: String, subject: String) {
        val trimmedTopic = topic.trim()
        if (trimmedTopic.isEmpty()) return
        val trimmedSubject = subject.trim().ifEmpty { "General" }
        activeDialogTab.value = null
        viewModelScope.launch {
            plannerRepository.addRevision(trimmedTopic, trimmedSubject)
        }
    }

    fun markRevisionReviewed(id: Long) {
        viewModelScope.launch {
            plannerRepository.markRevisionReviewed(id)
        }
    }

    fun deleteRevision(id: Long) {
        viewModelScope.launch {
            plannerRepository.deleteRevision(id)
        }
    }

    fun addMockTest(title: String, scoreText: String, maxScoreText: String) {
        val trimmedTitle = title.trim()
        val score = scoreText.toDoubleOrNull() ?: return
        val maxScore = maxScoreText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return
        if (trimmedTitle.isEmpty()) return
        activeDialogTab.value = null
        viewModelScope.launch {
            plannerRepository.addMockTest(trimmedTitle, score, maxScore)
        }
    }

    fun deleteMockTest(id: Long) {
        viewModelScope.launch {
            plannerRepository.deleteMockTest(id)
        }
    }
}
