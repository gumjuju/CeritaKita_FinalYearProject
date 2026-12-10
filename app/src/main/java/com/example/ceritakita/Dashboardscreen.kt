package com.example.ceritakita

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import android.content.Context
import androidx.compose.ui.draw.clip

@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val db = Firebase.firestore

    var stories by remember { mutableStateOf<List<FolkloreItem>>(emptyList()) }
    var aiComicCount by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var recentlyViewedStories by remember { mutableStateOf<List<FolkloreItem>>(emptyList()) }

    // Load recently viewed stories from SharedPreferences
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("ceritakita_prefs", Context.MODE_PRIVATE)
        val viewedStoryIds = prefs.getStringSet("recently_viewed_stories", setOf()) ?: setOf()

        // Convert Set to List to maintain order
        val viewedIdsList = viewedStoryIds.toList()

        // Fetch stories from Firestore
        db.collection("stories")
            .addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) {
                    isLoading = false
                    return@addSnapshotListener
                }

                stories = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FolkloreItem::class.java)
                }

                // Filter and order recently viewed stories
                recentlyViewedStories = viewedIdsList
                    .mapNotNull { id -> stories.find { it.title == id } }
                    .take(10) // Show last 10 viewed stories

                isLoading = false
            }

        // Fetch AI Comic count
        db.collection("ai_comics")
            .addSnapshotListener { snapshot, e ->
                if (e == null && snapshot != null) {
                    aiComicCount = snapshot.size()
                }
            }
    }

    // Calculate analytics
    val analytics = remember(stories) {
        calculateAnalytics(stories)
    }

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Dashboard & Analytics",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        //  UPDATED: Overview Cards with AI Comics
        item {
            OverviewSection(
                analytics = analytics,
                aiComicCount = aiComicCount
            )
        }

        // Content Type Distribution
        item {
            ContentTypeCard(analytics.typeDistribution)
        }

        //  FIXED: Regional Distribution with Better Colors
        item {
            RegionalDistributionPieCard(analytics.regionDistribution)
        }

        // Language Distribution with Bar Chart
        item {
            LanguageDistributionBarCard(analytics.languageDistribution)
        }

        // Popular Tags
        item {
            PopularTagsCard(analytics.popularTags)
        }

        //  UPDATED: Recent Activity shows USER'S viewing history
        item {
            RecentActivityCard(recentlyViewedStories)
        }
    }
}

