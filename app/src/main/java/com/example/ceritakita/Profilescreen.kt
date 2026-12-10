package com.example.ceritakita

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ceritakita.utils.SecureLog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import androidx.core.net.toUri
import com.example.ceritakita.utils.InputValidator
import com.example.ceritakita.utils.ValidationResult


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSaveChanges: () -> Unit
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = Firebase.firestore
    val currentUser = auth.currentUser

    //  CHECK: Is user anonymous?
    val isAnonymous = currentUser?.isAnonymous == true

    var name by remember { mutableStateOf(currentUser?.displayName ?: "Guest User") }
    var email by remember { mutableStateOf(currentUser?.email ?: "Not available") }
    var dateOfBirth by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Malaysia") }
    var photoUrl by remember { mutableStateOf(currentUser?.photoUrl?.toString() ?: "") }
    var showCountryDropdown by remember { mutableStateOf(false) }
    var showPhotoDialog by remember { mutableStateOf(false) }
    var showEmailInfo by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }

    //  LOAD user profile from Firestore on screen open (skip for anonymous)
    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null && !isAnonymous) {
            isLoading = true
            db.collection("users")
                .document(currentUser.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        name = document.getString("name") ?: currentUser.displayName ?: "User"
                        dateOfBirth = document.getString("dateOfBirth") ?: ""
                        country = document.getString("country") ?: "Malaysia"
                        photoUrl = document.getString("photoUrl") ?: currentUser.photoUrl?.toString() ?: ""

                        SecureLog.d("ProfileScreen", "Profile loaded")
                    }
                    isLoading = false
                }
                .addOnFailureListener { e ->
                    Log.e("ProfileScreen", "Failed to load profile", e)
                    isLoading = false
                    Toast.makeText(context, "Failed to load profile data", Toast.LENGTH_SHORT).show()
                }
        }
    }

    //  SAVE user profile to Firestore
    fun saveProfileToFirestore() {
        if (currentUser == null) {
            Toast.makeText(context, "Not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        //  BLOCK: Anonymous users cannot save
        if (isAnonymous) {
            Toast.makeText(context, "Guest users cannot edit profile. Please create an account.", Toast.LENGTH_LONG).show()
            return
        }

        //  VALIDATE name before saving
        val nameValidation = InputValidator.validateName(name)
        if (nameValidation is ValidationResult.Error) {
            Toast.makeText(context, nameValidation.message, Toast.LENGTH_SHORT).show()
            return
        }

        //  SANITIZE name
        val cleanName = InputValidator.sanitizeInput(name)

        isSaving = true

        val userProfile = hashMapOf(
            "userId" to currentUser.uid,
            "name" to cleanName,
            "email" to email,
            "dateOfBirth" to dateOfBirth,
            "country" to country,
            "photoUrl" to photoUrl,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("users")
            .document(currentUser.uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Update existing profile
                    db.collection("users")
                        .document(currentUser.uid)
                        .update(userProfile as Map<String, Any>)
                        .addOnSuccessListener {
                            isSaving = false

                            // Also update Firebase Auth profile
                            val profileUpdates = UserProfileChangeRequest.Builder()
                                .setDisplayName(cleanName)
                                .setPhotoUri(if (photoUrl.isNotBlank()) photoUrl.toUri() else null)
                                .build()

                            currentUser.updateProfile(profileUpdates)

                            SecureLog.d("ProfileScreen", "Profile updated")
                            Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                            onSaveChanges()
                        }
                        .addOnFailureListener { e ->
                            isSaving = false
                            Log.e("ProfileScreen", "Failed to update", e)
                            Toast.makeText(context, "Failed to update profile", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    // Create new profile
                    userProfile["createdAt"] = FieldValue.serverTimestamp()

                    db.collection("users")
                        .document(currentUser.uid)
                        .set(userProfile)
                        .addOnSuccessListener {
                            isSaving = false

                            // Also update Firebase Auth profile
                            val profileUpdates = UserProfileChangeRequest.Builder()
                                .setDisplayName(cleanName)
                                .setPhotoUri(if (photoUrl.isNotBlank()) photoUrl.toUri() else null)
                                .build()

                            currentUser.updateProfile(profileUpdates)

                            SecureLog.d("ProfileScreen", "Profile created")
                            Toast.makeText(context, "Profile saved!", Toast.LENGTH_SHORT).show()
                            onSaveChanges()
                        }
                        .addOnFailureListener { e ->
                            isSaving = false
                            Log.e("ProfileScreen", "Failed to create", e)
                            Toast.makeText(context, "Failed to save profile", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                isSaving = false
                Log.e("ProfileScreen", "Database error", e)
                Toast.makeText(context, "Database error", Toast.LENGTH_SHORT).show()
            }
    }

    // Southeast Asian countries list
    val southeastAsianCountries = listOf(
        "Brunei", "Cambodia", "Indonesia", "Laos", "Malaysia",
        "Myanmar", "Philippines", "Singapore", "Thailand",
        "Timor-Leste", "Vietnam"
    )

    //  CLOUDINARY IMAGE PICKER (disabled for anonymous)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && !isAnonymous) {
            isUploadingPhoto = true
            showPhotoDialog = false

            uploadProfilePhotoToCloudinary(context, uri) { cloudinaryUrl ->
                isUploadingPhoto = false

                if (cloudinaryUrl != null) {
                    photoUrl = cloudinaryUrl
                    Toast.makeText(
                        context,
                        "Photo uploaded! Click 'Save changes' to update profile.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "Failed to upload photo. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Edit Profile",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Loading profile...",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                //  WARNING: Show warning for anonymous users
                if (isAnonymous) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Guest mode: Profile editing is disabled. Create an account to edit your profile.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                //  Profile Picture (disabled for anonymous)
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.clickable(enabled = !isAnonymous) {
                        if (!isUploadingPhoto && !isSaving) {
                            showPhotoDialog = true
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUploadingPhoto) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        } else if (photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Profile Picture",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.login_logo),
                                contentDescription = "Profile Picture",
                                modifier = Modifier.size(100.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    // Camera Icon (hidden for anonymous)
                    if (!isUploadingPhoto && !isAnonymous) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Change Photo",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!isAnonymous) {
                    Text(
                        text = if (isUploadingPhoto) "Uploading to Cloudinary..." else "Tap to change photo",
                        fontSize = 12.sp,
                        color = if (isUploadingPhoto) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                //  Name Field (disabled for anonymous)
                Text(
                    text = "Name",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isAnonymous && !isSaving && !isUploadingPhoto,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Email Field (Read-only)
                Text(
                    text = "Email",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    singleLine = true,
                    trailingIcon = {
                        if (!isAnonymous) {
                            IconButton(onClick = { showEmailInfo = true }) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Email Info",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )

                if (!isAnonymous) {
                    Text(
                        text = "Email cannot be changed directly. Contact support to update.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Password Field (Read-only)
                Text(
                    text = "Password",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = if (isAnonymous) "Not available" else "••••••••••••",
                    onValueChange = { },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    singleLine = true
                )

                if (!isAnonymous) {
                    Text(
                        text = "To change password, use 'Forgot Password' on login screen.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Date of Birth (disabled for anonymous)
                Text(
                    text = "Date of Birth",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = { dateOfBirth = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    placeholder = { Text("DD/MM/YYYY") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    singleLine = true,
                    enabled = !isAnonymous && !isSaving && !isUploadingPhoto
                )

                if (!isAnonymous) {
                    Text(
                        text = "Format: DD/MM/YYYY (e.g., 21/04/2003)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Country/Region (disabled for anonymous)
                Text(
                    text = "Country/Region",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = showCountryDropdown && !isAnonymous,
                    onExpandedChange = {
                        if (!isSaving && !isUploadingPhoto && !isAnonymous) {
                            showCountryDropdown = !showCountryDropdown
                        }
                    }
                ) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        trailingIcon = {
                            if (!isAnonymous) {
                                Icon(
                                    imageVector = if (showCountryDropdown) Icons.Default.ArrowDropUp
                                    else Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Country"
                                )
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        singleLine = true,
                        enabled = !isAnonymous && !isSaving && !isUploadingPhoto
                    )

                    if (!isAnonymous) {
                        ExposedDropdownMenu(
                            expanded = showCountryDropdown,
                            onDismissRequest = { showCountryDropdown = false }
                        ) {
                            southeastAsianCountries.forEach { countryOption ->
                                DropdownMenuItem(
                                    text = { Text(countryOption) },
                                    onClick = {
                                        country = countryOption
                                        showCountryDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (!isAnonymous) {
                    Text(
                        text = "Southeast Asian countries only",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                //  Save Changes Button (hidden for anonymous)
                if (!isAnonymous) {
                    Button(
                        onClick = { saveProfileToFirestore() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        enabled = !isSaving && !isUploadingPhoto && name.isNotBlank()
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving...")
                        } else {
                            Text(
                                text = "Save changes",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Photo Options Dialog (disabled for anonymous)
    if (showPhotoDialog && !isAnonymous) {
        Dialog(onDismissRequest = { showPhotoDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Photo,
                        contentDescription = "Change Photo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Change Profile Photo",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Choose a photo from your gallery",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            imagePickerLauncher.launch("image/*")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Select from Gallery",
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(
                        onClick = { showPhotoDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Email Info Dialog
    if (showEmailInfo && !isAnonymous) {
        AlertDialog(
            onDismissRequest = { showEmailInfo = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = "Email",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Email Cannot Be Changed",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "For security reasons, your email address cannot be changed directly in the app.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "To update your email address:",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Contact our support team at ceritakita@gmail.com",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• Include your current email and new email address",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• We'll verify your identity and update it for you",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showEmailInfo = false }
                ) {
                    Text(
                        "Got it",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

//  CLOUDINARY UPLOAD FUNCTION
fun uploadProfilePhotoToCloudinary(
    context: Context,
    fileUri: Uri,
    onComplete: (String?) -> Unit
) {
    try {
        val inputStream = context.contentResolver.openInputStream(fileUri)
        val bytes = inputStream?.readBytes()
        inputStream?.close()

        if (bytes == null) {
            Log.e("ProfilePhoto", "Failed to read file bytes")
            (context as? Activity)?.runOnUiThread {
                Toast.makeText(context, "Failed to read image file", Toast.LENGTH_SHORT).show()
            }
            onComplete(null)
            return
        }

        val requestBody = RequestBody.create("image/jpeg".toMediaTypeOrNull(), bytes)

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "profile.jpg", requestBody)
            .addFormDataPart("upload_preset", "Story Submit")
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/dw0l31gpt/image/upload")
            .post(multipart)
            .build()

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                (context as? Activity)?.runOnUiThread {
                    onComplete(null)
                    Toast.makeText(context, "Network error: Check internet connection", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                try {
                    if (response.isSuccessful && responseBody != null) {
                        val json = JSONObject(responseBody)
                        val url = json.getString("secure_url")

                        SecureLog.d("ProfilePhoto", "Profile photo uploaded successfully")

                        (context as? Activity)?.runOnUiThread {
                            onComplete(url)
                        }
                    } else {
                        Log.e("ProfilePhoto", "Upload failed: ${response.code}")
                        (context as? Activity)?.runOnUiThread {
                            onComplete(null)
                            Toast.makeText(context, "Image upload failed", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("ProfilePhoto", "Response parsing error", e)
                    (context as? Activity)?.runOnUiThread {
                        onComplete(null)
                        Toast.makeText(context, "Response parsing error", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    response.close()
                }
            }
        })
    } catch (e: Exception) {
        Log.e("ProfilePhoto", "Upload preparation error", e)
        (context as? Activity)?.runOnUiThread {
            Toast.makeText(context, "Upload preparation error", Toast.LENGTH_LONG).show()
        }
        onComplete(null)
    }
}