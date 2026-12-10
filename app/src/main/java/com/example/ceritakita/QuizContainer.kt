package com.example.ceritakita

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

@Composable
fun QuizContainer(
    quizTopic: QuizTopic,
    onBack: () -> Unit
) {
    val db = Firebase.firestore
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current  //  ADDED: For share functionality

    var currentQuestionIndex by remember { mutableStateOf(0) }
    var showResults by remember { mutableStateOf(false) }
    var showStatistics by remember { mutableStateOf(false) }
    var quizScore by remember { mutableStateOf(0) }
    var quizCorrect by remember { mutableStateOf(0) }
    var quizWrong by remember { mutableStateOf(0) }
    var questions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Load questions from Firestore
    LaunchedEffect(quizTopic.id) {
        android.util.Log.d("QuizContainer", "Loading questions from quizTopics collection")

        db.collection("quizTopics")
            .get()
            .addOnSuccessListener { documents ->
                android.util.Log.d("QuizContainer", "Found ${documents.size()} documents")

                questions = documents
                    .mapNotNull { doc ->
                        try {
                            if (doc.id.startsWith("question")) {
                                QuizQuestion(
                                    id = doc.id,
                                    question = doc.getString("question") ?: "",
                                    options = doc.get("options") as? List<String> ?: emptyList(),
                                    correctAnswer = doc.getLong("correctAnswer")?.toInt() ?: 0,
                                    type = doc.getString("type") ?: "multiple_choice",
                                    difficulty = doc.getString("difficulty") ?: "medium",
                                    storyId = quizTopic.id
                                )
                            } else {
                                null
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("QuizContainer", "Error parsing question ${doc.id}", e)
                            null
                        }
                    }
                    .shuffled()
                    .take(10)

                android.util.Log.d("QuizContainer", "Loaded ${questions.size} valid questions")
                isLoading = false

                if (questions.isEmpty()) {
                    android.util.Log.w("QuizContainer", "No questions found, using samples")
                    questions = getSampleQuestions(quizTopic.title)
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("QuizContainer", "Failed to load questions", e)
                questions = getSampleQuestions(quizTopic.title)
                isLoading = false
            }
    }

    //  FIXED: Share Score Function
    fun shareScore() {
        val stars = when {
            quizScore >= 90 -> "⭐⭐⭐"
            quizScore >= 70 -> "⭐⭐"
            quizScore >= 50 -> "⭐"
            else -> ""
        }

        val shareText = """
            🎉 CeritaKita Quiz Results 🎉
            
            Quiz: ${quizTopic.title}
            Score: $quizScore%
            Correct: $quizCorrect/${questions.size}
            ${if (stars.isNotEmpty()) "Rating: $stars\n" else ""}
            Test your knowledge of Malaysian folklore!
            
            #CeritaKita #MalaysianFolklore
        """.trimIndent()

        val intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        val chooser = Intent.createChooser(intent, "Share your quiz score")
        context.startActivity(chooser)
    }

    // Save quiz results to Firestore
    fun saveQuizResults(score: Int, correct: Int, wrong: Int) {
        auth.currentUser?.let { user ->
            val stars = when {
                score >= 90 -> 3
                score >= 70 -> 2
                score >= 50 -> 1
                else -> 0
            }

            val quizResult = hashMapOf(
                "userId" to user.uid,
                "quizTopicId" to quizTopic.id,
                "quizTitle" to quizTopic.title,
                "score" to score,
                "correctAnswers" to correct,
                "wrongAnswers" to wrong,
                "totalQuestions" to questions.size,
                "stars" to stars,
                "completedAt" to FieldValue.serverTimestamp()
            )

            db.collection("quizResults")
                .add(quizResult)

            val userStatsRef = db.collection("userQuizStats").document(user.uid)
            userStatsRef.get().addOnSuccessListener { document ->
                if (document.exists()) {
                    val currentTotal = document.getLong("totalQuizzesTaken") ?: 0
                    val currentTotalScore = document.getLong("totalScore") ?: 0
                    val newTotal = currentTotal + 1
                    val newTotalScore = currentTotalScore + score
                    val newAverage = (newTotalScore / newTotal).toInt()

                    userStatsRef.update(
                        mapOf(
                            "totalQuizzesTaken" to FieldValue.increment(1),
                            "totalScore" to FieldValue.increment(score.toLong()),
                            "averageScore" to newAverage,
                            "totalStars" to FieldValue.increment(stars.toLong()),
                            "completedTopics" to FieldValue.arrayUnion(quizTopic.id)
                        )
                    )
                } else {
                    userStatsRef.set(
                        mapOf(
                            "totalQuizzesTaken" to 1,
                            "totalScore" to score,
                            "averageScore" to score,
                            "totalStars" to stars,
                            "currentLevel" to 1,
                            "completedTopics" to listOf(quizTopic.id)
                        )
                    )
                }
            }
        }
    }

    if (isLoading) {
        androidx.compose.foundation.layout.Box(
            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                color = androidx.compose.material3.MaterialTheme.colorScheme.primary
            )
        }
    } else {
        when {
            !showResults -> {
                QuizScreen(
                    questions = questions,
                    currentQuestionIndex = currentQuestionIndex,
                    onAnswerSelected = { index -> currentQuestionIndex = index },
                    onQuizComplete = { score, correct, wrong ->
                        quizScore = score
                        quizCorrect = correct
                        quizWrong = wrong
                        showResults = true
                        saveQuizResults(score, correct, wrong)
                    },
                    onBack = onBack
                )
            }

            !showStatistics -> {
                QuizResultScreen(
                    score = quizScore,
                    totalQuestions = questions.size,
                    correctAnswers = quizCorrect,
                    wrongAnswers = quizWrong,
                    onRetakeQuiz = {
                        currentQuestionIndex = 0
                        showResults = false
                        quizScore = 0
                        quizCorrect = 0
                        quizWrong = 0

                        // Reload questions with new shuffle
                        isLoading = true
                        db.collection("quizTopics")
                            .get()
                            .addOnSuccessListener { documents ->
                                questions = documents
                                    .mapNotNull { doc ->
                                        try {
                                            if (doc.id.startsWith("question")) {
                                                QuizQuestion(
                                                    id = doc.id,
                                                    question = doc.getString("question") ?: "",
                                                    options = doc.get("options") as? List<String> ?: emptyList(),
                                                    correctAnswer = doc.getLong("correctAnswer")?.toInt() ?: 0,
                                                    type = doc.getString("type") ?: "multiple_choice",
                                                    difficulty = doc.getString("difficulty") ?: "medium",
                                                    storyId = quizTopic.id
                                                )
                                            } else null
                                        } catch (e: Exception) { null }
                                    }
                                    .shuffled()
                                    .take(10)
                                isLoading = false
                            }
                    },
                    onViewStatistics = { showStatistics = true },
                    onBack = onBack
                )
            }

            else -> {
                QuizStatisticsScreen(
                    score = quizScore,
                    totalQuestions = questions.size,
                    correctAnswers = quizCorrect,
                    wrongAnswers = quizWrong,
                    onShareScore = { shareScore() },
                    onBack = {
                        showStatistics = false
                        // Stay on results screen instead of going all the way back
                    }
                )
            }
        }
    }
}

// Sample questions for testing (fallback)
fun getSampleQuestions(topicTitle: String): List<QuizQuestion> {
    return listOf(
        QuizQuestion(
            id = "1",
            question = "What is the most hardest request asked by Puteri Gunung Ledang to Sultan?",
            options = listOf(
                "A bridge made of gold and silver",
                "Seven trays of mosquito hearts",
                "A bowl of his own son's blood",
                "The mythical bird Gerda (Garuda)"
            ),
            correctAnswer = 2,
            type = "multiple_choice",
            difficulty = "medium",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "2",
            question = "Bawang Putih is known for being?",
            options = listOf(
                "Lazy and greedy",
                "Kind and hardworking",
                "Clever and cunning",
                "Rich and powerful"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "easy",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "3",
            question = "Hang Tuah is a legendary warrior from which Malaysian state?",
            options = listOf(
                "Kedah",
                "Melaka",
                "Johor",
                "Perak"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "easy",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "4",
            question = "The story of Mahsuri is associated with which island?",
            options = listOf(
                "Penang",
                "Langkawi",
                "Tioman",
                "Pangkor"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "medium",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "5",
            question = "Sang Kancil is known for being?",
            options = listOf(
                "Strong and brave",
                "Wise and patient",
                "Clever and cunning",
                "Loyal and honest"
            ),
            correctAnswer = 2,
            type = "multiple_choice",
            difficulty = "easy",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "6",
            question = "Mat Jenin is a folklore character known for being?",
            options = listOf(
                "Very intelligent",
                "Very foolish",
                "Very strong",
                "Very rich"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "easy",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "7",
            question = "Badang was famous for his?",
            options = listOf(
                "Wisdom",
                "Beauty",
                "Strength",
                "Wealth"
            ),
            correctAnswer = 2,
            type = "multiple_choice",
            difficulty = "easy",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "8",
            question = "The legend of Batu Caves is associated with which deity?",
            options = listOf(
                "Lord Shiva",
                "Lord Murugan",
                "Lord Ganesha",
                "Lord Vishnu"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "medium",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "9",
            question = "Si Tanggang was cursed for being?",
            options = listOf(
                "A liar",
                "Ungrateful to his mother",
                "A thief",
                "Lazy"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "medium",
            storyId = topicTitle
        ),
        QuizQuestion(
            id = "10",
            question = "The story of Puteri Santubong and Puteri Sejinjang explains the formation of?",
            options = listOf(
                "Mount Kinabalu",
                "Gunung Santubong and Gunung Sejinjang",
                "Cameron Highlands",
                "Genting Highlands"
            ),
            correctAnswer = 1,
            type = "multiple_choice",
            difficulty = "hard",
            storyId = topicTitle
        )
    )
}