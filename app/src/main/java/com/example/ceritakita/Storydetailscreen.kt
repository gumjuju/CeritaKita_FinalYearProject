package com.example.ceritakita

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.*
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.navigationBarsPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryDetailScreen(
    story: FolkloreItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    //  Track story view for Dashboard
    LaunchedEffect(story.title) {
        try {
            trackStoryView(context, story.title)
        } catch (e: Exception) {
            Log.e("StoryDetail", "Failed to track view", e)
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // TTS State (only for Text stories)
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsInitialized by remember { mutableStateOf(false) }
    var speechRate by remember { mutableStateOf(1.0f) }
    var isPaused by remember { mutableStateOf(false) }

    //  Audio player state
    var audioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var audioError by remember { mutableStateOf<String?>(null) }

    // Translation State
    var showTranslationDialog by remember { mutableStateOf(false) }
    var translatedText by remember { mutableStateOf<String?>(null) }
    var isTranslating by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("English") }

    // Display text (original or translated)
    var displayNarration by remember { mutableStateOf(story.narration ?: story.description) }
    var isShowingTranslation by remember { mutableStateOf(false) }

    //  Initialize TTS only for Text stories
    DisposableEffect(Unit) {
        if (story.type == "Text") {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.apply {
                        language = Locale.US
                        setSpeechRate(speechRate)
                        setPitch(1.0f)
                    }
                    ttsInitialized = true
                }
            }
        }

        onDispose {
            tts?.stop()
            tts?.shutdown()
            audioPlayer?.release()
        }
    }

    LaunchedEffect(speechRate) {
        tts?.setSpeechRate(speechRate)
    }

    // TTS Functions
    fun startReading() {
        if (ttsInitialized) {
            val textToSpeak = displayNarration
            tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "storytelling")
            isSpeaking = true
        }
    }

    fun stopReading() {
        tts?.stop()
        isSpeaking = false
    }

    //  Audio player functions
    fun playAudio() {
        try {
            if (audioPlayer == null && story.mediaUrl != null) {
                audioPlayer = MediaPlayer().apply {
                    setDataSource(story.mediaUrl)
                    prepareAsync()
                    setOnPreparedListener {
                        start()
                        isAudioPlaying = true
                    }
                    setOnCompletionListener {
                        isAudioPlaying = false
                    }
                    setOnErrorListener { _, what, extra ->
                        audioError = "Audio playback error: $what"
                        isAudioPlaying = false
                        Toast.makeText(context, audioError, Toast.LENGTH_LONG).show()
                        true
                    }
                }
            } else {
                audioPlayer?.start()
                isAudioPlaying = true
            }
        } catch (e: Exception) {
            audioError = "Failed to play audio: ${e.message}"
            Toast.makeText(context, audioError, Toast.LENGTH_LONG).show()
            Log.e("AudioPlayer", "Error playing audio", e)
        }
    }

    fun pauseAudio() {
        audioPlayer?.pause()
        isAudioPlaying = false
    }

    fun stopAudio() {
        audioPlayer?.stop()
        audioPlayer?.release()
        audioPlayer = null
        isAudioPlaying = false
    }

    // Translation Function
    fun translateText(targetLanguage: String) {
        Log.d("Translation", "=== Starting Translation ===")
        Log.d("Translation", "Target: $targetLanguage")
        Log.d("Translation", "Story Language: ${story.language}")

        isTranslating = true

        val sourceLanguageCode = when (story.language?.lowercase()?.trim()) {
            "bm", "malay", "bahasa malaysia", "bahasa" -> TranslateLanguage.MALAY
            "english", "en", "eng" -> TranslateLanguage.ENGLISH
            "mandarin", "chinese", "zh", "中文" -> TranslateLanguage.CHINESE
            "tamil", "ta" -> TranslateLanguage.TAMIL
            else -> {
                Log.d("Translation", "Unknown language, defaulting to English")
                TranslateLanguage.ENGLISH
            }
        }

        val targetLanguageCode = when (targetLanguage) {
            "English" -> TranslateLanguage.ENGLISH
            "Bahasa Malaysia" -> TranslateLanguage.MALAY
            "Mandarin" -> TranslateLanguage.CHINESE
            "Tamil" -> TranslateLanguage.TAMIL
            else -> TranslateLanguage.ENGLISH
        }

        Log.d("Translation", "Source code: $sourceLanguageCode")
        Log.d("Translation", "Target code: $targetLanguageCode")

        if (sourceLanguageCode == targetLanguageCode) {
            Log.d("Translation", "Same language, skipping")
            isTranslating = false
            showTranslationDialog = false
            Toast.makeText(
                context,
                "Story is already in $targetLanguage",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLanguageCode)
            .setTargetLanguage(targetLanguageCode)
            .build()

        val translator = Translation.getClient(options)

        Log.d("Translation", "Downloading model...")

        translator.downloadModelIfNeeded()
            .addOnSuccessListener {
                Log.d("Translation", "Model downloaded")

                val textToTranslate = story.narration.ifEmpty {
                    story.description
                }

                Log.d("Translation", "Text length: ${textToTranslate.length}")

                translator.translate(textToTranslate)
                    .addOnSuccessListener { translated ->
                        Log.d("Translation", "Translation successful")

                        translatedText = translated
                        displayNarration = translated
                        isShowingTranslation = true
                        isTranslating = false
                        showTranslationDialog = false
                        selectedLanguage = targetLanguage

                        Toast.makeText(
                            context,
                            "Translated to $targetLanguage",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .addOnFailureListener { exception ->
                        Log.e("Translation", "Translation failed", exception)
                        isTranslating = false
                        showTranslationDialog = false

                        Toast.makeText(
                            context,
                            "Translation failed: ${exception.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("Translation", "Model download failed", exception)
                isTranslating = false
                showTranslationDialog = false

                Toast.makeText(
                    context,
                    "Failed to download model. Check internet connection.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    fun resetToOriginal() {
        displayNarration = story.narration ?: story.description
        isShowingTranslation = false
        translatedText = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "CeritaKita",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        stopReading()
                        stopAudio()
                        onBack()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showTranslationDialog = true }) {
                        Icon(
                            Icons.Default.Translate,
                            contentDescription = "Translate",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = {
                            val shareIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT,
                                    "${story.title}\n\n${story.description}\n\n${story.narration ?: ""}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Story"))
                        }
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },

        bottomBar = {
            //  Bottom bar conditional based on story type
            when (story.type) {
                "Text" -> {
                    // TTS Controls for Text stories
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 16.dp,
                        tonalElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .navigationBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Speed:",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                SpeedButton(
                                    speed = 0.5f,
                                    label = "0.5x",
                                    isSelected = speechRate == 0.5f,
                                    onClick = { speechRate = 0.5f }
                                )

                                SpeedButton(
                                    speed = 1.0f,
                                    label = "1.0x",
                                    isSelected = speechRate == 1.0f,
                                    onClick = { speechRate = 1.0f }
                                )

                                SpeedButton(
                                    speed = 1.5f,
                                    label = "1.5x",
                                    isSelected = speechRate == 1.5f,
                                    onClick = { speechRate = 1.5f }
                                )
                            }

                            Divider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FloatingActionButton(
                                    onClick = {
                                        if (isSpeaking) {
                                            stopReading()
                                        } else {
                                            startReading()
                                        }
                                    },
                                    containerColor = when {
                                        !ttsInitialized -> MaterialTheme.colorScheme.onSurfaceVariant
                                        isSpeaking -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(64.dp),
                                    elevation = FloatingActionButtonDefaults.elevation(
                                        defaultElevation = 6.dp,
                                        pressedElevation = 12.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) {
                                            Icons.Default.Stop
                                        } else {
                                            Icons.Default.PlayArrow
                                        },
                                        contentDescription = if (isSpeaking) {
                                            "Stop reading"
                                        } else {
                                            "Start reading"
                                        },
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when {
                                            isSpeaking -> "🎵 Reading Story..."
                                            isPaused -> "⏸️ Paused"
                                            else -> "🎧 Listen to Story"
                                        },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Speed: ${speechRate}x",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { stopReading() },
                                    enabled = isSpeaking || isPaused,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.size(56.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop",
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                "Audio" -> {
                    //  Audio player controls
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 16.dp,
                        tonalElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .navigationBarsPadding()
                        ) {
                            if (audioError != null) {
                                Text(
                                    text = audioError!!,
                                    color = Color(0xFFD32F2F),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FloatingActionButton(
                                    onClick = {
                                        if (isAudioPlaying) {
                                            pauseAudio()
                                        } else {
                                            playAudio()
                                        }
                                    },
                                    containerColor = if (isAudioPlaying) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(64.dp),
                                    elevation = FloatingActionButtonDefaults.elevation(
                                        defaultElevation = 6.dp,
                                        pressedElevation = 12.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isAudioPlaying) {
                                            Icons.Default.Pause
                                        } else {
                                            Icons.Default.PlayArrow
                                        },
                                        contentDescription = if (isAudioPlaying) {
                                            "Pause audio"
                                        } else {
                                            "Play audio"
                                        },
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isAudioPlaying) {
                                            "🎵 Playing Audio..."
                                        } else {
                                            "🎧 Listen to Audio Story"
                                        },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { stopAudio() },
                                    enabled = audioPlayer != null,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.size(56.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop",
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    // Video - no bottom controls needed (video has built-in controls)
                }
            }
        }

    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                text = "Story",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Title: ${story.title}",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            //  Media display based on story type
            when (story.type) {
                "Video" -> {
                    // Video Player
                    if (!story.mediaUrl.isNullOrBlank()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            AndroidView(
                                factory = { context ->
                                    VideoView(context).apply {
                                        setVideoURI(Uri.parse(story.mediaUrl))
                                        setMediaController(android.widget.MediaController(context))
                                        requestFocus()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        NoMediaPlaceholder("No video available")
                    }
                }
                "Audio" -> {
                    // Audio visualization or waveform placeholder
                    if (!story.mediaUrl.isNullOrBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AudioFile,
                                    contentDescription = "Audio Story",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(80.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Audio Story",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Use the player controls below to listen",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        NoMediaPlaceholder("No audio available")
                    }

                    // Display reference image if available
                    if (!story.imageUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Story Illustration",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AsyncImage(
                            model = story.imageUrl,
                            contentDescription = "Story illustration",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                else -> {
                    // Text story - show reference image
                    if (!story.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = story.imageUrl,
                            contentDescription = "Story image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        NoMediaPlaceholder("No image available")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Description Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Summary",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = story.description,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Translation indicator
            if (isShowingTranslation) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Translated to $selectedLanguage",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { resetToOriginal() }) {
                            Text("Show Original", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Full Narration
            Text(
                text = displayNarration,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Justify
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Metadata Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Story Information",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    MetadataRow(
                        label = "Type:",
                        value = story.type
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!story.region.isNullOrBlank()) {
                        MetadataRow(
                            label = "Region:",
                            value = story.region
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (!story.language.isNullOrBlank()) {
                        MetadataRow(
                            label = "Language:",
                            value = story.language
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (story.tags.isNotEmpty()) {
                        Text(
                            text = "Tags:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            story.tags.take(5).forEach { tag ->
                                TagChipSmall(tag)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Translation Dialog
    if (showTranslationDialog) {
        AlertDialog(
            onDismissRequest = { showTranslationDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Translate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translate Story")
                }
            },
            text = {
                Column {
                    Text("Choose a language to translate this story:")
                    Spacer(modifier = Modifier.height(16.dp))

                    val languages = listOf("English", "Bahasa Malaysia", "Mandarin", "Tamil")
                    languages.forEach { language ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedLanguage == language,
                                onClick = { selectedLanguage = language }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(language)
                        }
                    }

                    if (isTranslating) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Downloading translation model...", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { translateText(selectedLanguage) },
                    enabled = !isTranslating
                ) {
                    Text("Translate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTranslationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

//  No media placeholder
@Composable
fun NoMediaPlaceholder(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.HideImage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun SpeedButton(
    speed: Float,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(80.dp)
            .height(44.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (isSelected) 4.dp else 0.dp
        )
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TagChipSmall(tag: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = tag,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}