package com.example.ceritakita

import android.util.Log
import com.example.ceritakita.utils.SecureLog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import org.json.JSONException

/**
 *  FIXED: Enforces DIRECT TEXT EXTRACTION for captions
 * NO more poetic/creative captions - ONLY exact quotes from story
 */

data class StoryAnalysisResult(
    val suggestedTitle: String,
    val scenes: List<SceneData>
)

@OptIn(PublicPreviewAPI::class)
object FirebaseStoryAnalyzer {

    /**
     * Analyze story and return:
     * 1. Suggested title (user can edit)
     * 2. Scene breakdown with DIRECT TEXT CAPTIONS
     */
    suspend fun analyzeStoryWithTitle(storyText: String): StoryAnalysisResult? = withContext(Dispatchers.IO) {
        try {
            SecureLog.d("StoryAnalyzer", "Analyzing story with title (${storyText.length} chars)")

            val ai = Firebase.ai(backend = GenerativeBackend.vertexAI(location = "asia-southeast1"))
            val model = ai.generativeModel("gemini-2.5-flash")

            val prompt = buildAnalysisPromptWithTitle(storyText)

            val response = model.generateContent(prompt)
            val responseText = response.text ?: ""

            SecureLog.d("StoryAnalyzer", "Response preview: ${responseText.take(200)}...")

            val result = parseTitleAndScenes(responseText)

            if (result != null && result.scenes.isNotEmpty()) {
                SecureLog.d("StoryAnalyzer", "Success: Title='${result.suggestedTitle}', ${result.scenes.size} scenes")
                return@withContext result
            }

            SecureLog.w("StoryAnalyzer", "AI analysis failed, using fallback")
            return@withContext fallbackTitleAndScenes(storyText)

        } catch (e: Exception) {
            SecureLog.e("StoryAnalyzer", "Error analyzing story", e)
            return@withContext fallbackTitleAndScenes(storyText)
        }
    }

    private fun buildAnalysisPromptWithTitle(storyText: String): String {
        return """
            You are a FOLKLORE STORY ANALYZER for comic panel creation.
            Your job is to create comic panels with ACCURATE captions taken DIRECTLY from the story text.
            
            STORY TEXT:
            $storyText
            
            ═══════════════════════════════════════════════════════════════
            TASK 1: CREATE A TITLE
            ═══════════════════════════════════════════════════════════════
            - Max 50 characters
            - Captures the essence of the story
            - Examples: "Si Luncai and His Gourds", "The Magic Ring", "Sultan Bahadur Syah"
            
            ═══════════════════════════════════════════════════════════════
            TASK 2: CREATE 4-6 VISUAL SCENES
            ═══════════════════════════════════════════════════════════════
            For each scene, provide:
            
            1. **description**: Detailed VISUAL description for image generation
               - What characters are in the scene
               - What they are doing
               - The setting and background
               - Emotions and atmosphere
               - Malaysian cultural elements
               - DO NOT include dialogue or text in the description
            
            2. **caption**: EXACT TEXT from the story (CRITICAL REQUIREMENT)
               - MUST be a DIRECT QUOTE from the story text above
               - COPY the actual sentences word-for-word
               - DO NOT paraphrase, summarize, or rewrite
               - DO NOT add poetic language or dramatic flair
               - Maximum 100 characters per caption
               - If original sentence is too long, extract the most important part verbatim
            
            ═══════════════════════════════════════════════════════════════
            CAPTION RULES (EXTREMELY IMPORTANT - READ CAREFULLY):
            ═══════════════════════════════════════════════════════════════
            
            ❌ WRONG EXAMPLES (DO NOT DO THIS):
            Story: "Si Luncai was sentenced to be thrown into the sea."
            ❌ BAD Caption: "The King's decree: punishment awaits."
            ❌ BAD Caption: "A dark fate descends upon the trickster."
            ❌ BAD Caption: "Justice comes swiftly for his crimes."
            
            ✅ CORRECT EXAMPLES (DO THIS):
            Story: "Si Luncai was sentenced to be thrown into the sea. He was placed in a sack."
            ✅ GOOD Caption: "Si Luncai was sentenced to be thrown into the sea."
            ✅ GOOD Caption: "He was placed in a sack."
            
            Story: "Inside the sack, Si Luncai noticed several gourds in the boat."
            ✅ GOOD Caption: "Inside the sack, Si Luncai noticed several gourds."
            ❌ BAD Caption: "A glimmer of hope amidst despair, a plan begins to bloom."
            
            Story: "The old man took the ring and trapped Kabun in the cave."
            ✅ GOOD Caption: "The old man took the ring and trapped Kabun in the cave."
            ❌ BAD Caption: "Betrayal strikes in the heart of darkness."
            
            ═══════════════════════════════════════════════════════════════
            OUTPUT FORMAT:
            ═══════════════════════════════════════════════════════════════
            Return ONLY valid JSON (no markdown, no code blocks):
            
            {
              "title": "Your Suggested Title Here",
              "scenes": [
                {
                  "order": 1,
                  "description": "Detailed visual description for AI image generation (characters, setting, action, emotion, Malaysian cultural context)",
                  "caption": "EXACT QUOTE FROM STORY TEXT - WORD FOR WORD COPY"
                },
                {
                  "order": 2,
                  "description": "Visual description for panel 2",
                  "caption": "ANOTHER EXACT QUOTE FROM STORY TEXT"
                }
              ]
            }
            
            ═══════════════════════════════════════════════════════════════
            CRITICAL REMINDERS:
            ═══════════════════════════════════════════════════════════════
            1. Captions MUST be EXACT QUOTES from the story text above
            2. DO NOT create new sentences or paraphrase
            3. DO NOT use poetic or dramatic language
            4. COPY the text word-for-word from the story
            5. If a sentence is too long, extract the most relevant 100 characters verbatim
            6. Visual descriptions are for AI image generation - can be detailed
            7. Captions are for readers - must match original story text exactly
            
            Return ONLY the JSON, nothing else.
        """.trimIndent()
    }

