package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.TextitRepository
import com.example.data.signOutFromGoogle
import com.example.model.AppTab
import com.example.model.UiState
import com.example.model.friendshipBetween
import com.example.ui.components.TextitBottomNav
import com.example.ui.components.ToastBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AvatarBuilderScreen
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.ChatInfoOverlay
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GroupModal
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SnapEditorScreen
import com.example.ui.screens.SnapViewerOverlay
import com.example.ui.screens.StoriesScreen
import com.example.ui.screens.StoryViewerOverlay
import com.example.ui.screens.UserProfileModal
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapCrimson
import com.example.ui.theme.TextitTheme
import com.example.viewmodel.TextitViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TextitTheme {
                TextitRoot()
            }
        }
    }
}

@Composable
private fun TextitRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedTextitApp(
                uid = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedTextitApp(
    uid: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: TextitViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                TextitViewModel(
                    uid = uid,
                    email = email,
                    repository = TextitRepository(context.applicationContext)
                )
            }
        }
    )

    val profileState by vm.myProfileState.collectAsStateWithLifecycle()
    val users by vm.usersState.collectAsStateWithLifecycle()
    val friendships by vm.friendshipsState.collectAsStateWithLifecycle()
    val threads by vm.threadsState.collectAsStateWithLifecycle()
    val stories by vm.storiesState.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val activeThreadId by vm.activeThreadId.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val chatRoomOpen by vm.chatRoomOpen.collectAsStateWithLifecycle()
    val replyingTo by vm.replyingTo.collectAsStateWithLifecycle()
    val pendingMedia by vm.pendingMedia.collectAsStateWithLifecycle()
    val activeSnapView by vm.activeSnapView.collectAsStateWithLifecycle()
    val activeStoryAuthorId by vm.activeStoryAuthorId.collectAsStateWithLifecycle()
    val showAvatarEditor by vm.showAvatarEditor.collectAsStateWithLifecycle()
    val showGroupModal by vm.showGroupModal.collectAsStateWithLifecycle()
    val editingGroupThread by vm.editingGroupThread.collectAsStateWithLifecycle()
    val viewingUserId by vm.viewingUserId.collectAsStateWithLifecycle()
    val showChatInfo by vm.showChatInfo.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val onboardingError by vm.onboardingError.collectAsStateWithLifecycle()
    val turkish by vm.turkishEnabled.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOutFromGoogle(credentialManager = credentialManager, scope = scope)
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MatteBlack),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CyberBlue)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MatteBlack)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(state.message, color = SnapCrimson)
            }
        }
        is UiState.Success -> {
            val currentUser = state.data
            if (currentUser == null) {
                OnboardingScreen(
                    defaultName = displayName,
                    defaultEmail = email,
                    isBusy = isBusy,
                    errorMessage = onboardingError,
                    onCreateProfile = vm::completeOnboarding,
                    onSignOut = performSignOut
                )
            } else {
                val activeThread = remember(threads, activeThreadId) {
                    threads.firstOrNull { it.id == activeThreadId }
                }
                val activeFriendship = remember(activeThread, friendships, currentUser.id) {
                    if (activeThread != null && !activeThread.group) {
                        val oid = activeThread.memberIds.firstOrNull { it != currentUser.id }
                        oid?.let { friendshipBetween(currentUser.id, it, friendships) }
                    } else null
                }
                val acceptedFriends = remember(friendships, users, currentUser.id) {
                    friendships.filter { it.status == "accepted" }
                        .mapNotNull { f ->
                            val oid = if (f.userA == currentUser.id) f.userB else f.userA
                            users.firstOrNull { it.id == oid }
                        }
                }
                val unreadChats = remember(threads, currentUser.id) {
                    threads.sumOf { it.unreadByUser[currentUser.id] ?: 0L }
                }
                val pendingRequests = remember(friendships, currentUser.id) {
                    friendships.count { it.status == "pending" && it.requestedBy != currentUser.id }
                }
                val myStoriesCount = remember(stories, currentUser.id) {
                    stories.count { it.userId == currentUser.id }
                }

                val hideBottomBar = showAvatarEditor ||
                    (activeTab == AppTab.CHATS && chatRoomOpen) ||
                    (activeTab == AppTab.CAMERA && pendingMedia != null)

                Box(modifier = Modifier.fillMaxSize().background(MatteBlack)) {
                    Scaffold(
                        containerColor = MatteBlack,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!hideBottomBar) {
                                TextitBottomNav(
                                    activeTab = activeTab,
                                    unreadChats = unreadChats,
                                    pendingRequests = pendingRequests,
                                    turkish = turkish,
                                    onSelectTab = vm::selectTab
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .statusBarsPadding()
                        ) {
                            when {
                                showAvatarEditor -> {
                                    AvatarBuilderScreen(
                                        initialConfig = currentUser.avatar,
                                        onSave = vm::saveAvatar,
                                        onBack = vm::closeAvatarEditor
                                    )
                                }
                                activeTab == AppTab.CAMERA && pendingMedia != null -> {
                                    SnapEditorScreen(
                                        media = pendingMedia!!,
                                        threads = threads,
                                        isSending = isBusy,
                                        onDiscard = vm::clearPendingMedia,
                                        onSend = vm::sendSnap
                                    )
                                }
                                activeTab == AppTab.CAMERA -> {
                                    CameraScreen(onCaptured = vm::capturePendingMedia)
                                }
                                activeTab == AppTab.CHATS && chatRoomOpen && activeThread != null -> {
                                    ChatRoomScreen(
                                        thread = activeThread,
                                        messages = activeMessages,
                                        users = users,
                                        currentUser = currentUser,
                                        streakCount = activeFriendship?.streakCount ?: 0L,
                                        streakExpiringSoon = activeFriendship?.streakExpiringSoon ?: false,
                                        replyingTo = replyingTo,
                                        onBack = vm::closeChatRoom,
                                        onToggleInfo = { vm.toggleChatInfo(true) },
                                        onViewProfile = vm::openUserProfile,
                                        onSendMessage = { vm.sendTextMessage(activeThread, it) },
                                        onSendSticker = { vm.sendSticker(activeThread, it) },
                                        onToggleSave = { vm.toggleSaveMessage(activeThread.id, it) },
                                        onSetReply = vm::setReplyingTo,
                                        onToggleReaction = { m, e -> vm.toggleReaction(activeThread.id, m, e) },
                                        onOpenSnap = vm::openSnap,
                                        onOpenCamera = { vm.selectTab(AppTab.CAMERA) }
                                    )
                                }
                                activeTab == AppTab.CHATS -> {
                                    ChatsScreen(
                                        currentUser = currentUser,
                                        users = users,
                                        friendships = friendships,
                                        threads = threads,
                                        stories = stories,
                                        searchQuery = searchQuery,
                                        turkish = turkish,
                                        onSearchChange = vm::setSearchQuery,
                                        onSelectThread = vm::openThread,
                                        onOpenStory = vm::openStoryForUser,
                                        onCreateGroup = vm::openCreateGroupModal,
                                        onQuickSnap = { vm.selectTab(AppTab.CAMERA) },
                                        onGoToFriends = { vm.selectTab(AppTab.FRIENDS) },
                                        onOpenProfile = { vm.selectTab(AppTab.PROFILE) }
                                    )
                                }
                                activeTab == AppTab.STORIES -> {
                                    StoriesScreen(
                                        currentUser = currentUser,
                                        users = users,
                                        stories = stories,
                                        turkish = turkish,
                                        onOpenStory = vm::openStoryForUser,
                                        onAddStory = { vm.selectTab(AppTab.CAMERA) }
                                    )
                                }
                                activeTab == AppTab.FRIENDS -> {
                                    FriendsScreen(
                                        currentUser = currentUser,
                                        users = users,
                                        friendships = friendships,
                                        turkish = turkish,
                                        onAddByUsername = vm::sendFriendRequestByUsername,
                                        onAcceptRequest = vm::acceptFriendRequest,
                                        onSendRequest = vm::sendFriendRequest,
                                        onStartChat = vm::startChatWithFriend,
                                        onViewProfile = vm::openUserProfile,
                                        onCreateGroup = vm::openCreateGroupModal
                                    )
                                }
                                activeTab == AppTab.PROFILE -> {
                                    ProfileScreen(
                                        currentUser = currentUser,
                                        friendsCount = acceptedFriends.size,
                                        storiesCount = myStoriesCount,
                                        turkish = turkish,
                                        onEditProfile = vm::updateProfile,
                                        onOpenAvatarBuilder = vm::openAvatarEditor,
                                        onToggleLanguage = vm::toggleLanguage,
                                        onSignOut = performSignOut,
                                        onDeleteAccount = { vm.deleteActiveAccount(performSignOut) }
                                    )
                                }
                            }
                        }
                    }

                    // Overlays & Modals
                    activeSnapView?.let { snapView ->
                        val sender = users.firstOrNull { it.id == snapView.message.senderId }
                        SnapViewerOverlay(
                            message = snapView.message,
                            sender = sender,
                            isReplay = snapView.isReplay,
                            onClose = vm::closeActiveSnap
                        )
                    }

                    activeStoryAuthorId?.let { authorId ->
                        val author = if (authorId == currentUser.id) currentUser else users.firstOrNull { it.id == authorId }
                        val authorStories = stories.filter { it.userId == authorId }.sortedBy { it.timestamp }
                        if (author != null && authorStories.isNotEmpty()) {
                            StoryViewerOverlay(
                                author = author,
                                stories = authorStories,
                                isMe = author.id == currentUser.id,
                                onMarkViewed = vm::markStoryViewed,
                                onReply = vm::replyToStory,
                                onClose = vm::closeStoryViewer
                            )
                        }
                    }

                    if (showChatInfo && activeThread != null) {
                        ChatInfoOverlay(
                            thread = activeThread,
                            messages = activeMessages,
                            users = users,
                            currentUser = currentUser,
                            onClose = { vm.toggleChatInfo(false) },
                            onManageGroup = { t ->
                                vm.toggleChatInfo(false)
                                vm.openEditGroupModal(t)
                            },
                            onViewProfile = { id ->
                                vm.toggleChatInfo(false)
                                vm.openUserProfile(id)
                            }
                        )
                    }

                    if (showGroupModal) {
                        GroupModal(
                            existingThread = editingGroupThread,
                            friends = acceptedFriends,
                            currentUserId = currentUser.id,
                            onClose = vm::closeGroupModal,
                            onSave = vm::saveGroup
                        )
                    }

                    viewingUserId?.let { targetId ->
                        val target = users.firstOrNull { it.id == targetId }
                        if (target != null) {
                            UserProfileModal(
                                user = target,
                                currentUserId = currentUser.id,
                                friendship = friendshipBetween(currentUser.id, target.id, friendships),
                                onClose = vm::closeUserProfile,
                                onMessage = vm::startChatWithFriend,
                                onSnap = {
                                    vm.closeUserProfile()
                                    vm.selectTab(AppTab.CAMERA)
                                },
                                onSendRequest = vm::sendFriendRequest,
                                onAcceptRequest = vm::acceptFriendRequest,
                                onRemoveFriend = vm::removeFriend
                            )
                        }
                    }

                    ToastBanner(
                        message = toastMessage,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = 12.dp)
                    )
                }
            }
        }
    }
}
