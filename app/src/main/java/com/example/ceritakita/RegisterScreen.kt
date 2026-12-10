package com.example.ceritakita

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ceritakita.utils.EmailValidationResult
import com.example.ceritakita.utils.EnhancedEmailValidator
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.example.ceritakita.utils.InputValidator
import com.example.ceritakita.utils.ValidationResult
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

// Password validation
private fun validatePassword(password: String): Pair<Boolean, List<String>> {
    val errors = mutableListOf<String>()
    if (password.length < 8) errors.add("• At least 8 characters")
    if (!password.any { it.isUpperCase() }) errors.add("• At least one uppercase letter (A-Z)")
    if (!password.any { it.isLowerCase() }) errors.add("• At least one lowercase letter (a-z)")
    if (!password.any { it.isDigit() }) errors.add("• At least one number (0-9)")
    if (!password.any { !it.isLetterOrDigit() }) errors.add("• At least one special character (!@#$%^&*)")
    return Pair(errors.isEmpty(), errors)
}

// Password strength
private fun getPasswordStrength(password: String): Triple<String, Color, Float> {
    if (password.isEmpty()) return Triple("", Color.Gray, 0f)
    var score = 0
    when { password.length >= 12 -> score += 2; password.length >= 8 -> score += 1 }
    if (password.any { it.isUpperCase() }) score++
    if (password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return when {
        score >= 6 -> Triple("Strong", Color(0xFF2E7D32), 1.0f)
        score >= 4 -> Triple("Medium", Color(0xFFF57C00), 0.66f)
        else -> Triple("Weak", Color(0xFFC62828), 0.33f)
    }
}

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onSwitchToLogin: () -> Unit,
    googleSignInClient: GoogleSignInClient
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var agreeToTerms by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPasswordRequirements by remember { mutableStateOf(false) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.result
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            isLoading = true
            auth.signInWithCredential(credential).addOnCompleteListener {
                isLoading = false
                if (it.isSuccessful) onRegisterSuccess() else errorMessage = "Google sign-up failed"
            }
        } catch (e: Exception) {
            isLoading = false
            errorMessage = "Google sign-up error: ${e.message}"
        }
    }

    //  SIMPLE: Registration with email validation (no dialogs)
    fun registerWithEmail() {
        // Step 1: Check empty fields
        if (fullName.isBlank() || email.isBlank() || password.isBlank()) {
            errorMessage = "Please fill in all required fields"
            return
        }

        // Step 2: Name validation (CVE-004)
        val nameValidation = InputValidator.validateName(fullName)
        if (nameValidation is ValidationResult.Error) {
            errorMessage = nameValidation.message
            return
        }
        val cleanName = InputValidator.sanitizeInput(fullName)

        // Step 3: Email validation - SIMPLE (no dialogs!)
        val emailValidation = EnhancedEmailValidator.validateEmail(email)
        if (emailValidation is EmailValidationResult.Error) {
            errorMessage = emailValidation.message  // Just show red error!
            return
        }

        // Step 4: Password validation (CVE-006)
        val (isValid, errors) = validatePassword(password)
        if (!isValid) {
            errorMessage = "Password does not meet requirements:\n${errors.joinToString("\n")}"
            showPasswordRequirements = true
            return
        }

        // Step 5: Terms agreement
        if (!agreeToTerms) {
            errorMessage = "Please agree to Terms and Conditions"
            return
        }

        // Step 6: Firebase registration
        isLoading = true
        errorMessage = null

        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                        isLoading = false
                        Log.d("RegisterScreen", "Registration successful")
                        onRegisterSuccess()
                    }
                } else {
                    isLoading = false
                    errorMessage = when (val exception = task.exception) {
                        is FirebaseAuthUserCollisionException -> "This email is already registered. Please login instead."
                        is FirebaseAuthWeakPasswordException -> "Password is too weak: ${exception.reason}"
                        is FirebaseAuthInvalidCredentialsException -> "Invalid email format"
                        is FirebaseNetworkException -> "Network error. Check your internet connection."
                        is FirebaseAuthException -> when (exception.errorCode) {
                            "ERROR_EMAIL_ALREADY_IN_USE" -> "This email is already registered"
                            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Try again later."
                            else -> "Registration failed: ${exception.message}"
                        }
                        else -> exception?.message ?: "Registration failed"
                    }
                    Log.e("RegisterScreen", "Registration failed", task.exception)
                }
            }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(40.dp))

            Box(
                Modifier.size(150.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Image(painterResource(R.drawable.login_logo), "", Modifier.size(120.dp), contentScale = ContentScale.Fit)
            }

            Spacer(Modifier.height(24.dp))
            Text("Get Started", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                "by creating a free account.",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; errorMessage = null },
                label = { Text("Full name") },
                leadingIcon = { Icon(Icons.Default.Person, null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; errorMessage = null },
                label = { Text("Valid email") },
                leadingIcon = { Icon(Icons.Default.Email, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it; errorMessage = null },
                label = { Text("Phone number") },
                leadingIcon = { Icon(Icons.Default.Phone, null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; errorMessage = null; showPasswordRequirements = it.isNotEmpty() },
                label = { Text("Strong password") },
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                trailingIcon = {
                    IconButton({ passwordVisible = !passwordVisible }) {
                        Icon(if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null)
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = true
            )

            if (password.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                val (label, color, progress) = getPasswordStrength(password)
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(
                            "Password Strength:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = color,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }

            if (showPasswordRequirements) {
                Spacer(Modifier.height(12.dp))
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Password Requirements:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            "At least 8 characters" to (password.length >= 8),
                            "One uppercase letter (A-Z)" to password.any { it.isUpperCase() },
                            "One lowercase letter (a-z)" to password.any { it.isLowerCase() },
                            "One number (0-9)" to password.any { it.isDigit() },
                            "One special character (!@#$%^&*)" to password.any { !it.isLetterOrDigit() }
                        ).forEach { (req, met) ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                Icon(
                                    if (met) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                    null,
                                    tint = if (met) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    req,
                                    fontSize = 12.sp,
                                    color = if (met) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(agreeToTerms, { agreeToTerms = it })
                Spacer(Modifier.width(8.dp))
                Text("I agree to Terms and Conditions", fontSize = 14.sp)
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(12.dp))
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.Warning,
                            null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { registerWithEmail() },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        "Create Account",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 16.sp
                    )
                }

            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = { googleSignInLauncher.launch(googleSignInClient.signInIntent) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(15.dp),
                enabled = !isLoading
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountCircle, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Continue with Google",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.Center) {
                Text(
                    "Already have an account? ",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Sign In",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onSwitchToLogin() }
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}