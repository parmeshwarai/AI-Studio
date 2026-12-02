package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.ComingSoonMusicGenerationService
import com.example.ai.ComingSoonVideoGenerationService
import com.example.ai.FirebaseGeminiAiService
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.core.ThemePreferenceStore
import com.example.core.configureAppCheck
import com.example.data.AppRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicGeneratorScreen
import com.example.ui.screens.ProfileAndPlansScreen
import com.example.ui.screens.VideoGeneratorScreen
import com.example.ui.theme.AiStudioProTheme
import com.example.ui.theme.AppThemeMode
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_VIDEO = "video"
private const val ROUTE_MUSIC = "music"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_ADMIN = "admin"

private data class NavTabItem(
  val route: String,
  val label: String,
  val icon: ImageVector,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure App Check with launch intent BEFORE rendering Compose UI or initializing ViewModels.
    configureAppCheck(this, intent)
    enableEdgeToEdge()

    val themeStore = ThemePreferenceStore(applicationContext)

    setContent {
      val themeMode by themeStore.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.DARK)
      val scope = rememberCoroutineScope()

      AiStudioProTheme(themeMode = themeMode) {
        AppRoot(
          themeMode = themeMode,
          onThemeChange = { nextMode ->
            scope.launch { themeStore.setThemeMode(nextMode) }
          },
        )
      }
    }
  }
}

@Composable
private fun AppRoot(
  themeMode: AppThemeMode,
  onThemeChange: (AppThemeMode) -> Unit,
) {
  var showSplash by remember { mutableStateOf(true) }
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  LaunchedEffect(Unit) {
    kotlinx.coroutines.delay(750L)
    showSplash = false
  }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    val user = currentUser
    if (user == null) {
      AuthScreen(
        onAuthSuccess = {
          currentUser = Firebase.auth.currentUser
        },
      )
    } else {
      key(user.uid) {
        AuthenticatedStudioShell(
          firebaseUser = user,
          themeMode = themeMode,
          onThemeChange = onThemeChange,
        )
      }
    }

    AnimatedVisibility(
      visible = showSplash,
      exit = fadeOut(animationSpec = tween(350)),
    ) {
      BrandedSplashScreen()
    }
  }
}

@Composable
private fun BrandedSplashScreen() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF070B14)),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_launcher_art),
        contentDescription = "AI Studio Pro Splash Logo",
        modifier = Modifier
          .size(112.dp)
          .clip(RoundedCornerShape(28.dp)),
      )
      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = "AI Studio Pro",
        style = MaterialTheme.typography.displayLarge,
        color = Color(0xFFF1F5FB),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Multimodal Gemini Intelligence",
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFF2CE6FF),
      )
    }
  }
}

