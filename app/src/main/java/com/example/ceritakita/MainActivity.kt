@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("DEPRECATION")

package com.example.ceritakita


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.ceritakita.ui.theme.AppThemeMode
import com.example.ceritakita.ui.theme.CeritaKitaTheme
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.delay
import androidx.compose.foundation.clickable
import coil.compose.AsyncImage
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import com.example.ceritakita.utils.SecureLog

class MainActivity : ComponentActivity() {

    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        SecureLog.d("MainActivity", "SecureLog is WORKING!")
        SecureLog.i("MainActivity", "App started successfully")
        SecureLog.w("MainActivity", "This is a warning test")
        SecureLog.count("MainActivity", "test items", 5)
        SecureLog.sensitive("MainActivity", "initialization", true)

        auth = FirebaseAuth.getInstance()
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        enableEdgeToEdge()
        setContent {
            val preferences = remember {
                getSharedPreferences("ceritakita_prefs", Context.MODE_PRIVATE)
            }
            var themeMode by remember {
                mutableStateOf(
                    AppThemeMode.fromPreference(preferences.getString("app_theme_mode", null))
                )
            }

            val isDarkTheme = themeMode.isDark(isSystemInDarkTheme())
            CeritaKitaTheme(darkTheme = isDarkTheme) {
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
                AppNavigation(
                    googleSignInClient = googleSignInClient,
                    auth = auth,
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        preferences.edit()
                            .putString("app_theme_mode", mode.preferenceValue)
                            .apply()
                    }
                )
            }
        }
    }
}

sealed class BottomNavItem(val label: String, val icon: ImageVector) {
    data object Home : BottomNavItem("Home", Icons.Default.Home)
    data object Submit : BottomNavItem("Submit", Icons.Default.Create)
    data object AIComic : BottomNavItem("AI Comic", Icons.Default.Draw)
    data object Dashboard : BottomNavItem("Dashboard", Icons.Default.BarChart)
}

@Composable
fun AppNavigation(
    googleSignInClient: GoogleSignInClient,
    auth: FirebaseAuth,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current  //  ADD THIS
    var currentScreen by remember { mutableStateOf("splash") }
    var authChecked by remember { mutableStateOf(false) }

    //  ADD: Check if onboarding completed
    var onboardingCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("ceritakita_prefs", Context.MODE_PRIVATE)
        onboardingCompleted = prefs.getBoolean("onboarding_completed", false)
    }

    // Splash screen logic
    if (currentScreen == "splash" && !authChecked) {
        SplashScreen {
            val user = auth.currentUser
            if (user != null && !user.isAnonymous) {
                //  CHANGED: Check if should show onboarding
                currentScreen = if (onboardingCompleted) "main" else "onboarding"
            } else {
                if (user?.isAnonymous == true) {
                    auth.signOut()
                }
                currentScreen = "auth"
            }
            authChecked = true
        }
        return
    }

    when (currentScreen) {
        "auth" -> AuthenticationScreen(
            googleSignInClient = googleSignInClient,
            onAuthSuccess = {
                //  CHANGED: Check onboarding on first login
                currentScreen = if (onboardingCompleted) "main" else "onboarding"
            }
        )

        //  ADD THIS NEW CASE
        "onboarding" -> OnboardingScreen(
            onComplete = {
                onboardingCompleted = true
                currentScreen = "main"
            }
        )

        "main" -> MainAppScreen(
            onNavigate = { currentScreen = it },
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onLogout = {
                auth.signOut()
                googleSignInClient.signOut()
                currentScreen = "auth"
                authChecked = false
            }
        )

        else -> SplashScreen {
            val user = auth.currentUser
            if (user != null && !user.isAnonymous) {
                currentScreen = "main"
            } else {
                if (user?.isAnonymous == true) {
                    auth.signOut()
                }
                currentScreen = "auth"
            }
            authChecked = true
        }
    }
}


@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(3000)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(400.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.cerita_kita_logo),
                contentDescription = "Splash Logo",
                modifier = Modifier.size(300.dp)
            )
        }
    }
}

@Composable
fun AuthenticationScreen(
    googleSignInClient: GoogleSignInClient,
    onAuthSuccess: () -> Unit
) {
    var showLogin by remember { mutableStateOf(true) }

    if (showLogin) {
        LoginScreen(
            onLoginSuccess = onAuthSuccess,
            onSwitchToRegister = { showLogin = false },
            googleSignInClient = googleSignInClient
        )
    } else {
        RegisterScreen(
            onRegisterSuccess = onAuthSuccess,
            onSwitchToLogin = { showLogin = true },
            googleSignInClient = googleSignInClient
        )
    }
}

