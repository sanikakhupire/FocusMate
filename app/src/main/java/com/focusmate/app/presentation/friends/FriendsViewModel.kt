package com.focusmate.app.presentation.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.domain.model.AuthUser
import com.focusmate.app.domain.model.FriendProfile
import com.focusmate.app.domain.model.StudyRoom
import com.focusmate.app.domain.repository.AuthRepository
import com.focusmate.app.domain.repository.SocialRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FriendsTab(val label: String) {
    STUDY_ROOMS("Study Rooms"),
    FRIENDS("Friends")
}

data class FriendsUiState(
    val currentUser: AuthUser? = null,
    val selectedTab: FriendsTab = FriendsTab.STUDY_ROOMS,
    val studyRooms: List<StudyRoom> = emptyList(),
    val friends: List<FriendProfile> = emptyList(),
    val isCreateRoomDialogVisible: Boolean = false,
    val isAddFriendDialogVisible: Boolean = false,
    val actionError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class FriendsViewModel(
    authRepository: AuthRepository,
    private val socialRepository: SocialRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(FriendsTab.STUDY_ROOMS)
    private val isCreateRoomDialogVisible = MutableStateFlow(false)
    private val isAddFriendDialogVisible = MutableStateFlow(false)
    private val actionError = MutableStateFlow<String?>(null)

    private val authFlow = authRepository.observeAuthState()

    private val roomsFlow = authFlow.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else socialRepository.observeStudyRooms()
    }

    private val friendsFlow = authFlow.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else socialRepository.observeFriends()
    }

    val uiState: StateFlow<FriendsUiState> = combine(
        authFlow,
        selectedTab,
        roomsFlow,
        friendsFlow,
        combine(isCreateRoomDialogVisible, isAddFriendDialogVisible, actionError) { r, f, err ->
            Triple(r, f, err)
        }
    ) { user, tab, rooms, friends, dialogs ->
        FriendsUiState(
            currentUser = user,
            selectedTab = tab,
            studyRooms = rooms,
            friends = friends,
            isCreateRoomDialogVisible = dialogs.first,
            isAddFriendDialogVisible = dialogs.second,
            actionError = dialogs.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FriendsUiState()
    )

    fun selectTab(tab: FriendsTab) {
        selectedTab.value = tab
        actionError.value = null
    }

    fun showActionDialog() {
        actionError.value = null
        when (selectedTab.value) {
            FriendsTab.STUDY_ROOMS -> isCreateRoomDialogVisible.value = true
            FriendsTab.FRIENDS -> isAddFriendDialogVisible.value = true
        }
    }

    fun dismissDialogs() {
        isCreateRoomDialogVisible.value = false
        isAddFriendDialogVisible.value = false
        actionError.value = null
    }

    fun createStudyRoom(name: String, subject: String) {
        if (name.isBlank()) return
        isCreateRoomDialogVisible.value = false
        viewModelScope.launch {
            val result = socialRepository.createStudyRoom(name, subject)
            actionError.value = result.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleJoinRoom(room: StudyRoom) {
        viewModelScope.launch {
            val result = socialRepository.toggleJoinRoom(room.id, room.isJoined)
            actionError.value = result.exceptionOrNull()?.localizedMessage
        }
    }

    fun addFriend(email: String) {
        if (email.isBlank()) return
        viewModelScope.launch {
            val result = socialRepository.addFriendByEmail(email)
            if (result.isSuccess) {
                isAddFriendDialogVisible.value = false
                actionError.value = null
            } else {
                actionError.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }
}
