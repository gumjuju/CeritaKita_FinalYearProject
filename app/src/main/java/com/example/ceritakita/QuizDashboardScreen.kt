package com.example.ceritakita

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

data class QuizTopic(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val totalQuestions: Int = 10,
    val difficulty: String = "medium", // easy, medium, hard
    val category: String = "", // folklore, history, culture
    val imageUrl: String? = null,
    val isCompleted: Boolean = false,
    val userBestScore: Int = 0,
    val userStars: Int = 0
)

data class UserQuizStats(
    val totalQuizzesTaken: Int = 0,
    val totalScore: Int = 0,
    val averageScore: Int = 0,
    val totalStars: Int = 0,
    val currentLevel: Int = 1,
    val completedTopics: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizDashboardScreen(
    onStartQuiz: (QuizTopic) -> Unit,
    onBack: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = Firebase.firestore

    var userStats by remember { mutableStateOf(UserQuizStats()) }
    var availableQuizzes by remember { mutableStateOf<List<QuizTopic>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    //  UPDATED: Load user stats and create a hardcoded quiz since questions are in root collection
    LaunchedEffect(Unit) {
        // Load user quiz statistics
        auth.currentUser?.let { user ->
            db.collection("userQuizStats")
                .document(user.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        userStats = UserQuizStats(
                            totalQuizzesTaken = document.getLong("totalQuizzesTaken")?.toInt() ?: 0,
                            totalScore = document.getLong("totalScore")?.toInt() ?: 0,
                            averageScore = document.getLong("averageScore")?.toInt() ?: 0,
                            totalStars = document.getLong("totalStars")?.toInt() ?: 0,
                            currentLevel = document.getLong("currentLevel")?.toInt() ?: 1,
                            completedTopics = document.get("completedTopics") as? List<String> ?: emptyList()
                        )
                    }
                }
        }

        //  UPDATED: Count questions in quizTopics collection to get total
        db.collection("quizTopics")
            .get()
            .addOnSuccessListener { documents ->
                // Count how many question documents exist
                val questionCount = documents.documents.count { it.id.startsWith("question") }

                android.util.Log.d("QuizDashboard", "Found $questionCount questions in quizTopics")

                // Create a single quiz topic since all questions are in the root collection
                availableQuizzes = listOf(
                    QuizTopic(
                        id = "malaysian_folklore",
                        title = "Malaysian & Indigenous Folklore",
                        description = "Test your knowledge of Malaysian, Batek, Semai, and Temuan folklore from the CeritaKita collection.",
                        totalQuestions = questionCount,
                        difficulty = "mixed",
                        category = "folklore",
                        imageUrl = null,
                        isCompleted = userStats.completedTopics.contains("malaysian_folklore")
                    )
                )

                isLoading = false
            }
            .addOnFailureListener { e ->
                android.util.Log.e("QuizDashboard", "Failed to load quiz topics", e)
                // Create default quiz even if loading fails
                availableQuizzes = listOf(
                    QuizTopic(
                        id = "malaysian_folklore",
                        title = "Malaysian & Indigenous Folklore",
                        description = "Test your knowledge of Malaysian, Batek, Semai, and Temuan folklore.",
                        totalQuestions = 20,
                        difficulty = "mixed",
                        category = "folklore",
                        imageUrl = null,
                        isCompleted = false
                    )
                )
                isLoading = false
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Quiz Center",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))

                    // User Stats Card
                    UserStatsCard(userStats)

                    Spacer(modifier = Modifier.height(24.dp))

                    // Section Title
                    Text(
                        text = "Available Quizzes",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Quiz Topics List
                items(availableQuizzes) { quiz ->
                    QuizTopicCard(
                        quiz = quiz,
                        onClick = { onStartQuiz(quiz) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun UserStatsCard(stats: UserQuizStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Trophy",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Your Quiz Stats",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatItem(
                    icon = Icons.Default.Quiz,
                    value = stats.totalQuizzesTaken.toString(),
                    label = "Quizzes Taken"
                )

                StatItem(
                    icon = Icons.Default.Star,
                    value = stats.totalStars.toString(),
                    label = "Total Stars"
                )

                StatItem(
                    icon = Icons.Default.TrendingUp,
                    value = "${stats.averageScore}%",
                    label = "Avg Score"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Level Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Level ${stats.currentLevel}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                LinearProgressIndicator(
                    progress = (stats.currentLevel % 10) / 10f,
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFFFD700),
                    trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
fun StatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
        )
    }
}

@Composable
fun QuizTopicCard(
    quiz: QuizTopic,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (quiz.isCompleted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quiz Icon/Image
            Surface(
                modifier = Modifier.size(60.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = "Quiz",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = quiz.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = quiz.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Difficulty Badge
                    Surface(
                        color = when (quiz.difficulty) {
                            "easy" -> Color(0xFF4CAF50)
                            "hard" -> Color(0xFFD32F2F)
                            else -> Color(0xFFFF9800)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = quiz.difficulty.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "${quiz.totalQuestions} Questions",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (quiz.isCompleted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Start Quiz",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}