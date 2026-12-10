package com.example.ceritakita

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicCreationScreen(
    onBack: () -> Unit,
    onComicCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()

    // NEW: Title states
    var comicTitle by remember { mutableStateOf("") }
    var isSuggestingTitle by remember { mutableStateOf(false) }

    // Existing states
    var storyText by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(ComicStyle.WATERCOLOR) }
    var isGenerating by remember { mutableStateOf(false) }
    var currentStep by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(0f) }
    var showStyleDialog by remember { mutableStateOf(false) }

    // NEW: Function to suggest title using AI
    fun suggestTitle() {
        if (storyText.length < 50) {
            android.widget.Toast.makeText(
                context,
                "Please add more story text (at least 50 characters)",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }

        isSuggestingTitle = true
        scope.launch {
            try {
                // Use the analyzer to get title suggestion
                val result = FirebaseStoryAnalyzer.analyzeStoryWithTitle(storyText)

                if (result != null) {
                    comicTitle = result.suggestedTitle
                    android.widget.Toast.makeText(
                        context,
                        "✨ Title suggested! You can edit it.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    comicTitle = storyText.take(30).trim() + "..."
                    android.widget.Toast.makeText(
                        context,
                        "Using story preview as title",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    context,
                    "Failed to suggest title: ${e.message}",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } finally {
                isSuggestingTitle = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Create AI Comic",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Instructions Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "How it works",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "1. Paste your folklore story\n" +
                                    "2. AI will suggest a title (you can edit)\n" +
                                    "3. Choose a visual style\n" +
                                    "4. AI creates 4-6 comic panels\n" +
                                    "5. View your comic as a flipbook!",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Story Text Input
            Text(
                "Story Text",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = storyText,
                onValueChange = { storyText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                placeholder = {
                    Text("Paste your Malaysian folklore story here...")
                },
                enabled = !isGenerating,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            // Character count
            Text(
                text = "${storyText.length} characters",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // NEW: Comic Title Section
            Text(
                "Comic Title",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Title field with AI suggest button
            OutlinedTextField(
                value = comicTitle,
                onValueChange = {
                    if (it.length <= 50) { // Max 50 chars
                        comicTitle = it
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Enter title or let AI suggest...")
                },
                enabled = !isGenerating,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                trailingIcon = {
                    // AI Suggest Button
                    IconButton(
                        onClick = { suggestTitle() },
                        enabled = !isGenerating && !isSuggestingTitle && storyText.length >= 50
                    ) {
                        if (isSuggestingTitle) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Suggest Title",
                                tint = if (storyText.length >= 50 && !isGenerating) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                },
                singleLine = true
            )

            // Title character counter and hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "✨ Click sparkle icon to AI-suggest",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${comicTitle.length}/50",
                    fontSize = 11.sp,
                    color = if (comicTitle.length > 45) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Visual Style Selection
            Text(
                "Visual Style",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                onClick = { if (!isGenerating) showStyleDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            selectedStyle.displayName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            selectedStyle.styleModifier.take(60) + "...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Change Style",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Generation Progress
            if (isGenerating) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            progress = progress,
                            modifier = Modifier.size(64.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 6.dp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            currentStep,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = progress,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "${(progress * 100).toInt()}%",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Generate Button
            Button(
                onClick = {
                    scope.launch {
                        generateComicWithTitle(
                            context = context,
                            storyText = storyText,
                            comicTitle = comicTitle, // Pass user/AI title
                            style = selectedStyle,
                            auth = auth,
                            onProgressUpdate = { step, prog ->
                                currentStep = step
                                progress = prog
                            },
                            onStartGeneration = { isGenerating = true },
                            onComplete = { comicId ->
                                isGenerating = false
                                if (comicId != null) {
                                    onComicCreated(comicId)
                                }
                            }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isGenerating && storyText.length >= 100, // Title optional
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Generate Comic",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Validation message
            if (!isGenerating && storyText.length < 100) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Story must be at least 100 characters (currently ${storyText.length})",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Style Selection Dialog
    if (showStyleDialog) {
        AlertDialog(
            onDismissRequest = { showStyleDialog = false },
            title = { Text("Choose Visual Style") },
            text = {
                Column {
                    ComicStyle.values().forEach { style ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (style == selectedStyle) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            onClick = {
                                selectedStyle = style
                                showStyleDialog = false
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    style.displayName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    style.styleModifier,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStyleDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

/**
 * UPDATED: Comic generation with custom title
 */
private suspend fun generateComicWithTitle(
    context: android.content.Context,
    storyText: String,
    comicTitle: String, // NEW: User/AI provided title
    style: ComicStyle,
    auth: FirebaseAuth,
    onProgressUpdate: (String, Float) -> Unit,
    onStartGeneration: () -> Unit,
    onComplete: (String?) -> Unit
) {
    try {
        onStartGeneration()
        val user = auth.currentUser ?: return

        // Step 1: Analyze story (get title + scenes)
        onProgressUpdate("Analyzing story...", 0.2f)
        val result = FirebaseStoryAnalyzer.analyzeStoryWithTitle(storyText)

        if (result == null || result.scenes.isEmpty()) {
            android.widget.Toast.makeText(
                context,
                "Failed to analyze story. Please try again.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            onComplete(null)
            return
        }

        android.util.Log.d("ComicGen", "Analyzed into ${result.scenes.size} scenes")

        //  Use provided title or AI-suggested title
        val finalTitle = comicTitle.ifEmpty {
            result.suggestedTitle.ifEmpty {
                "Folklore Comic - ${System.currentTimeMillis()}"
            }
        }

        // Step 2: Generate images for each scene WITH 60-SECOND DELAYS
        val imageGenerator = FirebaseImageGenerator(context)
        val panels = mutableListOf<ComicPanelData>()

        //  Show estimated time upfront
        android.widget.Toast.makeText(
            context,
            "Creating ${result.scenes.size} panels (Est. time: ${result.scenes.size} min)",
            android.widget.Toast.LENGTH_LONG
        ).show()

        result.scenes.forEachIndexed { index, scene ->
            val progress = 0.2f + (0.7f * (index + 1) / result.scenes.size)
            onProgressUpdate("Generating panel ${index + 1} of ${result.scenes.size}...", progress)
            android.util.Log.d("ComicGen", "Starting panel ${index + 1}/${result.scenes.size}")

            val imageUrl = imageGenerator.generateComicPanel(
                sceneDescription = scene.text,
                style = style,
                panelNumber = scene.order
            )

            if (imageUrl != null) {
                panels.add(
                    ComicPanelData(
                        order = scene.order,
                        sceneText = scene.text,
                        imageUrl = imageUrl,
                        caption = scene.caption
                    )
                )
                android.util.Log.d("ComicGen", "Panel ${scene.order} generated successfully")

                //  QUOTA FIX: Wait 30 seconds between requests (1 request/minute API limit)
                if (index < result.scenes.size - 1) {
                    android.util.Log.d("ComicGen", "Waiting 30 seconds before next panel")

                    // Show countdown to user
                    for (secondsLeft in 30 downTo 1) {
                        onProgressUpdate(
                            "Panel ${index + 1} done! Waiting ${secondsLeft}s before next panel",
                            progress
                        )
                        kotlinx.coroutines.delay(1000) // Wait 1 second
                    }

                    android.util.Log.d("ComicGen", "Wait complete, starting next panel")
                }
            } else {
                android.util.Log.e("ComicGen", "Failed to generate panel ${scene.order}")

                // Show error but continue with other panels
                android.widget.Toast.makeText(
                    context,
                    "Panel ${scene.order} failed, continuing...",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }

        if (panels.isEmpty()) {
            android.widget.Toast.makeText(
                context,
                "Failed to generate comic panels. Please try again.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            onComplete(null)
            return
        }

        // Step 3: Save to Firestore with custom title
        onProgressUpdate("Saving comic...", 0.95f)

        val db = FirebaseFirestore.getInstance()
        val comicData = hashMapOf(
            "title" to finalTitle, //  Uses custom title!
            "authorId" to user.uid,
            "authorName" to (user.displayName ?: "Anonymous"),
            "timestamp" to FieldValue.serverTimestamp(),
            "style" to style.displayName,
            "storyText" to storyText,
            "panels" to panels.map { panel ->
                hashMapOf(
                    "order" to panel.order,
                    "sceneText" to panel.sceneText,
                    "imageUrl" to panel.imageUrl,
                    "caption" to panel.caption
                )
            },
            "thumbnailUrl" to panels.firstOrNull()?.imageUrl.orEmpty()
        )

        val docRef = db.collection("ai_comics").add(comicData).await()

        android.widget.Toast.makeText(
            context,
            "✨ Comic \"$finalTitle\" created successfully with ${panels.size} panels!",
            android.widget.Toast.LENGTH_LONG
        ).show()

        onProgressUpdate("Complete!", 1.0f)
        onComplete(docRef.id)

    } catch (e: Exception) {
        android.util.Log.e("ComicGen", "Error generating comic", e)
        android.widget.Toast.makeText(
            context,
            "Error: ${e.message}",
            android.widget.Toast.LENGTH_LONG
        ).show()
        onComplete(null)
    }
}