@Composable
fun MainAppScreen(
    onNavigate: (String) -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onLogout: () -> Unit
) {
    var selectedScreen by remember { mutableStateOf<BottomNavItem>(BottomNavItem.Home) }
    var searchQuery by remember { mutableStateOf("") }
    val items = remember { mutableStateListOf<FolkloreItem>() }
    var selectedStory by remember { mutableStateOf<FolkloreItem?>(null) }
    // Quiz navigation states
    var showQuizDashboard by remember { mutableStateOf(false) }
    var selectedQuizTopic by remember { mutableStateOf<QuizTopic?>(null) }
    // Settings & Profile navigation states
    var showSettings by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showSecurity by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    //comic ai

    //var showComicBrowser by remember { mutableStateOf(false) }
    var showComicCreation by remember { mutableStateOf(false) }
    var selectedComicId by remember { mutableStateOf<String?>(null) }
    var showAuthForUpgrade by remember { mutableStateOf(false) }
    var showLoginInUpgrade by remember { mutableStateOf(false) }  // ← ADD THIS

    //  ADD THESE 3 NEW STATES
    var showUserGuide by remember { mutableStateOf(false) }
    var selectedTutorialId by remember { mutableStateOf<String?>(null) }
    var showOnboarding by remember { mutableStateOf(false) }

    val db = Firebase.firestore

//  FIX: Use DisposableEffect instead of LaunchedEffect
    DisposableEffect(Unit) {
        //  FIX: Store the listener registration so we can remove it later
        val listenerRegistration = db.collection("stories")
            .addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener

                items.clear()
                for (doc in snapshot.documents) {
                    val item = FolkloreItem(
                        title = doc.getString("title") ?: "",
                        description = doc.getString("description") ?: "",
                        narration = doc.getString("narration") ?: "",
                        type = doc.getString("type") ?: "Text",
                        region = doc.getString("region"),
                        language = doc.getString("language"),
                        tags = (doc.get("tags") as? List<String>) ?: emptyList(),
                        createdBy = doc.getString("createdBy") ?: "",
                        timestamp = doc.getLong("timestamp"),
                        imageUrl = doc.getString("imageUrl"),
                        mediaUrl = doc.getString("mediaUrl")
                    )
                    items.add(item)
                }
            }

        //  FIX: Clean up when composable is disposed
        onDispose {
            listenerRegistration.remove()

        }

    }
    //priority
    if (showAuthForUpgrade) {
        val context = LocalContext.current
        val googleSignInClient = remember {
            GoogleSignIn.getClient(
                context,
                GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(context.getString(R.string.default_web_client_id))
                    .requestEmail()
                    .build()
            )
        }

        LaunchedEffect(Unit) {
            FirebaseAuth.getInstance().signOut()
        }

        //  FIXED: Show Login or Register based on state
        if (showLoginInUpgrade) {
            // Show LoginScreen
            LoginScreen(
                onLoginSuccess = {
                    showAuthForUpgrade = false
                    showLoginInUpgrade = false
                },
                onSwitchToRegister = {
                    showLoginInUpgrade = false  // Switch to RegisterScreen
                },
                googleSignInClient = googleSignInClient
            )
        } else {
            // Show RegisterScreen
            RegisterScreen(
                onRegisterSuccess = {
                    showAuthForUpgrade = false
                    showLoginInUpgrade = false
                },
                onSwitchToLogin = {
                    showLoginInUpgrade = true  //  FIXED: Switch to LoginScreen instead of closing
                },
                googleSignInClient = googleSignInClient
            )
        }
        return
    }

// Show Comic Creation Screen
    if (showComicCreation) {
        ComicCreationScreen(
            onBack = { showComicCreation = false },
            onComicCreated = { comicId ->
                showComicCreation = false
                selectedComicId = comicId
            }
        )
        return
    }

// Show Comic Viewer (flipbook)
    if (selectedComicId != null) {
        ComicViewerScreen(
            comicId = selectedComicId!!,
            onBack = {
                selectedComicId = null
                //showComicBrowser = true
            }
        )
        return
    }

    // Show Quiz Dashboard
    if (showQuizDashboard && selectedQuizTopic == null) {
        QuizDashboardScreen(
            onStartQuiz = { topic ->
                selectedQuizTopic = topic
            },
            onBack = { showQuizDashboard = false }
        )
        return
    }

// Show Quiz Container (Questions -> Win -> Statistics)
    if (selectedQuizTopic != null) {
        QuizContainer(
            quizTopic = selectedQuizTopic!!,
            onBack = {
                selectedQuizTopic = null
                showQuizDashboard = true
            }
        )
        return
    }

    // Show Notifications Screen
    if (showNotifications) {
        NotificationsScreen(
            onBack = { showNotifications = false }
        )
        return
    }

// Show Privacy Screen
    if (showPrivacy) {
        PrivacyScreen(
            onBack = { showPrivacy = false }
        )
        return
    }

// Show Security Screen
    if (showSecurity) {
        SecurityScreen(
            onBack = { showSecurity = false }
        )
        return
    }

