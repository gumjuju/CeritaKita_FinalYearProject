package com.example.ceritakita

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.ceritakita.utils.SecureLog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Generates comic panel images using Firebase AI Logic (Imagen)
 * Uploads to Cloudinary (same as story submission)
 */
@OptIn(PublicPreviewAPI::class)  // ADD THIS to suppress warnings
class FirebaseImageGenerator(private val context: Context) {

    /**
     * Generate a single comic panel using Firebase AI (Imagen)
     * Returns the Cloudinary URL of the generated image
     */
    suspend fun generateComicPanel(
        sceneDescription: String,
        style: ComicStyle,
        panelNumber: Int
    ): String? = withContext(Dispatchers.IO) {
        try {
            Log.d("ImageGen", "🎨 Generating panel $panelNumber with ${style.displayName}")

            // Build the prompt
            val prompt = buildComicPrompt(sceneDescription, style, panelNumber)

            //  Initialize Firebase AI with Gemini Developer API
            val ai = Firebase.ai(backend = GenerativeBackend.vertexAI(location = "asia-southeast1"))

            //  Create Imagen model instance
            val imagenModel = ai.imagenModel("imagen-4.0-fast-generate-001") //imagen-4.0-generate-001

            //  Generate image
            val imageResponse = imagenModel.generateImages(prompt)

            //  Get the first generated image
            val image = imageResponse.images.firstOrNull()

            if (image == null) {
                Log.e("ImageGen", "No image generated")
                return@withContext null
            }

            //  Convert to bitmap
            val bitmap = image.asBitmap()

            //  Upload to Cloudinary (same as story submission)
            val cloudinaryUrl = uploadToCloudinary(bitmap, panelNumber)

            if (cloudinaryUrl != null) {
                SecureLog.d("ImageGen", "Panel $panelNumber uploaded: $cloudinaryUrl")
                SecureLog.sensitive("ImageGen", "cloudinary_upload", cloudinaryUrl != null)
            } else {
                Log.e("ImageGen", "Failed to upload panel $panelNumber")
            }

            return@withContext cloudinaryUrl

        } catch (e: Exception) {
            Log.e("ImageGen", "Error generating panel $panelNumber", e)
            e.printStackTrace()
            return@withContext null
        }
    }

    /**
     * Upload generated bitmap to Cloudinary
     * Uses same upload preset as story submission
     */
    private suspend fun uploadToCloudinary(
        bitmap: Bitmap,
        panelNumber: Int
    ): String? = withContext(Dispatchers.IO) {
        try {
            // Convert bitmap to JPEG byte array
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
            val imageBytes = baos.toByteArray()

            // Create multipart request body
            val requestBody = RequestBody.create(
                "image/jpeg".toMediaTypeOrNull(),
                imageBytes
            )

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", "comic_panel_$panelNumber.jpg", requestBody)
                .addFormDataPart("upload_preset", "Comic Creation")  //  Cloudinary preset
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

            // Execute upload
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful && responseBody != null) {
                val json = JSONObject(responseBody)
                val url = json.getString("secure_url")

                Log.d("ImageGen", "Cloudinary upload successful: $url")
                return@withContext url
            } else {
                Log.e("ImageGen", "Cloudinary upload failed: ${response.code}")
                return@withContext null
            }

        } catch (e: IOException) {
            Log.e("ImageGen", "Network error uploading to Cloudinary", e)
            return@withContext null
        } catch (e: Exception) {
            Log.e("ImageGen", "Error uploading to Cloudinary", e)
            return@withContext null
        }
    }

    private fun buildComicPrompt(
        sceneDescription: String,
        style: ComicStyle,
        panelNumber: Int
    ): String {
        return """
            Create a comic book panel illustration for Malaysian folklore storytelling.
            
            SCENE DESCRIPTION:
            $sceneDescription
            
            VISUAL STYLE:
            ${style.styleModifier}
            
            REQUIREMENTS:
            - Comic book panel format with clear composition
            - Portrait orientation suitable for mobile viewing
            - Malaysian cultural elements and traditional aesthetics
            - Suitable for sequential storytelling (panel #$panelNumber)
            - Dramatic composition with focal point on main character/action
            - Rich colors and traditional Malaysian art influences
            - Professional illustration quality suitable for folklore preservation
            - Clear visual narrative that works in a comic sequence
            - No text or dialogue in the image
            
            Create a visually striking panel that captures this moment in the story with authenticity and cultural respect.
        """.trimIndent()
    }
}