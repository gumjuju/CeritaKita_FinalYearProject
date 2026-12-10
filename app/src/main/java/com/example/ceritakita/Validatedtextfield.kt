package com.example.ceritakita.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ceritakita.utils.InputValidator
import com.example.ceritakita.utils.ValidationResult

/**
 * Simple Validated Text Field with Character Counter
 * Shows "0/100" style counter and basic validation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValidatedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxLength: Int,
    minLines: Int = 1,
    maxLines: Int = 1,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    validator: (String) -> ValidationResult = { ValidationResult.Success },
    modifier: Modifier = Modifier
) {
    var validationError by remember { mutableStateOf<String?>(null) }

    // Validate on change
    LaunchedEffect(value) {
        val result = validator(value)
        validationError = result.errorMessage
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { newValue ->
                // Prevent typing beyond max length
                if (newValue.length <= maxLength) {
                    onValueChange(newValue)
                }
            },
            label = { Text(label) },
            placeholder = {
                Text(
                    placeholder.ifEmpty { "Enter $label..." },
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = minLines,
            maxLines = maxLines,
            isError = false,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp)
        )

        // Character counter and error message row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Error message or empty space
            Text(
                text = validationError ?: "",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.weight(1f)
            )

            // Character counter (simple gray text)
            Text(
                text = "${value.length}/$maxLength",
                style = TextStyle(
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

/**
 * Simple Tag Input Field
 * For comma-separated tags with basic validation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValidatedTagField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tags = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val tagCount = tags.size
    val isValid = tagCount <= InputValidator.TAG_MAX_COUNT

    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("Tags") },
            placeholder = {
                Text(
                    "folklore, Malaysian, legend (comma-separated)",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            isError = !isValid,
            shape = RoundedCornerShape(12.dp),
            supportingText = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Separate tags with commas",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = "$tagCount/${InputValidator.TAG_MAX_COUNT}",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = if (isValid) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    )
                }
            }
        )

        // Display tags as chips
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.take(5).forEach { tag ->
                    SuggestionChip(
                        onClick = { },
                        label = {
                            Text(
                                tag,
                                style = TextStyle(fontSize = 12.sp)
                            )
                        }
                    )
                }
                if (tags.size > 5) {
                    Text(
                        "+${tags.size - 5} more",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

/**
 * Simple Name Field for Profile
 */
@Composable
fun ValidatedNameField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "Full Name",
    modifier: Modifier = Modifier
) {
    ValidatedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        maxLength = InputValidator.NAME_MAX_LENGTH,
        placeholder = "Enter your full name",
        keyboardType = KeyboardType.Text,
        validator = InputValidator::validateName,
        modifier = modifier
    )
}