//  UPDATED: 1x4 layout (single row with 4 cards)
@Composable
fun OverviewSection(
    analytics: DashboardAnalytics,
    aiComicCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OverviewCard(
            title = "Stories",
            value = analytics.totalStories.toString(),
            icon = Icons.Default.Book,
            modifier = Modifier.weight(1f)
        )

        OverviewCard(
            title = "AI Comics",
            value = aiComicCount.toString(),
            icon = Icons.Default.AutoAwesome,
            modifier = Modifier.weight(1f)
        )

        OverviewCard(
            title = "Regions",
            value = analytics.totalRegions.toString(),
            icon = Icons.Default.LocationOn,
            modifier = Modifier.weight(1f)
        )

        OverviewCard(
            title = "Languages",
            value = analytics.totalLanguages.toString(),
            icon = Icons.Default.Language,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun OverviewCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ContentTypeCard(typeDistribution: Map<String, Int>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Content Type Distribution",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            typeDistribution.entries.forEach { (type, count) ->
                ContentTypeItem(type = type, count = count, total = typeDistribution.values.sum())
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun ContentTypeItem(type: String, count: Int, total: Int) {
    val percentage = if (total > 0) (count * 100f / total) else 0f

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = type,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$count (${percentage.toInt()}%)",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = percentage / 100f,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

// ✅ FIXED: Better contrasting colors for pie chart
@Composable
fun RegionalDistributionPieCard(regionDistribution: Map<String, Int>) {
    // ✅ NEW: High contrast colors (no similar greens!)
    val colors = listOf(
        Color(0xFF2196F3), // Bright Blue
        Color(0xFFE91E63), // Pink
        Color(0xFFFF9800), // Orange
        Color(0xFF9C27B0), // Purple
        Color(0xFF4CAF50), // Green (only ONE green!)
        Color(0xFFFF5722), // Deep Orange/Red
        Color(0xFF00BCD4), // Cyan
        Color(0xFFFFEB3B), // Yellow
        Color(0xFF795548), // Brown
        Color(0xFF607D8B), // Blue Grey
        Color(0xFFF44336), // Red
        Color(0xFF3F51B5), // Indigo
        Color(0xFF009688), // Teal
        Color(0xFFCDDC39)  // Lime
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Regional Distribution",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (regionDistribution.isNotEmpty()) {
                // Pie chart
                RegionalPieChart(regionDistribution = regionDistribution, colors = colors)

                Spacer(modifier = Modifier.height(16.dp))

                // Legend with matching colors
                regionDistribution.entries.sortedByDescending { it.value }.forEachIndexed { index, (region, count) ->
                    RegionalLegendItem(region = region, count = count, color = colors[index % colors.size])
                    Spacer(modifier = Modifier.height(4.dp))
                }
            } else {
                Text(
                    text = "No regional data available",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun RegionalPieChart(regionDistribution: Map<String, Int>, colors: List<Color>) {
    val total = regionDistribution.values.sum()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(160.dp)) {
            var startAngle = 0f
            regionDistribution.entries.sortedByDescending { it.value }.forEachIndexed { index, (_, count) ->
                val sweepAngle = (count.toFloat() / total) * 360f
                drawArc(
                    color = colors[index % colors.size],
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true,
                    size = Size(size.width, size.height)
                )
                startAngle += sweepAngle
            }
        }
    }
}

@Composable
fun RegionalLegendItem(region: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = region,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = count.toString(),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun LanguageDistributionBarCard(languageDistribution: Map<String, Int>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Language Distribution",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (languageDistribution.isNotEmpty()) {
                val maxCount = languageDistribution.values.maxOrNull() ?: 1

                languageDistribution.entries.sortedByDescending { it.value }.forEach { (language, count) ->
                    LanguageBarItem(
                        language = language,
                        count = count,
                        maxCount = maxCount
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            } else {
                Text(
                    text = "No language data available",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LanguageBarItem(language: String, count: Int, maxCount: Int) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = language,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = count.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = count.toFloat() / maxCount,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
fun PopularTagsCard(popularTags: List<Pair<String, Int>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Popular Tags",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (popularTags.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(popularTags.take(10)) { (tag, count) ->
                        TagChip(tag = tag, count = count)
                    }
                }
            } else {
                Text(
                    text = "No tags available",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun TagChip(tag: String, count: Int) {
    Text(
        text = "$tag ($count)",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.secondaryContainer,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

//  UPDATED: Shows user's viewing history (top = most recent)
@Composable
fun RecentActivityCard(recentlyViewedStories: List<FolkloreItem>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recently Viewed",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                //  Info icon
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Info",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Stories you've recently opened",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (recentlyViewedStories.isNotEmpty()) {
                recentlyViewedStories.forEachIndexed { index, story ->
                    RecentActivityItem(
                        story = story,
                        position = index + 1
                    )
                    if (index < recentlyViewedStories.size - 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            } else {
                Text(
                    text = "No stories viewed yet. Start exploring!",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun RecentActivityItem(
    story: FolkloreItem,
    position: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        //  Position indicator
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = position.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Icon(
            imageVector = when (story.type.lowercase()) {
                "video" -> Icons.Default.PlayArrow
                "audio" -> Icons.Default.VolumeUp
                else -> Icons.Default.Article
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = story.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "${story.type} • ${story.tags.take(2).joinToString(", ")}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Data class for analytics
data class DashboardAnalytics(
    val totalStories: Int,
    val totalRegions: Int,
    val totalLanguages: Int,
    val typeDistribution: Map<String, Int>,
    val regionDistribution: Map<String, Int>,
    val languageDistribution: Map<String, Int>,
    val popularTags: List<Pair<String, Int>>
)

// Helper function to capitalize first letter of each word
fun String.toTitleCase(): String {
    if (this.isBlank()) return this
    return this.trim()
        .lowercase()
        .split(" ")
        .joinToString(" ") { word ->
            if (word.isEmpty()) {
                word
            } else {
                word[0].uppercase() + word.substring(1)
            }
        }
}

fun calculateAnalytics(stories: List<FolkloreItem>): DashboardAnalytics {
    // Content type distribution from Firestore 'type' field
    val typeDistribution = stories.groupingBy { it.type }.eachCount()

    // Regional distribution - normalize capitalization
    val regionDistribution = stories
        .filter { !it.region.isNullOrBlank() }
        .groupingBy { it.region!!.toTitleCase() }
        .eachCount()

    // Language distribution - normalize capitalization
    val languageDistribution = stories
        .filter { !it.language.isNullOrBlank() }
        .groupingBy { it.language!!.toTitleCase() }
        .eachCount()

    // Popular tags - normalize capitalization
    val allTags = stories.flatMap { story ->
        story.tags.map { it.toTitleCase() }
    }
    val popularTags = allTags.groupingBy { it }.eachCount()
        .toList()
        .sortedByDescending { it.second }

    return DashboardAnalytics(
        totalStories = stories.size,
        totalRegions = regionDistribution.size,
        totalLanguages = languageDistribution.size,
        typeDistribution = typeDistribution,
        regionDistribution = regionDistribution,
        languageDistribution = languageDistribution,
        popularTags = popularTags
    )
}

//  NEW: Helper function to track viewed stories
fun trackStoryView(context: Context, storyTitle: String) {
    val prefs = context.getSharedPreferences("ceritakita_prefs", Context.MODE_PRIVATE)
    val currentViewed = prefs.getStringSet("recently_viewed_stories", mutableSetOf())?.toMutableSet() ?: mutableSetOf()

    // Remove if already exists (to move to front)
    currentViewed.remove(storyTitle)

    // Add to front
    val newViewed = mutableSetOf(storyTitle)
    newViewed.addAll(currentViewed)

    // Keep only last 10
    val limitedViewed = newViewed.take(10).toSet()

    // Save
    prefs.edit()
        .putStringSet("recently_viewed_stories", limitedViewed)
        .apply()
}