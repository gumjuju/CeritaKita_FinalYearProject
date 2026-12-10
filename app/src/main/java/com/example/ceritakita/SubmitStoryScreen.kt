package com.example.ceritakita

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import com.example.ceritakita.utils.InputValidator
import com.example.ceritakita.utils.ValidationResult
import com.example.ceritakita.components.ValidatedTextField
import com.example.ceritakita.components.ValidatedTagField
@Composable
fun SubmitStoryScreen(
    onSubmitSuccess: () -> Unit = {}
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var narration by remember { mutableStateOf("") }
    var storyType by remember { mutableStateOf("Text") }
    var tags by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }

    //  UPDATED: Separate URIs for reference image and multimedia
    var referenceImageUri by remember { mutableStateOf<Uri?>(null) }
    var multimediaUri by remember { mutableStateOf<Uri?>(null) }

    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    //  UPDATED: Separate pickers for image and multimedia
    val referenceImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            // Validate image file size (max 5MB for reference images)
            val fileSize = getFileSize(context, uri)
            if (fileSize > 5 * 1024 * 1024) {
                errorMessage = "Reference image too large! Please choose an image under 5MB."
                return@rememberLauncherForActivityResult
            }
            referenceImageUri = uri
            errorMessage = null
        }
    }

    val multimediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            //  Validate file size based on type
            val fileSize = getFileSize(context, uri)
            val maxSize = when (storyType) {
                "Audio" -> 10 * 1024 * 1024 // 10MB for audio
                "Video" -> 50 * 1024 * 1024 // 50MB for video
                else -> 5 * 1024 * 1024 // 5MB for images
            }

            if (fileSize > maxSize) {
                errorMessage = "File too large! Max size: ${maxSize / (1024 * 1024)}MB for $storyType"
                return@rememberLauncherForActivityResult
            }

            multimediaUri = uri
            errorMessage = null
        }
    }

    fun resetForm() {
        title = ""
        description = ""
        narration = ""
        storyType = "Text"
        tags = ""
        language = ""
        region = ""
        referenceImageUri = null
        multimediaUri = null
        errorMessage = null
        uploadProgress = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Submit Story", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        ValidatedTextField(
            value = title,
            onValueChange = { title = it },
            label = "Title",
            maxLength = 100,
            placeholder = "Enter story title",
            validator = InputValidator::validateTitle,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        StoryTypeDropdown(
            selected = storyType,
            onSelectedChange = {
                storyType = it
                // Reset multimedia when type changes
                multimediaUri = null
            },
            enabled = !isUploading
        )
        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description (Summary)",
            maxLength = 500,
            minLines = 2,
            maxLines = 3,
            placeholder = "e.g., A heroic tale of...",
            validator = InputValidator::validateDescription,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = narration,
            onValueChange = { narration = it },
            label = "Full Story",
            maxLength = 10000,
            minLines = 8,
            maxLines = 15,
            placeholder = "Write the complete story here...",
            validator = InputValidator::validateNarration,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        ValidatedTagField(
            value = tags,
            onValueChange = { tags = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = language,
            onValueChange = { language = it },
            label = "Language",
            maxLength = 15,
            placeholder = "e.g., BM, English, Mandarin",
            validator = { input ->
                when {
                    input.isBlank() -> ValidationResult.Success // Optional field
                    input.length > 50 -> ValidationResult.Error("Too long")
                    else -> ValidationResult.Success
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = region,
            onValueChange = { region = it },
            label = "Region",
            maxLength = 20,
            placeholder = "e.g., Selangor, Perak, Johor",
            validator = { input ->
                when {
                    input.isBlank() -> ValidationResult.Success // Optional field
                    input.length > 50 -> ValidationResult.Error("Too long")
                    else -> ValidationResult.Success
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Divider()
        Spacer(Modifier.height(16.dp))

        //  NEW: Reference Image Section (for thumbnail in list)
        Text(
            text = "Reference Image (Thumbnail)",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "This will be shown in the story list",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        Button(
            onClick = { referenceImagePicker.launch("image/*") },
            enabled = !isUploading,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add Reference Image")
        }

        referenceImageUri?.let { uri ->
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Reference image selected: ${uri.lastPathSegment ?: "image.jpg"}",
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { referenceImageUri = null }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            AsyncImage(
                model = uri,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(Modifier.height(24.dp))

        //  NEW: Multimedia Upload Section (conditional based on type)
        if (storyType != "Text") {
            Text(
                text = "Upload ${storyType} File",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (storyType) {
                    "Audio" -> "Upload audio file (Max 10MB) - Formats: MP3, WAV, AAC"
                    "Video" -> "Upload video file (Max 50MB) - Formats: MP4, MKV, AVI"
                    else -> "Upload media file"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val mimeType = when (storyType) {
                        "Audio" -> "audio/*"
                        "Video" -> "video/*"
                        else -> "*/*"
                    }
                    multimediaPicker.launch(mimeType)
                },
                enabled = !isUploading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = when (storyType) {
                        "Audio" -> Icons.Default.AudioFile
                        "Video" -> Icons.Default.VideoLibrary
                        else -> Icons.Default.Upload
                    },
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text("Add $storyType File")
            }

            multimediaUri?.let { uri ->
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "$storyType file selected",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                uri.lastPathSegment ?: "file",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val fileSize = getFileSize(context, uri)
                            Text(
                                "Size: ${formatFileSize(fileSize)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { multimediaUri = null }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        //  IMPROVED: Error Message Display
        if (errorMessage != null) {
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { errorMessage = null }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        //  IMPROVED: Upload Progress Display
        if (isUploading) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = uploadProgress,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                //  STEP 1: Validate all inputs FIRST
                val validation = InputValidator.validateStorySubmission(
                    title = title,
                    description = description,
                    narration = narration,
                    tags = tags
                )

                if (validation is ValidationResult.Error) {
                    errorMessage = validation.message
                    return@Button
                }

                //  STEP 2: Sanitize inputs (remove HTML, SQL characters)
                val title = InputValidator.sanitizeInput(title)
                val description = InputValidator.sanitizeInput(description)
                val narration = InputValidator.sanitizeInput(narration)

                //  STEP 3: Check multimedia requirements
                if (storyType != "Text" && multimediaUri == null) {
                    errorMessage = "Please upload a $storyType file for this story type"
                    return@Button
                }

                isUploading = true
                errorMessage = null

                // Upload reference image first
                uploadProgress = "Uploading reference image..."

                if (referenceImageUri != null) {
                    uploadToCloudinary(context, referenceImageUri!!, "image") { imageUrl ->
                        if (imageUrl != null) {
                            // If multimedia exists, upload it
                            if (multimediaUri != null) {
                                uploadProgress = "Uploading $storyType file..."

                                val resourceType = when (storyType) {
                                    "Video" -> "video"
                                    "Audio" -> "video" // Cloudinary uses 'video' for audio too
                                    else -> "image"
                                }

                                uploadToCloudinary(context, multimediaUri!!, resourceType) { mediaUrl ->
                                    if (mediaUrl != null) {
                                        uploadProgress = "Saving to database..."
                                        saveToFirestore(
                                            context, title, description, narration, storyType,
                                            tags, language, region, imageUrl, mediaUrl,
                                            onSuccess = {
                                                isUploading = false
                                                resetForm()
                                                onSubmitSuccess()
                                            },
                                            onFailure = {
                                                isUploading = false
                                                errorMessage = "Failed to save story. Please try again."
                                            }
                                        )
                                    } else {
                                        isUploading = false
                                        errorMessage = "$storyType upload failed. Please check your internet and try again."
                                    }
                                }
                            } else {
                                // Text story - no multimedia
                                uploadProgress = "Saving to database..."
                                saveToFirestore(
                                    context, title, description, narration, storyType,
                                    tags, language, region, imageUrl, null,
                                    onSuccess = {
                                        isUploading = false
                                        resetForm()
                                        onSubmitSuccess()
                                    },
                                    onFailure = {
                                        isUploading = false
                                        errorMessage = "Failed to save story. Please try again."
                                    }
                                )
                            }
                        } else {
                            isUploading = false
                            errorMessage = "Image upload failed. Please check your internet and try again."
                        }
                    }
                } else {
                    // No reference image - just upload multimedia or text story
                    if (multimediaUri != null) {
                        uploadProgress = "Uploading $storyType file..."

                        val resourceType = when (storyType) {
                            "Video" -> "video"
                            "Audio" -> "video"
                            else -> "image"
                        }

                        uploadToCloudinary(context, multimediaUri!!, resourceType) { mediaUrl ->
                            if (mediaUrl != null) {
                                uploadProgress = "Saving to database..."
                                saveToFirestore(
                                    context, title, description, narration, storyType,
                                    tags, language, region, null, mediaUrl,
                                    onSuccess = {
                                        isUploading = false
                                        resetForm()
                                        onSubmitSuccess()
                                    },
                                    onFailure = {
                                        isUploading = false
                                        errorMessage = "Failed to save story. Please try again."
                                    }
                                )
                            } else {
                                isUploading = false
                                errorMessage = "$storyType upload failed. Please check your internet and try again."
                            }
                        }
                    } else {
                        // Text story with no files
                        uploadProgress = "Saving to database..."
                        saveToFirestore(
                            context, title, description, narration, storyType,
                            tags, language, region, null, null,
                            onSuccess = {
                                isUploading = false
                                resetForm()
                                onSubmitSuccess()
                            },
                            onFailure = {
                                isUploading = false
                                errorMessage = "Failed to save story. Please try again."
                            }
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isUploading &&
                    title.isNotBlank() &&
                    description.isNotBlank() &&
                    narration.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (isUploading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Uploading...")
            } else {
                Icon(Icons.Default.Upload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Spacer(Modifier.height(30.dp))
                Text("Submit Story")
            }
        }

        if (!isUploading && (title.isBlank() || description.isBlank() || narration.isBlank())) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Please fill in Title, Description, and Full Story to submit",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(32.dp))
    }
}

//  NEW: Helper function to get file size
fun getFileSize(context: Context, uri: Uri): Long {
    return try {
        context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: 0L
    } catch (e: Exception) {
        0L
    }
}

//  NEW: Helper function to format file size
fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "${bytes / (1024 * 1024)} MB"
    }
}

//  UPDATED: Cloudinary upload with resource type parameter
fun uploadToCloudinary(
    context: Context,
    fileUri: Uri,
    resourceType: String = "image", // "image", "video", "raw"
    onComplete: (String?) -> Unit
) {
    try {
        val inputStream = context.contentResolver.openInputStream(fileUri)
        val bytes = inputStream?.readBytes()
        inputStream?.close()

        if (bytes == null) {
            Log.e("Cloudinary", "Failed to read file bytes")
            (context as? Activity)?.runOnUiThread {
                Toast.makeText(context, "Failed to read file", Toast.LENGTH_SHORT).show()
            }
            onComplete(null)
            return
        }

        val mimeType = context.contentResolver.getType(fileUri) ?: "application/octet-stream"
        val requestBody = RequestBody.create(mimeType.toMediaTypeOrNull(), bytes)

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", fileUri.lastPathSegment ?: "file", requestBody)
            .addFormDataPart("upload_preset", "Story Submit")
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/dw0l31gpt/$resourceType/upload")
            .post(multipart)
            .build()

        val client = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                (context as? Activity)?.runOnUiThread {
                    onComplete(null)
                    Toast.makeText(context, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                try {
                    if (response.isSuccessful && responseBody != null) {
                        val json = JSONObject(responseBody)
                        val url = json.getString("secure_url")
                        (context as? Activity)?.runOnUiThread {
                            onComplete(url)
                        }
                    } else {
                        (context as? Activity)?.runOnUiThread {
                            onComplete(null)
                            Toast.makeText(context, "Upload failed: ${response.code}", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    (context as? Activity)?.runOnUiThread {
                        onComplete(null)
                        Toast.makeText(context, "Upload error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    response.close()
                }
            }
        })
    } catch (e: Exception) {
        (context as? Activity)?.runOnUiThread {
            Toast.makeText(context, "File error: ${e.message}", Toast.LENGTH_LONG).show()
        }
        onComplete(null)
    }
}

//  UPDATED: Save to Firestore with mediaUrl parameter
fun saveToFirestore(
    context: Context,
    title: String,
    desc: String,
    narration: String,
    type: String,
    tags: String,
    lang: String,
    region: String,
    imageUrl: String?, // Reference image (thumbnail)
    mediaUrl: String?, // Actual multimedia file (audio/video)
    onSuccess: () -> Unit,
    onFailure: () -> Unit
) {
    val db = Firebase.firestore
    val story = hashMapOf(
        "title" to title,
        "description" to desc,
        "narration" to narration,
        "type" to type,
        "tags" to tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        "language" to lang,
        "region" to region,
        "imageUrl" to imageUrl, // Reference image
        "mediaUrl" to mediaUrl, // Multimedia file
        "createdAt" to Timestamp.now()
    )

    db.collection("stories")
        .add(story)
        .addOnSuccessListener { documentReference ->
            Log.d("Firestore", "Story added with ID: ${documentReference.id}")

            (context as? Activity)?.runOnUiThread {
                Toast.makeText(
                    context,
                    "Story submitted successfully!",
                    Toast.LENGTH_LONG
                ).show()
            }

            onSuccess()
        }
        .addOnFailureListener { exception ->
            Log.w("Firestore", "Error adding story", exception)

            (context as? Activity)?.runOnUiThread {
                Toast.makeText(
                    context,
                    "Failed to submit story: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }

            onFailure()
        }
}

@Composable
fun StoryTypeDropdown(
    selected: String,
    onSelectedChange: (String) -> Unit,
    enabled: Boolean = true
) {
    val options = listOf("Text", "Audio", "Video")
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            label = { Text("Story Type") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { expanded = !expanded },
            readOnly = true,
            enabled = enabled,
            trailingIcon = {
                IconButton(
                    onClick = { expanded = !expanded },
                    enabled = enabled
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                        contentDescription = "Dropdown"
                    )
                }
            }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (option) {
                                    "Audio" -> Icons.Default.AudioFile
                                    "Video" -> Icons.Default.VideoLibrary
                                    else -> Icons.Default.Article
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(option)
                        }
                    },
                    onClick = {
                        onSelectedChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}