// Show About Screen
    if (showAbout) {
        AboutScreen(
            onBack = { showAbout = false }
        )
        return
    }

// Show Profile Screen
    if (showProfile) {
        ProfileScreen(
            onBack = { showProfile = false },
            onSaveChanges = { showProfile = false }
        )
        return
    }

    // ADD: Show Tutorial Viewer
    if (selectedTutorialId != null) {
        TutorialViewerScreen(
            tutorialId = selectedTutorialId!!,
            onBack = {
                selectedTutorialId = null
                showUserGuide = true  // Return to User Guide list
            }
        )
        return
    }

//  ADD: Show User Guide Screen
    if (showUserGuide) {
        UserGuideScreen(
            onBack = { showUserGuide = false },
            onTutorialSelected = { tutorialId ->
                selectedTutorialId = tutorialId
                showUserGuide = false
            },
            onReplayOnboarding = {
                showUserGuide = false
                showOnboarding = true
            }
        )
        return
    }

//  ADD: Show Onboarding (can be replayed)
    if (showOnboarding) {
        OnboardingScreen(
            onComplete = {
                showOnboarding = false
            }
        )
        return
    }

// Show Settings Screen
    if (showSettings) {
        SettingsScreen(
            onBack = { showSettings = false },
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onNavigateToProfile = { showProfile = true },
            onNavigateToNotifications = { showNotifications = true },
            onNavigateToPrivacy = { showPrivacy = true },
            onNavigateToSecurity = { showSecurity = true },
            onNavigateToAbout = { showAbout = true },
            onNavigateToUserGuide = { showUserGuide = true },
            onLogout = {
                showSettings = false
                onLogout()
            }
        )
        return
    }

// Show detail screen if a story is selected
    if (selectedStory != null) {
        StoryDetailScreen(
            story = selectedStory!!,
            onBack = { selectedStory = null }
        )
        return  // Exit early - don't render main screen
    }

    val filteredItems = items.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
                it.tags.any { tag -> tag.contains(searchQuery, ignoreCase = true) }
    }


    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("CeritaKita", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                listOf(
                    BottomNavItem.Home,
                    BottomNavItem.Submit,
                    BottomNavItem.AIComic,
                    BottomNavItem.Dashboard
                ).forEach { item ->
                    NavigationBarItem(
                        selected = selectedScreen == item,
                        onClick = { selectedScreen = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedScreen) {
                BottomNavItem.Home -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            // Show X button when there's text
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        shape = RoundedCornerShape(16.dp)
                    )

                    // Quiz Button
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .clickable { showQuizDashboard = true },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Quiz,
                                    contentDescription = "Quiz",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "Test Your Knowledge",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "Take quizzes on Malaysian folklore",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Start Quiz",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    LazyColumn(contentPadding = PaddingValues(8.dp)) {
                        items(filteredItems) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { selectedStory = item },  // Opens StoryDetailScreen
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    //  UPDATED: Use AsyncImage instead of Image with painter
                                    AsyncImage(
                                        model = item.imageUrl ?: R.drawable.bah_lud,
                                        contentDescription = item.title,
                                        modifier = Modifier
                                            .size(100.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                        contentScale = ContentScale.Crop
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                                        Text(
                                            text = item.title,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        //  NEW: Story type indicator
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = when (item.type) {
                                                    "Audio" -> Icons.Default.AudioFile
                                                    "Video" -> Icons.Default.VideoLibrary
                                                    else -> Icons.Default.Article
                                                },
                                                contentDescription = item.type,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = item.type,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Tags (show max 3)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item.tags.take(3).forEach { tag ->
                                                Text(
                                                    text = tag,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier
                                                        .background(
                                                            MaterialTheme.colorScheme.secondaryContainer,
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                BottomNavItem.Submit -> SubmitStoryScreen()

                BottomNavItem.AIComic -> {
                    AIComicScreen(
                        onNavigateToRegister = {  // ← ADD THIS
                            showAuthForUpgrade = true
                        },
                        onCreateNew = { showComicCreation = true },
                        onComicClick = { comicId -> selectedComicId = comicId }
                    )
                }

                BottomNavItem.Dashboard -> DashboardScreen()
            }
        }
    }
}

// Updated FolkloreItem data class (add these fields if not present)
data class FolkloreItem(
    val title: String = "",
    val description: String = "",
    val narration: String = "",          // Full story content
    val type: String = "",                // "Text", "Audio", or "Video"
    val region: String? = null,
    val language: String? = null,
    val tags: List<String> = emptyList(),
    val createdBy: String = "",
    val timestamp: Long? = null,
    val imageUrl: String? = null,        //  Reference image (thumbnail for list)
    val mediaUrl: String? = null         //  NEW: Actual multimedia file (audio/video URL)
)