@Composable
private fun AuthenticatedStudioShell(
  firebaseUser: FirebaseUser,
  themeMode: AppThemeMode,
  onThemeChange: (AppThemeMode) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val studioViewModel: StudioViewModel = viewModel(
    key = firebaseUser.uid,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        val dbId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        StudioViewModel(
          repository = AppRepository(db),
          geminiService = FirebaseGeminiAiService(),
          videoService = ComingSoonVideoGenerationService(),
          musicService = ComingSoonMusicGenerationService(),
          currentUserId = firebaseUser.uid,
          currentUserEmail = firebaseUser.email.orEmpty(),
          currentUserEmailVerified = firebaseUser.isEmailVerified,
          currentUserName = firebaseUser.displayName ?: "Studio User",
          currentUserPhotoUrl = firebaseUser.photoUrl?.toString().orEmpty(),
        )
      }
    },
  )

  val userProfile by studioViewModel.userProfile.collectAsStateWithLifecycle()
  val appConfig by studioViewModel.appConfig.collectAsStateWithLifecycle()
  val isAdmin by studioViewModel.isAdmin.collectAsStateWithLifecycle()
  val chats by studioViewModel.chats.collectAsStateWithLifecycle()
  val activeChatId by studioViewModel.activeChatId.collectAsStateWithLifecycle()
  val activeMessages by studioViewModel.activeMessages.collectAsStateWithLifecycle()
  val chatStreamState by studioViewModel.chatStreamState.collectAsStateWithLifecycle()
  val selectedFeature by studioViewModel.selectedFeature.collectAsStateWithLifecycle()
  val selectedLanguage by studioViewModel.selectedLanguage.collectAsStateWithLifecycle()
  val selectedModel by studioViewModel.selectedModel.collectAsStateWithLifecycle()
  val pendingAttachment by studioViewModel.pendingAttachment.collectAsStateWithLifecycle()
  val videoResult by studioViewModel.videoResult.collectAsStateWithLifecycle()
  val musicResult by studioViewModel.musicResult.collectAsStateWithLifecycle()
  val toastMessage by studioViewModel.toastMessage.collectAsStateWithLifecycle()

  LaunchedEffect(toastMessage) {
    val msg = toastMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      studioViewModel.clearToast()
    }
  }

  val navTabs = buildList {
    add(NavTabItem(ROUTE_HOME, "Home", Icons.Filled.Home))
    add(NavTabItem(ROUTE_CHAT, "AI Chat", Icons.AutoMirrored.Filled.Chat))
    if (appConfig.videoComingSoonVisible) {
      add(NavTabItem(ROUTE_VIDEO, "Video", Icons.Filled.MovieCreation))
    }
    if (appConfig.musicComingSoonVisible) {
      add(NavTabItem(ROUTE_MUSIC, "Music", Icons.Filled.LibraryMusic))
    }
    add(NavTabItem(ROUTE_PROFILE, "Account", Icons.Filled.Person))
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

  val navigateTopLevel: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(ROUTE_HOME) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useNavRail && currentRoute != ROUTE_ADMIN) {
          NavigationBar {
            navTabs.forEach { tab ->
              NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { navigateTopLevel(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, maxLines = 1) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavRail && currentRoute != ROUTE_ADMIN) {
          NavigationRail {
            navTabs.forEach { tab ->
              NavigationRailItem(
                selected = currentRoute == tab.route,
                onClick = { navigateTopLevel(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = ROUTE_HOME,
          modifier = Modifier.weight(1f),
        ) {
          composable(ROUTE_HOME) {
            HomeScreen(
              userProfile = userProfile,
              appConfig = appConfig,
              selectedLanguage = selectedLanguage,
              recentChats = chats,
              onLanguageChange = studioViewModel::selectLanguage,
              onSearchSubmit = { prompt ->
                studioViewModel.startNewChat()
                studioViewModel.sendMessage(prompt)
                navigateTopLevel(ROUTE_CHAT)
              },
              onLaunchFeature = { feature ->
                studioViewModel.startNewChat(feature)
                navigateTopLevel(ROUTE_CHAT)
              },
              onOpenVideoStudio = { navigateTopLevel(ROUTE_VIDEO) },
              onOpenMusicStudio = { navigateTopLevel(ROUTE_MUSIC) },
              onOpenChatThread = { chat ->
                studioViewModel.openChat(chat)
                navigateTopLevel(ROUTE_CHAT)
              },
              onOpenProfile = { navigateTopLevel(ROUTE_PROFILE) },
            )
          }

          composable(ROUTE_CHAT) {
            ChatScreen(
              messages = activeMessages,
              chats = chats,
              activeChatId = activeChatId,
              streamState = chatStreamState,
              selectedFeature = selectedFeature,
              selectedLanguage = selectedLanguage,
              selectedModel = selectedModel,
              pendingAttachment = pendingAttachment,
              onSelectFeature = studioViewModel::selectFeature,
              onSelectLanguage = studioViewModel::selectLanguage,
              onSelectModel = studioViewModel::selectModel,
              onNewChat = { studioViewModel.startNewChat() },
              onOpenChat = studioViewModel::openChat,
              onDeleteChat = studioViewModel::deleteChat,
              onSendMessage = studioViewModel::sendMessage,
              onRegenerate = studioViewModel::regenerateLastResponse,
              onAttachImage = { uri -> studioViewModel.attachImageFromUri(uri, context.contentResolver) },
              onAttachPdf = { uri -> studioViewModel.attachPdfFromUri(uri, context.contentResolver) },
              onClearAttachment = studioViewModel::clearAttachment,
              onDismissError = studioViewModel::dismissError,
              onShowMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
              },
            )
          }

          composable(ROUTE_VIDEO) {
            VideoGeneratorScreen(
              appConfig = appConfig,
              comingSoonResult = videoResult,
              onSubmitPreset = studioViewModel::submitVideoPreset,
              onDismissResult = studioViewModel::dismissVideoResult,
            )
          }

          composable(ROUTE_MUSIC) {
            MusicGeneratorScreen(
              appConfig = appConfig,
              comingSoonResult = musicResult,
              onSubmitPreset = studioViewModel::submitMusicPreset,
              onDismissResult = studioViewModel::dismissMusicResult,
            )
          }

          composable(ROUTE_PROFILE) {
            ProfileAndPlansScreen(
              userProfile = userProfile,
              appConfig = appConfig,
              isAdmin = isAdmin,
              themeMode = themeMode,
              googlePhotoUrl = firebaseUser.photoUrl?.toString().orEmpty(),
              onThemeChange = onThemeChange,
              onSaveProfile = studioViewModel::updateProfile,
              onOpenAdminPanel = {
                if (isAdmin) navController.navigate(ROUTE_ADMIN)
              },
              onSignOut = {
                signOutUser(credentialManager, scope)
              },
            )
          }

          composable(ROUTE_ADMIN) {
            BackHandler { navController.popBackStack() }
            if (isAdmin) {
              val adminViewModel: AdminViewModel = viewModel(
                key = "admin_${firebaseUser.uid}",
                factory = viewModelFactory {
                  initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    AdminViewModel(AppRepository(db))
                  }
                },
              )
              val usersState by adminViewModel.usersState.collectAsStateWithLifecycle()
              val usageLogsState by adminViewModel.usageLogsState.collectAsStateWithLifecycle()
              val errorLogsState by adminViewModel.errorLogsState.collectAsStateWithLifecycle()
              val adminConfig by adminViewModel.appConfig.collectAsStateWithLifecycle()
              val statusMessage by adminViewModel.statusMessage.collectAsStateWithLifecycle()

              AdminDashboardScreen(
                usersState = usersState,
                usageLogsState = usageLogsState,
                errorLogsState = errorLogsState,
                appConfig = adminConfig,
                statusMessage = statusMessage,
                onToggleBan = adminViewModel::toggleBan,
                onChangeUserPlan = adminViewModel::updateUserPlan,
                onSaveAppConfig = adminViewModel::saveAppConfig,
                onClearStatus = adminViewModel::clearStatusMessage,
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
