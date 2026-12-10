package com.example.ceritakita

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class QuizQuestion(
    val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: Int = 0, // Index of correct answer
    val type: String = "multiple_choice", // or "true_false"
    val difficulty: String = "easy", // easy, medium, hard
    val storyId: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    questions: List<QuizQuestion>,
    currentQuestionIndex: Int,
    onAnswerSelected: (Int) -> Unit,
    onQuizComplete: (score: Int, correctAnswers: Int, wrongAnswers: Int) -> Unit,
    onBack: () -> Unit
) {
    //  FIX: Use rememberCoroutineScope instead of GlobalScope
    val scope = rememberCoroutineScope()

    var selectedAnswer by remember { mutableStateOf<Int?>(null) }
    var answeredQuestions by remember { mutableStateOf(0) }
    var correctAnswers by remember { mutableStateOf(0) }
    var wrongAnswers by remember { mutableStateOf(0) }
    var showResult by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    //  FIX: Timer now properly counts down
    var timeLeft by remember { mutableStateOf(30) }

    val currentQuestion = questions.getOrNull(currentQuestionIndex)
    val progress = (currentQuestionIndex + 1).toFloat() / questions.size.toFloat()

    //  FIX: Implement actual countdown timer
    LaunchedEffect(currentQuestionIndex) {
        // Reset for new question
        timeLeft = 30
        selectedAnswer = null
        showResult = false

        // Countdown loop
        while (timeLeft > 0 && !showResult) {
            delay(1000) // Wait 1 second
            timeLeft--
        }

        // Auto-submit if time runs out
        if (timeLeft == 0 && !showResult) {
            // Mark as wrong answer (no answer selected)
            wrongAnswers++
            answeredQuestions++
            showResult = true

            //  FIXED: Increased delay from 1.5s to 2s for better readability
            delay(2000)  // Wait 2 seconds
            if (currentQuestionIndex < questions.size - 1) {
                onAnswerSelected(currentQuestionIndex + 1)
            } else {
                // Quiz complete
                val totalScore = if (questions.size > 0) {
                    (correctAnswers * 100) / questions.size
                } else {
                    0
                }
                onQuizComplete(totalScore, correctAnswers, wrongAnswers)
            }
        }
    }

    // Exit confirmation dialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Exit Quiz?") },
            text = { Text("Are you sure you want to exit? Your progress will be lost.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onBack()
                    }
                ) {
                    Text("Exit", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Continue Quiz")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Games/Quiz",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { showExitDialog = true }) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            // Progress Bar with Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )

                Spacer(modifier = Modifier.width(12.dp))

                //  FIX: Timer now displays actual countdown with color warnings
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = when {
                        timeLeft <= 5 -> MaterialTheme.colorScheme.errorContainer
                        timeLeft <= 15 -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center
                    ) {
                        //  FIX: Show actual time remaining
                        Text(
                            text = timeLeft.toString(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                timeLeft <= 5 -> MaterialTheme.colorScheme.onErrorContainer
                                timeLeft <= 15 -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Question Number
            Text(
                text = "Question ${currentQuestionIndex + 1}/${questions.size}",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Question Text
            currentQuestion?.let { question ->
                Text(
                    text = question.question,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 26.sp
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Answer Options
                question.options.forEachIndexed { index, option ->
                    AnswerOptionButton(
                        letter = ('A' + index).toString(),
                        text = option,
                        isSelected = selectedAnswer == index,
                        isCorrect = showResult && index == question.correctAnswer,
                        isWrong = showResult && selectedAnswer == index && index != question.correctAnswer,
                        //  FIX: Show if time ran out (red X for timeout)
                        isTimeout = showResult && selectedAnswer == null && timeLeft == 0,
                        onClick = {
                            if (!showResult) {
                                selectedAnswer = index
                                showResult = true

                                // Check answer
                                if (index == question.correctAnswer) {
                                    correctAnswers++
                                } else {
                                    wrongAnswers++
                                }
                                answeredQuestions++

                                //  FIX: Use rememberCoroutineScope instead of GlobalScope
                                scope.launch {
                                    delay(2000)  //  FIXED: Increased to 2 seconds
                                    if (currentQuestionIndex < questions.size - 1) {
                                        onAnswerSelected(currentQuestionIndex + 1)
                                    } else {
                                        // Quiz complete
                                        val totalScore = (correctAnswers * 100) / questions.size
                                        onQuizComplete(totalScore, correctAnswers, wrongAnswers)
                                    }
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                //  FIX: Show timeout message if time ran out
                if (showResult && selectedAnswer == null && timeLeft == 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Timeout",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Time's Up!",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Correct answer: ${question.options[question.correctAnswer]}",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun AnswerOptionButton(
    letter: String,
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    isWrong: Boolean,
    isTimeout: Boolean = false, //  NEW: Indicate timeout state
    onClick: () -> Unit
) {
    val backgroundColor = when {
        isCorrect -> MaterialTheme.colorScheme.primaryContainer
        isWrong -> MaterialTheme.colorScheme.errorContainer
        isSelected -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val borderColor = when {
        isCorrect -> MaterialTheme.colorScheme.primary
        isWrong -> MaterialTheme.colorScheme.error
        isSelected -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = backgroundColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(2.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Letter Badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                //  FIXED: Only show color for correct (green) or wrong (red)
                color = if (isCorrect) Color(0xFF4CAF50)
                else if (isWrong) Color(0xFFD32F2F)
                else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = letter,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        //  FIXED: White text only for correct/wrong
                        color = if (isCorrect) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (isWrong) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = text,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Show check/cross icon when answered
            if (isCorrect) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Correct",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
            } else if (isWrong) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Wrong",
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(24.dp)
                )
            } else if (isTimeout && isCorrect) {
                // Show what the correct answer was
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Correct Answer",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}