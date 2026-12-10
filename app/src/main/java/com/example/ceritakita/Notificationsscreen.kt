package com.example.ceritakita

import android.content.Context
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit
) {
    //  FIX: Get context and SharedPreferences
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("ceritakita_settings", Context.MODE_PRIVATE)
    }

    //  FIX: Load saved notification preferences with persistence
    var enableNotifications by remember {
        mutableStateOf(prefs.getBoolean("notifications_enabled", true))
    }
    var newStoriesNotif by remember {
        mutableStateOf(prefs.getBoolean("new_stories_notif", true))
    }
    var quizReminders by remember {
        mutableStateOf(prefs.getBoolean("quiz_reminders", false))
    }
    var communityUpdates by remember {
        mutableStateOf(prefs.getBoolean("community_updates", true))
    }
    var systemUpdates by remember {
        mutableStateOf(prefs.getBoolean("system_updates", true))
    }

    //  FIX: Auto-save when enableNotifications changes
    LaunchedEffect(enableNotifications) {
        prefs.edit().putBoolean("notifications_enabled", enableNotifications).apply()
    }

    //  FIX: Auto-save when newStoriesNotif changes
    LaunchedEffect(newStoriesNotif) {
        prefs.edit().putBoolean("new_stories_notif", newStoriesNotif).apply()
    }

    //  FIX: Auto-save when quizReminders changes
    LaunchedEffect(quizReminders) {
        prefs.edit().putBoolean("quiz_reminders", quizReminders).apply()
    }

    //  FIX: Auto-save when communityUpdates changes
    LaunchedEffect(communityUpdates) {
        prefs.edit().putBoolean("community_updates", communityUpdates).apply()
    }

    //  FIX: Auto-save when systemUpdates changes
    LaunchedEffect(systemUpdates) {
        prefs.edit().putBoolean("system_updates", systemUpdates).apply()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Notifications",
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Header
            Text(
                text = "Manage Notifications",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Choose what notifications you want to receive",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Master Switch
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (enableNotifications) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (enableNotifications) Icons.Default.Notifications
                        else Icons.Default.NotificationsOff,
                        contentDescription = "Notifications",
                        tint = if (enableNotifications) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(32.dp)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Enable Notifications",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (enableNotifications) "All notifications enabled"
                            else "Notifications are turned off",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = enableNotifications,
                        onCheckedChange = { enableNotifications = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                            uncheckedTrackColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Notification Categories
            Text(
                text = "Notification Types",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            // New Stories
            NotificationToggleItem(
                icon = Icons.Default.Book,
                title = "New Stories",
                description = "Get notified when new folklore stories are added",
                enabled = enableNotifications,
                checked = newStoriesNotif && enableNotifications,
                onCheckedChange = { newStoriesNotif = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quiz Reminders
            NotificationToggleItem(
                icon = Icons.Default.Quiz,
                title = "Quiz Reminders",
                description = "Reminders to take quizzes and improve your score",
                enabled = enableNotifications,
                checked = quizReminders && enableNotifications,
                onCheckedChange = { quizReminders = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Community Updates
            NotificationToggleItem(
                icon = Icons.Default.People,
                title = "Community Updates",
                description = "Updates about community contributions and milestones",
                enabled = enableNotifications,
                checked = communityUpdates && enableNotifications,
                onCheckedChange = { communityUpdates = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // System Updates
            NotificationToggleItem(
                icon = Icons.Default.SystemUpdate,
                title = "App Updates",
                description = "Important app updates and new features",
                enabled = enableNotifications,
                checked = systemUpdates && enableNotifications,
                onCheckedChange = { systemUpdates = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Notification Permissions",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Make sure notifications are enabled in your device settings to receive updates.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun NotificationToggleItem(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled && checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                    uncheckedTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    disabledCheckedThumbColor = MaterialTheme.colorScheme.surface,
                    disabledCheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                    disabledUncheckedThumbColor = MaterialTheme.colorScheme.surface,
                    disabledUncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                )
            )
        }
    }
}