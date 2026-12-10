package com.example.ceritakita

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.ceritakita.utils.AnonymousUserHelper
import com.example.ceritakita.components.UpgradeAccountDialog

/**
 * ✅ IMPROVED: Shows comics directly on landing page (like Home page design)
 * No need to click "Browse Comics" to see existing comics
 *
 * ✅ SECURITY: Anonymous users cannot create AI comics (expensive API calls)
 * Shows upgrade dialog encouraging account creation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIComicScreen(
    onNavigateToRegister: () -> Unit = {},
    onCreateNew: () -> Unit,
    onComicClick: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var comics by remember { mutableStateOf<List<AIComic>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showUpgradeDialog by remember { mutableStateOf(false) }

    // Load comics on screen load
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val snapshot = db.collection("ai_comics")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get()
                    .await()

                comics = snapshot.documents.mapNotNull { doc ->
                    try {
                        AIComic(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            authorId = doc.getString("authorId") ?: "",
                            authorName = doc.getString("authorName") ?: "",
                            timestamp = doc.getTimestamp("timestamp"),
                            style = doc.getString("style") ?: "",
                            storyText = doc.getString("storyText") ?: "",
                            panels = (doc.get("panels") as? List<Map<String, Any>>)?.map { panelMap ->
                                ComicPanelData(
                                    order = (panelMap["order"] as? Long)?.toInt() ?: 0,
                                    sceneText = panelMap["sceneText"] as? String ?: "",
                                    imageUrl = panelMap["imageUrl"] as? String ?: "",
                                    caption = panelMap["caption"] as? String ?: ""
                                )
                            } ?: emptyList(),
                            thumbnailUrl = doc.getString("thumbnailUrl") ?: ""
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("ImprovedAIComic", "Error parsing comic", e)
                        null
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ImprovedAIComic", "Error loading comics", e)
                errorMessage = "Failed to load comics. Please check your connection."
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header with Create Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "AI Comic Creation",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Transform folklore stories into visual comics",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // UPDATED: Create New Comic Button with Anonymous Check
        Button(
            onClick = {
                // ✅ CHECK: Is user anonymous?
                if (AnonymousUserHelper.isAnonymous()) {
                    showUpgradeDialog = true
                    return@Button
                }

                // User is registered, proceed to create comic
                onCreateNew()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Create New Comic",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Comics List Section
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (errorMessage != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            // Retry loading comics
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                try {
                                    val db = FirebaseFirestore.getInstance()
                                    val snapshot = db.collection("ai_comics")
                                        .orderBy("timestamp", Query.Direction.DESCENDING)
                                        .get()
                                        .await()

                                    comics = snapshot.documents.mapNotNull { doc ->
                                        try {
                                            AIComic(
                                                id = doc.id,
                                                title = doc.getString("title") ?: "",
                                                authorId = doc.getString("authorId") ?: "",
                                                authorName = doc.getString("authorName") ?: "",
                                                timestamp = doc.getTimestamp("timestamp"),
                                                style = doc.getString("style") ?: "",
                                                storyText = doc.getString("storyText") ?: "",
                                                panels = (doc.get("panels") as? List<Map<String, Any>>)?.map { panelMap ->
                                                    ComicPanelData(
                                                        order = (panelMap["order"] as? Long)?.toInt() ?: 0,
                                                        sceneText = panelMap["sceneText"] as? String ?: "",
                                                        imageUrl = panelMap["imageUrl"] as? String ?: "",
                                                        caption = panelMap["caption"] as? String ?: ""
                                                    )
                                                } ?: emptyList(),
                                                thumbnailUrl = doc.getString("thumbnailUrl") ?: ""
                                            )
                                        } catch (e: Exception) {
                                            android.util.Log.e("ImprovedAIComic", "Error parsing comic", e)
                                            null
                                        }
                                    }
                                    isLoading = false
                                } catch (e: Exception) {
                                    android.util.Log.e("ImprovedAIComic", "Error loading comics", e)
                                    errorMessage = "Failed to load comics. Please check your connection."
                                    isLoading = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry")
                    }
                }
            }
        } else if (comics.isEmpty()) {
            // Empty State
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Comics Yet",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Create your first AI-powered folklore comic!",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Comics List (Like Home Page)
            Text(
                text = "AI Comics (${comics.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(comics) { comic ->
                    ImprovedComicCard(
                        comic = comic,
                        onClick = { onComicClick(comic.id) }
                    )
                }
            }
        }
    }

    // UPGRADE DIALOG: Shown when anonymous user tries to create comic
    if (showUpgradeDialog) {
        UpgradeAccountDialog(
            featureName = "AI Comic Generation",
            onDismiss = { showUpgradeDialog = false },
            onCreateAccount = {
                showUpgradeDialog = false
                onNavigateToRegister()
            }
        )
    }
}

/**
 * ✅ IMPROVED: Comic card with better layout (similar to story cards)
 */
@Composable
fun ImprovedComicCard(
    comic: AIComic,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Thumbnail
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(comic.thumbnailUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Comic thumbnail",
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Comic Info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
            ) {
                Text(
                    text = comic.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "by ${comic.authorName}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Style Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = comic.style,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Panel Count
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${comic.panels.size} panels",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "View",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}