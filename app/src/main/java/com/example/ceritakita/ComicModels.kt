package com.example.ceritakita

import com.google.firebase.Timestamp

/**
 * Main comic data model stored in Firestore
 */
data class AIComic(
    val id: String = "",
    val title: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val timestamp: Timestamp? = null,
    val style: String = "",
    val storyText: String = "",
    val panels: List<ComicPanelData> = emptyList(),
    val thumbnailUrl: String = ""
)

/**
 * Individual comic panel data
 */
data class ComicPanelData(
    val order: Int = 0,
    val sceneText: String = "",
    val imageUrl: String = "",
    val caption: String = ""
)

/**
 * Temporary scene data from story analysis
 */
data class SceneData(
    val order: Int,
    val text: String,
    val caption: String
)

/**
 * Visual style options for comic generation
 */
enum class ComicStyle(
    val displayName: String,
    val styleModifier: String
) {
    WATERCOLOR(
        "Watercolor",
        "warm watercolor and ink style, soft edges, flowing colors, traditional Malaysian folk-art aesthetic, gentle brushstrokes"
    ),
    BATIK(
        "Batik",
        "Malaysian batik patterns, intricate traditional motifs, cultural heritage style, textile art influences, rich decorative elements"
    ),
    LINE_ART(
        "Line Art",
        "clean black and white line art, high contrast comic book style, bold outlines, clear silhouettes, manga-inspired"
    ),
    MODERN(
        "Modern",
        "flat colors, bold shapes, contemporary illustration style, minimalist approach, geometric forms, vibrant color blocks"
    )
    // can add more styles
}