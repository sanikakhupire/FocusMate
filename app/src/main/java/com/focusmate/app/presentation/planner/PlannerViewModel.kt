package com.focusmate.app.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    DAILY_GOALS("Daily Goals"),
    SYLLABUS("Syllabus")
}

data class PlannerUiState(
    val selectedTab: PlannerTab = PlannerTab.DAILY_GOALS,
    val goals: List<StudyGoal> = emptyList(),
    val syllabusSubjects: List<SyllabusSubject> = emptyList(),
    val isAddGoalDialogVisible: Boolean = false
)

class PlannerViewModel(
    private val plannerRepository: PlannerRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(PlannerTab.DAILY_GOALS)
    private val isAddGoalDialogVisible = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            plannerRepository.ensureDefaultSyllabus()
        }
    }

    val uiState: StateFlow<PlannerUiState> = combine(
        selectedTab,
        plannerRepository.observeGoals(),
        plannerRepository.observeSyllabusSubjects(),
        isAddGoalDialogVisible
    ) { tab, goals, subjects, dialogVisible ->
        PlannerUiState(
            selectedTab = tab,
            goals = goals,
            syllabusSubjects = subjects,
            isAddGoalDialogVisible = dialogVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlannerUiState()
    )

    fun selectTab(tab: PlannerTab) {
        selectedTab.value = tab
    }

    fun showAddGoalDialog() {
        isAddGoalDialogVisible.value = true
    }

    fun dismissAddGoalDialog() {
        isAddGoalDialogVisible.value = false
    }

    fun addGoal(title: String, subject: String) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        val trimmedSubject = subject.trim().ifEmpty { "General" }
        isAddGoalDialogVisible.value = false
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
}
