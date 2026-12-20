package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppCustomization
import com.example.data.AppSection
import com.example.data.MoFatRepository
import com.example.data.UiState
import com.example.ui.components.AdaptiveContentFrame
import com.example.ui.components.AdaptiveNavigationRail
import com.example.ui.components.AppWindowSize
import com.example.ui.components.RomanticAnimatedBackground
import com.example.ui.components.attemptAutoSignIn
import com.example.ui.components.performSignOut
import com.example.ui.components.resolveWindowSize
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CreatorProfileScreen
import com.example.ui.screens.DailyTasksScreen
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.FileStudioScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImportantMomentsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.LoveChatScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NearestMosqueScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PhotoAlbumScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.MoFatTheme
import com.example.ui.viewmodel.AiChatViewModel
import com.example.ui.viewmodel.MoFatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MoFatRootApp()
            }
        }
    }
}

@Composable
private fun MoFatRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Google sign-in once on startup when returning
    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {}
            )
        }
    }

    val user = currentUser
    if (user == null) {
        // Show the romantic animated Login screen immediately with Google Sign-In link button
        MoFatTheme(themePreset = "VELVET_ROSE") {
            RomanticAnimatedBackground(animationMode = "ALL") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    LoginScreen(
                        isGoogleSignedIn = false,
                        customization = AppCustomization(),
                        existingProfile = null,
                        onGoogleSignInSuccess = { currentUser = Firebase.auth.currentUser },
                        onLoginSubmit = { _, _, _, onErr -> onErr("يرجى ربط حساب Google أولاً بالأسفل.") },
                        onRegisterSubmit = { _, _, _, _, _, _, _, _, onErr -> onErr("يرجى ربط حساب Google أولاً بالأسفل.") },
                        onRecoverSubmit = { _, _, onRes -> onRes(false, "يرجى ربط حساب Google أولاً.") }
                    )
                }
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            val repository = remember(context) { MoFatRepository(context) }
            val vm: MoFatViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        MoFatViewModel(
                            repository = repository,
                            currentUserId = uid,
                            appContext = context.applicationContext
                        )
                    }
                }
            )
            val aiVm: AiChatViewModel = viewModel(key = "ai_$uid")
            AuthenticatedAppContent(
                viewModel = vm,
                aiViewModel = aiVm,
                onSignOut = {
                    performSignOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    viewModel: MoFatViewModel,
    aiViewModel: AiChatViewModel,
    onSignOut: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isWorldOpened by viewModel.isWorldOpened.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()

    val albumState by viewModel.albumPhotos.collectAsStateWithLifecycle()
    val notesState by viewModel.notes.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memories.collectAsStateWithLifecycle()
    val momentsState by viewModel.moments.collectAsStateWithLifecycle()
    val eventsState by viewModel.events.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasks.collectAsStateWithLifecycle()
    val diaryState by viewModel.diary.collectAsStateWithLifecycle()
    val chatCodesState by viewModel.chatCodes.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessages.collectAsStateWithLifecycle()
    val activeChatRoomId by viewModel.activeChatRoomId.collectAsStateWithLifecycle()
    val activeChatTitle by viewModel.activeChatTitle.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.quranBookmarks.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf<AppSection?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    MoFatTheme(themePreset = customization.themePreset) {
        RomanticAnimatedBackground(animationMode = customization.animationMode) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!isWorldOpened) {
                        LoginScreen(
                            isGoogleSignedIn = true,
                            customization = customization,
                            existingProfile = userProfile,
                            onGoogleSignInSuccess = {},
                            onLoginSubmit = { id, p, rem, onErr ->
                                viewModel.loginWithAppCredentials(id, p, rem, onErr)
                            },
                            onRegisterSubmit = { u, name, email, phone, p, q, a, rem, onErr ->
                                viewModel.registerAppAccount(u, name, email, phone, p, q, a, rem, onErr)
                            },
                            onRecoverSubmit = { ans, newP, onRes ->
                                viewModel.recoverPassword(ans, newP, onRes)
                            }
                        )
                    } else {
                        val unreadNotifs = (notificationsState as? UiState.Success)?.data?.count { !it.isRead } ?: 0
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val windowSize = resolveWindowSize(maxWidth)
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (windowSize == AppWindowSize.EXPANDED) {
                                    AdaptiveNavigationRail(
                                        customization = customization,
                                        activeSection = activeSection,
                                        unreadNotificationsCount = unreadNotifs,
                                        onSelectHome = { activeSection = null },
                                        onSelectSection = { activeSection = it },
                                        onSignOut = onSignOut
                                    )
                                }
                                Crossfade(
                                    targetState = activeSection,
                                    label = "section_nav",
                                    modifier = Modifier.weight(1f)
                                ) { sec ->
                                    when (sec) {
                                        null -> {
                                            val tasksList = (tasksState as? UiState.Success)?.data.orEmpty()
                                            HomeDashboardScreen(
                                                customization = customization,
                                                isAdminUnlocked = isAdminUnlocked,
                                                notesCount = (notesState as? UiState.Success)?.data?.size ?: 0,
                                                memoriesCount = (memoriesState as? UiState.Success)?.data?.size ?: 0,
                                                tasksDoneCount = tasksList.count { it.completed },
                                                tasksTotalCount = tasksList.size,
                                                albumCount = (albumState as? UiState.Success)?.data?.size ?: 0,
                                                unreadNotificationsCount = unreadNotifs,
                                                onSelectSection = { activeSection = it },
                                                onSignOut = onSignOut
                                            )
                                        }
                                        AppSection.ALBUM -> AdaptiveContentFrame(windowSize, 1120.dp) {
                                            PhotoAlbumScreen(
                                                title = customization.titleFor(sec),
                                                photosState = albumState,
                                                onAddPhoto = viewModel::addAlbumPhoto,
                                                onDeletePhoto = viewModel::deleteAlbumPhoto,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.NOTES -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            NotesScreen(
                                                title = customization.titleFor(sec),
                                                notesState = notesState,
                                                onSaveNote = viewModel::saveNote,
                                                onTogglePin = viewModel::toggleNotePin,
                                                onDeleteNote = viewModel::deleteNote,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.LOVE_CHAT -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            LoveChatScreen(
                                                title = customization.titleFor(sec),
                                                currentUserId = viewModel.currentUserId,
                                                activeRoomId = activeChatRoomId,
                                                activeRoomTitle = activeChatTitle,
                                                savedCodesState = chatCodesState,
                                                messagesState = chatMessagesState,
                                                onJoinByCode = viewModel::joinChatByCode,
                                                onOpenSavedRoom = viewModel::openSavedChatRoom,
                                                onCloseRoom = viewModel::closeChatRoom,
                                                onSendMessage = viewModel::sendChatMessage,
                                                onDeleteMessage = viewModel::deleteChatMessage,
                                                onDeleteSavedCode = viewModel::deleteSavedChatCode,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.MEMORIES -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            MemoriesScreen(
                                                title = customization.titleFor(sec),
                                                memoriesState = memoriesState,
                                                onAddMemory = viewModel::addMemory,
                                                onDeleteMemory = viewModel::deleteMemory,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.MOMENTS -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            ImportantMomentsScreen(
                                                title = customization.titleFor(sec),
                                                momentsState = momentsState,
                                                onAddMoment = viewModel::addMoment,
                                                onDeleteMoment = viewModel::deleteMoment,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.CALENDAR -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            CalendarScreen(
                                                title = customization.titleFor(sec),
                                                eventsState = eventsState,
                                                onAddEvent = viewModel::addEvent,
                                                onDeleteEvent = viewModel::deleteEvent,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.TASKS -> AdaptiveContentFrame(windowSize, 900.dp) {
                                            DailyTasksScreen(
                                                title = customization.titleFor(sec),
                                                tasksState = tasksState,
                                                onAddTask = viewModel::addTask,
                                                onToggleTask = viewModel::toggleTask,
                                                onDeleteTask = viewModel::deleteTask,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.DIARY -> AdaptiveContentFrame(windowSize, 900.dp) {
                                            DiaryScreen(
                                                title = customization.titleFor(sec),
                                                diaryState = diaryState,
                                                onSaveDiary = viewModel::saveDiary,
                                                onDeleteDiary = viewModel::deleteDiary,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.PHOTO_EDITOR -> AdaptiveContentFrame(windowSize, 1120.dp) {
                                            PhotoEditorScreen(
                                                title = customization.titleFor(sec),
                                                onSaveToAlbum = viewModel::addAlbumPhoto,
                                                onToast = viewModel::emitToast,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.FILE_STUDIO -> AdaptiveContentFrame(windowSize, 1080.dp) {
                                            FileStudioScreen(
                                                title = customization.titleFor(sec),
                                                onToast = viewModel::emitToast,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.QIBLA -> AdaptiveContentFrame(windowSize, 760.dp) {
                                            QiblaScreen(
                                                title = customization.titleFor(sec),
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.NEAREST_MOSQUE -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            NearestMosqueScreen(
                                                title = customization.titleFor(sec),
                                                onToast = viewModel::emitToast,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.QURAN -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            QuranScreen(
                                                title = customization.titleFor(sec),
                                                bookmarksState = bookmarksState,
                                                onAddBookmark = viewModel::addQuranBookmark,
                                                onDeleteBookmark = viewModel::deleteQuranBookmark,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.MUSIC -> AdaptiveContentFrame(windowSize, 960.dp) {
                                            MusicScreen(
                                                title = customization.titleFor(sec),
                                                onToast = viewModel::emitToast,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.AI_CHAT -> AdaptiveContentFrame(windowSize, 980.dp) {
                                            AiChatScreen(
                                                title = customization.titleFor(sec),
                                                viewModel = aiViewModel,
                                                onToast = viewModel::emitToast,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.NOTIFICATIONS -> AdaptiveContentFrame(windowSize, 920.dp) {
                                            NotificationsScreen(
                                                title = customization.titleFor(sec),
                                                notificationsState = notificationsState,
                                                onAddReminder = viewModel::addCustomReminder,
                                                onMarkRead = viewModel::markNotificationRead,
                                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                                onDelete = viewModel::deleteNotification,
                                                onClearAll = viewModel::clearAllNotifications,
                                                onOpenSection = { activeSection = it },
                                                onToast = viewModel::emitToast,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.CREATOR -> AdaptiveContentFrame(windowSize, 920.dp) {
                                            CreatorProfileScreen(
                                                title = customization.titleFor(sec),
                                                onBack = { activeSection = null }
                                            )
                                        }
                                        AppSection.ADMIN -> AdaptiveContentFrame(windowSize, 920.dp) {
                                            AdminPanelScreen(
                                                isUnlocked = isAdminUnlocked,
                                                customization = customization,
                                                onUnlock = viewModel::unlockAdmin,
                                                onLock = viewModel::lockAdmin,
                                                onSaveCustomization = viewModel::saveCustomization,
                                                onBack = { activeSection = null }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
