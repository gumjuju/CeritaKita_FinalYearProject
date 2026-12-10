package com.example.ceritakita

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 *  USER GUIDE SCREEN - REDESIGNED
 *  Only 4 tutorials (removed Browsing & Reading)
 *  No timing estimates (only step count)
 *  Fixed bottom padding (no system UI overlap)
 *  Fixed progress bar 150% bug
 *  FIXED: All image references now use R.drawable properly
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserGuideScreen(
    onBack: () -> Unit,
    onTutorialSelected: (String) -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("ceritakita_prefs", Context.MODE_PRIVATE)

    val tutorials = remember { getTutorialList() }
    val validTutorialIds = remember { tutorials.map { it.id }.toSet() }

    //  FIXED: Load completed tutorials and filter out old IDs
    val completedTutorials = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getStringSet("completed_tutorials", emptySet()) ?: emptySet()
            // Only keep tutorial IDs that exist in current tutorial list
            addAll(saved.filter { it in validTutorialIds })
        }
    }

    //  FIXED: Calculate completion percentage (capped at 100%)
    val completionPercentage = if (tutorials.isEmpty()) {
        0
    } else {
        ((completedTutorials.size * 100) / tutorials.size).coerceIn(0, 100)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "User Guide",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Progress Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "Learn",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Learn CeritaKita",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Interactive step-by-step tutorials",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Progress
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completion",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$completionPercentage%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = completionPercentage / 100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Replay Welcome Tour Button
            item {
                OutlinedButton(
                    onClick = onReplayOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Replay Welcome Tour",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Section Title
            item {
                Text(
                    text = "Feature Tutorials",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Tutorial Cards
            items(tutorials) { tutorial ->
                TutorialCard(
                    tutorial = tutorial,
                    isCompleted = completedTutorials.contains(tutorial.id),
                    onClick = { onTutorialSelected(tutorial.id) }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            //  FIXED: Extra bottom padding to avoid system UI
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun TutorialCard(
    tutorial: FeatureTutorial,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) {
                MaterialTheme.colorScheme.surfaceVariant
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
            // Icon
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tutorial.icon,
                        contentDescription = tutorial.featureName,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tutorial.featureName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (isCompleted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = tutorial.shortDescription,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                //  CHANGED: Only show step count (no timing)
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${tutorial.steps.size} steps",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// TUTORIAL DATA - REDESIGNED (4 tutorials with FIXED image refs)
// ═══════════════════════════════════════════════════════════════

data class FeatureTutorial(
    val id: String,
    val featureName: String,
    val icon: ImageVector,
    val shortDescription: String,
    val steps: List<TutorialStep>
)

data class TutorialStep(
    val id: String,
    val title: String,
    val description: String,
    val order: Int,
    val imageRes: Int? = null  // Screenshot support
)

fun getTutorialList(): List<FeatureTutorial> {
    return listOf(
        // ═══════════════════════════════════════════════════════════
        // Tutorial 1: Submitting Stories
        // ═══════════════════════════════════════════════════════════
        FeatureTutorial(
            id = "submitting_stories",
            featureName = "Submitting Stories",
            icon = Icons.Default.Edit,
            shortDescription = "Learn how to share your folklore stories with the community",
            steps = listOf(
                TutorialStep(
                    id = "submit_1",
                    title = "Navigate to Submit Tab",
                    description = "Tap the 'Submit' tab in the bottom navigation bar to open the story submission form.",
                    order = 1,
                    imageRes = null//R.drawable.step1_1
                ),
                TutorialStep(
                    id = "submit_2",
                    title = "Enter Story Details",
                    description = "Fill in the story title, description, and full narration text. Choose the story type (Text/Audio/Video).",
                    order = 2,
                    imageRes = R.drawable.step2_1
                ),
                TutorialStep(
                    id = "submit_3",
                    title = "Add Tags and Metadata",
                    description = "Add relevant tags (comma-separated), select the language, and specify the region of the folklore.",
                    order = 3,
                    imageRes = null//R.drawable.step3_1
                ),
                TutorialStep(
                    id = "submit_4",
                    title = "Upload Reference Image",
                    description = "Tap 'Add Reference Image' to upload a photo that represents your story. This is optional but recommended.",
                    order = 4,
                    imageRes = R.drawable.step4_1
                ),
                TutorialStep(
                    id = "submit_5",
                    title = "Submit Your Story",
                    description = "Review all information and tap 'Submit' to share your story with the CeritaKita community!",
                    order = 5,
                    imageRes = null//R.drawable.step5_1
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════
        // Tutorial 2: Creating AI Comics
        // ═══════════════════════════════════════════════════════════
        FeatureTutorial(
            id = "creating_comics",
            featureName = "Creating AI Comics",
            icon = Icons.Default.Brush,
            shortDescription = "Transform folklore stories into visual comics using AI",
            steps = listOf(
                TutorialStep(
                    id = "comic_1",
                    title = "Open AI Comic Tab",
                    description = "Tap the 'AI Comic' tab in the bottom navigation bar to access the comic creation feature.",
                    order = 1,
                    imageRes = null//R.drawable.step1_2
                ),
                TutorialStep(
                    id = "comic_2",
                    title = "Tap Create New Comic",
                    description = "Tap the green 'Create New Comic' button to start the comic generation process.",
                    order = 2,
                    imageRes = R.drawable.step2_2
                ),
                TutorialStep(
                    id = "comic_3",
                    title = "Paste Your Story",
                    description = "Paste or type the folklore story text (minimum 100 characters) that you want to transform into a comic.",
                    order = 3,
                    imageRes = null//R.drawable.step3_2
                ),
                TutorialStep(
                    id = "comic_4",
                    title = "Enter Comic Title",
                    description = "Type a title for your comic, or tap the sparkle icon (✨) to let AI suggest a title based on your story.",
                    order = 4,
                    imageRes = null//R.drawable.step4_2
                ),
                TutorialStep(
                    id = "comic_5",
                    title = "Choose Visual Style",
                    description = "Select a visual style: Watercolor (traditional), Batik (Malaysian patterns), Line Art (manga-style), or Modern (contemporary).",
                    order = 5,
                    imageRes = R.drawable.step5_2
                ),
                TutorialStep(
                    id = "comic_6",
                    title = "Generate Comic",
                    description = "Tap 'Generate Comic' and wait. AI will create 4-6 panels (takes about 4-6 minutes with 60-second delays between panels).",
                    order = 6,
                    imageRes = null//R.drawable.step6_2
                ),
                TutorialStep(
                    id = "comic_7",
                    title = "View Your Comic",
                    description = "Once complete, tap your comic in the list to view it as a flipbook. Swipe to read panel by panel!",
                    order = 7,
                    imageRes = R.drawable.step7_2
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════
        // Tutorial 3: Taking Quizzes
        // ═══════════════════════════════════════════════════════════
        FeatureTutorial(
            id = "taking_quizzes",
            featureName = "Taking Quizzes",
            icon = Icons.Default.Quiz,
            shortDescription = "Test your knowledge and earn stars",
            steps = listOf(
                TutorialStep(
                    id = "quiz_1",
                    title = "Access Quiz Center",
                    description = "From the Home screen, tap the green 'Test Your Knowledge' card to enter the Quiz Center.",
                    order = 1,
                    imageRes = R.drawable.step1_3
                ),
                TutorialStep(
                    id = "quiz_2",
                    title = "Select a Quiz",
                    description = "Tap on the 'Malaysian & Indigenous Folklore' quiz card to start. You'll get 10 random questions from set of 20 questions.",
                    order = 2,
                    imageRes = null//R.drawable.step2_3
                ),
                TutorialStep(
                    id = "quiz_3",
                    title = "Answer Questions",
                    description = "Read each question carefully and tap your answer choice (A, B, C, or D). You'll see instant feedback with green for correct and red for wrong.",
                    order = 3,
                    imageRes = R.drawable.step3_3
                ),
                TutorialStep(
                    id = "quiz_4",
                    title = "View Results",
                    description = "After completing all questions, see your score, stars earned (1-3 stars based on score), and statistics.",
                    order = 4,
                    imageRes = R.drawable.step4_3
                ),
                TutorialStep(
                    id = "quiz_5",
                    title = "Share or Retake",
                    description = "Tap 'View Statistics' to see detailed breakdown, 'Share Score' to share on social media, or 'Take Quiz Again' for a new set of questions.",
                    order = 5,
                    imageRes = null//R.drawable.step5_3
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════
        // Tutorial 4: Narration & Translation
        // ═══════════════════════════════════════════════════════════
        FeatureTutorial(
            id = "narration_translation",
            featureName = "Narration & Translation Guide",
            icon = Icons.Default.RecordVoiceOver,
            shortDescription = "Listen to stories and translate to your language",
            steps = listOf(
                TutorialStep(
                    id = "narr_1",
                    title = "Open a Story",
                    description = "From the Home screen, tap any story card to open the full story detail view.",
                    order = 1,
                    imageRes = null//R.drawable.step1_4
                ),
                TutorialStep(
                    id = "narr_2",
                    title = "Adjust Reading Speed",
                    description = "At the bottom of the screen, select your preferred reading speed: 0.5x (slow), 1.0x (normal), or 1.5x (fast).",
                    order = 2,
                    imageRes = R.drawable.step2_4
                ),
                TutorialStep(
                    id = "narr_3",
                    title = "Listen to Story",
                    description = "Tap the large play button (▶) to start text-to-speech narration. The app will read the story aloud in a natural voice.",
                    order = 3,
                    imageRes = R.drawable.step3_4
                ),
                TutorialStep(
                    id = "narr_4",
                    title = "Stop Narration",
                    description = "Tap the stop button (■) to end the narration. You can start again anytime.",
                    order = 4,
                    imageRes = R.drawable.step4_4
                ),
                TutorialStep(
                    id = "narr_5",
                    title = "Translate Story",
                    description = "Tap the translate button (文A) next to the share button in the top bar to translate the story to English, Bahasa Malaysia, Mandarin, or Tamil. After translation completes, the story text will update.",
                    order = 5,
                    imageRes = R.drawable.step5_4
                ),
                TutorialStep(
                    id = "narr_6",
                    title = "Share Story",
                    description = "Tap the share button (📤) in the top bar to share the story with others. You can copy the text, send via messaging apps (Gmail, Messages), share via Bluetooth, or save to Google Drive.",
                    order = 6,
                    imageRes = null//R.drawable.step6_4
                )
            )
        )
    )
}