    private fun parseTitleAndScenes(responseText: String): StoryAnalysisResult? {
        try {
            var jsonText = responseText.trim()

            // Remove markdown code blocks if present
            jsonText = jsonText.replace("```json", "")
            jsonText = jsonText.replace("```", "")
            jsonText = jsonText.trim()

            // Parse main JSON object
            val jsonObject = JSONObject(jsonText)

            // Extract title
            val title = jsonObject.optString("title", "").trim()

            if (title.isEmpty()) {
                SecureLog.e("StoryAnalyzer", "No title in response")
                return null
            }

            // Extract scenes array
            val scenesArray = jsonObject.optJSONArray("scenes")
            if (scenesArray == null) {
                SecureLog.e("StoryAnalyzer", "No scenes array in response")
                return null
            }

            val scenes = mutableListOf<SceneData>()
            for (i in 0 until scenesArray.length()) {
                val sceneObj = scenesArray.getJSONObject(i)
                scenes.add(
                    SceneData(
                        order = sceneObj.getInt("order"),
                        text = sceneObj.getString("description"),
                        caption = sceneObj.getString("caption")
                    )
                )
            }

            if (scenes.isEmpty()) {
                SecureLog.e("StoryAnalyzer", "Parsed 0 scenes")
                return null
            }

            return StoryAnalysisResult(
                suggestedTitle = title.take(50),
                scenes = scenes.sortedBy { it.order }
            )

        } catch (e: JSONException) {
            SecureLog.e("StoryAnalyzer", "Failed to parse JSON response", e)
            SecureLog.e("StoryAnalyzer", "Response was: $responseText")
            return null
        }
    }

    private fun fallbackTitleAndScenes(storyText: String): StoryAnalysisResult {
        // Fallback title: Use first 30 chars of story or "Untitled Folklore Comic"
        val fallbackTitle = if (storyText.length > 30) {
            storyText.take(30).trim() + "..."
        } else if (storyText.isNotEmpty()) {
            storyText.trim()
        } else {
            "Untitled Folklore Comic"
        }

        // Fallback scenes: Simple sentence split with DIRECT TEXT captions
        val sentences = storyText.split(Regex("[.!?]\\s+"))
            .map { it.trim() }
            .filter { it.length > 30 }

        if (sentences.isEmpty()) {
            return StoryAnalysisResult(
                suggestedTitle = fallbackTitle,
                scenes = listOf(
                    SceneData(1, storyText, storyText.take(100))
                )
            )
        }

        val chunkSize = maxOf(1, sentences.size / 5)
        val scenes = mutableListOf<SceneData>()

        for (i in sentences.indices step chunkSize) {
            if (scenes.size >= 6) break

            val chunk = sentences.subList(
                i,
                minOf(i + chunkSize, sentences.size)
            ).joinToString(". ")

            //  FIXED: Use actual sentence as caption (direct text)
            val directCaption = sentences[i].take(100)

            scenes.add(
                SceneData(
                    order = scenes.size + 1,
                    text = chunk,  // For image generation
                    caption = directCaption  // Direct text for display
                )
            )
        }

        return StoryAnalysisResult(
            suggestedTitle = fallbackTitle,
            scenes = scenes.take(6)
        )
    }
}