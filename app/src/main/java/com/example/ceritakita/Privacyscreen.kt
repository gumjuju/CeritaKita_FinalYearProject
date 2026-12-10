package com.example.ceritakita

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Privacy Policy",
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
            // Introduction
            Text(
                text = "CeritaKita",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "CeritaKita is built as a Free app for preserving and sharing Malaysian folklore. This SERVICE is provided at no cost and is intended for use as is.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Information Collection
            SectionTitle("Information Collection and Use")
            SectionContent(
                "For a better experience while using our Service, we may require you to provide certain personally identifiable information, including your email address through Firebase Authentication. " +
                        "This information is securely stored by Firebase and is used solely for authentication purposes.\n\n" +
                        "The app uses the following third-party services that may collect information:\n" +
                        "• Google Firebase (Authentication & Cloud Firestore)\n" +
                        "• Google Play Services"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Data We Collect
            SectionTitle("Data We Collect")
            SectionContent(
                "When you use CeritaKita, we collect:\n" +
                        "• Account Information: Email address, display name (via Firebase Authentication)\n" +
                        "• Story Submissions: Stories you submit, including title, description, images, and metadata\n" +
                        "• Quiz Results: Your quiz scores and progress (stored locally and in Firebase)\n" +
                        "• Usage Data: How you interact with the app to improve our service"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // How We Use Your Data
            SectionTitle("How We Use Your Data")
            SectionContent(
                "We use the collected information to:\n" +
                        "• Provide and maintain our Service\n" +
                        "• Allow you to submit and share Malaysian folklore stories\n" +
                        "• Track your quiz progress and achievements\n" +
                        "• Improve user experience\n" +
                        "• Communicate important updates about the app"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Log Data
            SectionTitle("Log Data")
            SectionContent(
                "In case of an error in the app, we collect Log Data through Firebase Crashlytics. " +
                        "This may include your device's Internet Protocol (IP) address, device name, operating system version, " +
                        "app configuration, time and date of error, and other diagnostic data."
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Security
            SectionTitle("Security")
            SectionContent(
                "We value your trust in providing us with your Personal Information. " +
                        "We use Firebase's industry-standard security measures to protect your data. " +
                        "However, no method of transmission over the internet or electronic storage is 100% secure, " +
                        "and we cannot guarantee absolute security."
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Third-Party Services
            SectionTitle("Third-Party Services")
            SectionContent(
                "CeritaKita uses Firebase services (Google) for:\n" +
                        "• Firebase Authentication: User login and account management\n" +
                        "• Cloud Firestore: Storing stories and user data\n" +
                        "• Firebase Crashlytics: Error reporting and app stability\n\n" +
                        "These services have access to your information only to perform specific tasks on our behalf " +
                        "and are obligated not to disclose or use it for any other purpose."
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Children's Privacy
            SectionTitle("Children's Privacy")
            SectionContent(
                "CeritaKita is suitable for all ages. We do not knowingly collect personally identifiable information " +
                        "from children under 13. If you are a parent or guardian and believe your child has provided us with " +
                        "personal information, please contact us so we can take necessary action."
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Changes to Privacy Policy
            SectionTitle("Changes to This Privacy Policy")
            SectionContent(
                "We may update our Privacy Policy from time to time. We will notify you of any changes by posting " +
                        "the new Privacy Policy in the app. You are advised to review this Privacy Policy periodically."
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Contact
            SectionTitle("Contact Us")
            SectionContent(
                "If you have any questions or suggestions about our Privacy Policy, please contact us at:\n\n" +
                        "Email: ceritakita@gmail.com"
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Last updated: January 13, 2026",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
fun SectionContent(content: String) {
    Text(
        text = content,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurface,
        lineHeight = 20.sp
    )
}