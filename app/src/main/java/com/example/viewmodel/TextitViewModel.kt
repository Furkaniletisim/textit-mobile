package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TextitRepository
import com.example.model.ActiveSnapView
import com.example.model.AppTab
import com.example.model.AvatarConfig
import com.example.model.AvatarMood
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Friendship
import com.example.model.PendingMedia
import com.example.model.SnapPayload
import com.example.model.StoryItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TextitViewModel(
    val uid: String,
    private val email: String,
    private val repository: TextitRepository
) : ViewModel() {

    val myProfileState: StateFlow<UiState<UserProfile?>> = repository.observeMyProfile(uid)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val usersState: StateFlow<List<UserProfile>> = repository.observeDiscoverableUsers(uid)
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendshipsState: StateFlow<List<Friendship>> = repository.observeFriendships(uid)
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val threadsState: StateFlow<List<ChatThread>> = repository.observeThreads(uid)
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val storiesState: StateFlow<List<StoryItem>> = repository.observeStories(uid)
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeTab = MutableStateFlow(AppTab.CHATS)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeThreadId = MutableStateFlow<String?>(null)
    val activeThreadId: StateFlow<String?> = _activeThreadId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeThreadId
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(uid, tid)
        }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _chatRoomOpen = MutableStateFlow(false)
    val chatRoomOpen: StateFlow<Boolean> = _chatRoomOpen.asStateFlow()

    private val _replyingTo = MutableStateFlow<ChatMessage?>(null)
    val replyingTo: StateFlow<ChatMessage?> = _replyingTo.asStateFlow()

    private val _pendingMedia = MutableStateFlow<PendingMedia?>(null)
    val pendingMedia: StateFlow<PendingMedia?> = _pendingMedia.asStateFlow()

    private val _activeSnapView = MutableStateFlow<ActiveSnapView?>(null)
    val activeSnapView: StateFlow<ActiveSnapView?> = _activeSnapView.asStateFlow()

    private val _activeStoryAuthorId = MutableStateFlow<String?>(null)
    val activeStoryAuthorId: StateFlow<String?> = _activeStoryAuthorId.asStateFlow()

    private val _showAvatarEditor = MutableStateFlow(false)
    val showAvatarEditor: StateFlow<Boolean> = _showAvatarEditor.asStateFlow()

    private val _showGroupModal = MutableStateFlow(false)
    val showGroupModal: StateFlow<Boolean> = _showGroupModal.asStateFlow()

    private val _editingGroupThread = MutableStateFlow<ChatThread?>(null)
    val editingGroupThread: StateFlow<ChatThread?> = _editingGroupThread.asStateFlow()

    private val _viewingUserId = MutableStateFlow<String?>(null)
    val viewingUserId: StateFlow<String?> = _viewingUserId.asStateFlow()

    private val _showChatInfo = MutableStateFlow(false)
    val showChatInfo: StateFlow<Boolean> = _showChatInfo.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _onboardingError = MutableStateFlow<String?>(null)
    val onboardingError: StateFlow<String?> = _onboardingError.asStateFlow()

    private val _turkishEnabled = MutableStateFlow(false)
    val turkishEnabled: StateFlow<Boolean> = _turkishEnabled.asStateFlow()

    fun toggleLanguage() {
        _turkishEnabled.value = !_turkishEnabled.value
        showToast(if (_turkishEnabled.value) "Dil: Türkçe" else "Language: English")
    }

    fun showToast(msg: String) {
        viewModelScope.launch {
            _toastMessage.value = msg
            delay(2600L)
            if (_toastMessage.value == msg) _toastMessage.value = null
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        if (tab != AppTab.CHATS) {
            _chatRoomOpen.value = false
            _showChatInfo.value = false
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun openThread(threadId: String) {
        _activeThreadId.value = threadId
        _chatRoomOpen.value = true
        _activeTab.value = AppTab.CHATS
        _replyingTo.value = null
        val thread = threadsState.value.firstOrNull { it.id == threadId }
        if (thread != null) {
            viewModelScope.launch { repository.clearUnread(thread) }
        }
    }

    fun closeChatRoom() {
        _chatRoomOpen.value = false
        _showChatInfo.value = false
        _replyingTo.value = null
    }

    fun toggleChatInfo(show: Boolean) {
        _showChatInfo.value = show
    }

    fun setReplyingTo(msg: ChatMessage?) {
        _replyingTo.value = msg
    }

    fun openAvatarEditor() { _showAvatarEditor.value = true }
    fun closeAvatarEditor() { _showAvatarEditor.value = false }

    fun openCreateGroupModal() {
        _editingGroupThread.value = null
        _showGroupModal.value = true
    }

    fun openEditGroupModal(thread: ChatThread) {
        _editingGroupThread.value = thread
        _showGroupModal.value = true
    }

    fun closeGroupModal() {
        _showGroupModal.value = false
        _editingGroupThread.value = null
    }

    fun openUserProfile(userId: String) {
        _viewingUserId.value = userId
    }

    fun closeUserProfile() {
        _viewingUserId.value = null
    }

    fun openStoryForUser(userId: String) {
        _activeStoryAuthorId.value = userId
    }

    fun closeStoryViewer() {
        _activeStoryAuthorId.value = null
    }

    fun capturePendingMedia(media: PendingMedia) {
        _pendingMedia.value = media
    }

    fun clearPendingMedia() {
        _pendingMedia.value = null
    }

    fun openSnap(message: ChatMessage, isReplay: Boolean) {
        _activeSnapView.value = ActiveSnapView(message = message, isReplay = isReplay)
    }

    fun closeActiveSnap() {
        val active = _activeSnapView.value
        _activeSnapView.value = null
        if (active != null) {
            viewModelScope.launch {
                repository.markSnapViewed(active.message, active.isReplay)
            }
        }
    }

    // --- Mutations ---

    fun completeOnboarding(nameRaw: String, usernameRaw: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _onboardingError.value = null
            repository.createProfile(nameRaw, usernameRaw, email)
                .onSuccess { showToast("Welcome to Textit, ${it.name}!") }
                .onFailure { _onboardingError.value = it.message ?: "Failed to create profile." }
            _isBusy.value = false
        }
    }

    fun updateProfile(name: String, bio: String) {
        viewModelScope.launch {
            repository.updateProfile(name, bio)
                .onSuccess { showToast("Profile saved") }
                .onFailure { showToast(it.message ?: "Could not save profile") }
        }
    }

    fun saveAvatar(config: AvatarConfig) {
        viewModelScope.launch {
            repository.saveAvatar(config)
                .onSuccess {
                    _showAvatarEditor.value = false
                    showToast("Avatar updated")
                }
                .onFailure { showToast(it.message ?: "Could not update avatar") }
        }
    }

    fun deleteActiveAccount(onDeleted: () -> Unit) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.deleteAccount(profile?.usernameLower.orEmpty())
                .onSuccess { onDeleted() }
                .onFailure { showToast(it.message ?: "Could not delete account") }
        }
    }

    fun sendFriendRequest(targetUserId: String) {
        viewModelScope.launch {
            repository.sendFriendRequest(targetUserId)
                .onSuccess { showToast("Friend request sent") }
                .onFailure { showToast(it.message ?: "Request failed") }
        }
    }

    fun sendFriendRequestByUsername(raw: String) {
        viewModelScope.launch {
            repository.sendFriendRequestByUsername(raw)
                .onSuccess { showToast("Request sent to $it") }
                .onFailure { showToast(it.message ?: "Could not add user") }
        }
    }

    fun acceptFriendRequest(otherUserId: String) {
        viewModelScope.launch {
            repository.acceptFriendRequest(otherUserId)
                .onSuccess { showToast("Friend added!") }
                .onFailure { showToast(it.message ?: "Could not accept request") }
        }
    }

    fun removeFriend(otherUserId: String) {
        viewModelScope.launch {
            repository.removeFriend(otherUserId)
                .onSuccess {
                    _viewingUserId.value = null
                    showToast("Removed friend")
                }
                .onFailure { showToast(it.message ?: "Could not remove friend") }
        }
    }

    fun startChatWithFriend(otherUser: UserProfile) {
        viewModelScope.launch {
            repository.ensureDirectThread(otherUser, threadsState.value)
                .onSuccess { tid ->
                    _viewingUserId.value = null
                    openThread(tid)
                }
                .onFailure { showToast(it.message ?: "Could not open chat") }
        }
    }

    fun saveGroup(title: String, emoji: String, memberIds: List<String>) {
        val existing = _editingGroupThread.value
        viewModelScope.launch {
            repository.saveGroup(existing, title, emoji, memberIds)
                .onSuccess { tid ->
                    closeGroupModal()
                    openThread(tid)
                    showToast(if (existing == null) "Group created!" else "Group updated")
                }
                .onFailure { showToast(it.message ?: "Could not save group") }
        }
    }

    fun sendTextMessage(thread: ChatThread, text: String) {
        val sender = (myProfileState.value as? UiState.Success)?.data ?: return
        val reply = _replyingTo.value
        _replyingTo.value = null
        viewModelScope.launch {
            repository.sendTextMessage(thread, sender, text, reply)
                .onFailure { showToast(it.message ?: "Message failed") }
        }
    }

    fun sendSticker(thread: ChatThread, mood: AvatarMood) {
        val sender = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendSticker(thread, sender, mood)
                .onFailure { showToast(it.message ?: "Sticker failed") }
        }
    }

    fun toggleSaveMessage(threadId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.toggleSaveMessage(threadId, message)
                .onFailure { showToast(it.message ?: "Could not update message") }
        }
    }

    fun toggleReaction(threadId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(threadId, message, emoji)
                .onFailure { showToast(it.message ?: "Could not react") }
        }
    }

    fun sendSnap(payload: SnapPayload, targetThreadIds: List<String>, postToStory: Boolean) {
        val sender = (myProfileState.value as? UiState.Success)?.data ?: return
        val targets = threadsState.value.filter { it.id in targetThreadIds }
        val acceptedFriends = friendshipsState.value
            .filter { it.status == "accepted" }
            .map { if (it.userA == uid) it.userB else it.userA }
        viewModelScope.launch {
            _isBusy.value = true
            repository.sendSnap(sender, payload, targets, postToStory, acceptedFriends)
                .onSuccess {
                    _pendingMedia.value = null
                    showToast(if (postToStory) "Snap & Story posted!" else "Snap sent!")
                    if (targets.size == 1) openThread(targets.first().id) else selectTab(AppTab.CHATS)
                }
                .onFailure { showToast(it.message ?: "Failed to send snap") }
            _isBusy.value = false
        }
    }

    fun markStoryViewed(story: StoryItem) {
        viewModelScope.launch {
            repository.markStoryViewed(story)
        }
    }

    fun replyToStory(authorId: String, caption: String, replyText: String) {
        val author = usersState.value.firstOrNull { it.id == authorId } ?: return
        val sender = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.ensureDirectThread(author, threadsState.value)
                .onSuccess { tid ->
                    val thread = threadsState.value.firstOrNull { it.id == tid }
                        ?: ChatThread(id = tid, memberIds = listOf(uid, authorId), title = author.name)
                    val formatted = if (caption.isNotBlank()) "Replied to story (\"${caption.take(40)}\"): $replyText" else "Replied to story: $replyText"
                    repository.sendTextMessage(thread, sender, formatted)
                    _activeStoryAuthorId.value = null
                    openThread(tid)
                }
                .onFailure { showToast(it.message ?: "Reply failed") }
        }
    }

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
