package com.example.ceritakita

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 *  ONBOARDING SCREEN - FIXED VERSION
 *  Circular logo for CeritaKita
 *  Proper bottom padding (no system UI overlap)
 *  Quiz cat image stays rectangular
 */
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Pager State
    val slides = remember { OnboardingContent.getSlides() }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    fun skipOnboarding() {
        // Save onboarding completion
        val prefs = context.getSharedPreferences("ceritakita_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_completed", true).apply()

        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top bar with Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { skipOnboarding() }) {
                    Text(
                        "Skip",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            }

            // Main content with pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                OnboardingSlideContent(
                    slide = slides[page],
                    isQuizSlide = (page == 4)  // NEW: Track if it's quiz slide
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Page indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slides.indices.forEach { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (isSelected) 24.dp else 8.dp,
                                    height = 8.dp
                                )
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Next/Get Started button
                Button(
                    onClick = {
                        if (pagerState.currentPage < slides.size - 1) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            skipOnboarding()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (pagerState.currentPage < slides.size - 1) "Next" else "Get Started",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }


                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun OnboardingSlideContent(
    slide: OnboardingSlide,
    isQuizSlide: Boolean = false  //  NEW: To handle quiz cat differently
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        if (isQuizSlide) {
            // Quiz cat image - keep rectangular
            Image(
                painter = painterResource(id = slide.imageRes),
                contentDescription = slide.title,
                modifier = Modifier
                    .size(280.dp)
                    .clip(RoundedCornerShape(16.dp)),  // Rounded corners only
                contentScale = ContentScale.Fit
            )
        } else {
            // CeritaKita logo - make circular
            Image(
                painter = painterResource(id = slide.imageRes),
                contentDescription = slide.title,
                modifier = Modifier
                    .size(280.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        // Title
        Text(
            text = slide.title,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Description
        Text(
            text = slide.description,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}

// ═══════════════════════════════════════════════════════════════
// ONBOARDING DATA
// ═══════════════════════════════════════════════════════════════

data class OnboardingSlide(
    val title: String,
    val description: String,
    val imageRes: Int
)

object OnboardingContent {
    fun getSlides(): List<OnboardingSlide> {
        return listOf(
            OnboardingSlide(
                title = "Welcome to CeritaKita",
                description = "Discover and preserve Malaysian folklore stories from indigenous communities. Dive into the rich tapestry of our cultural heritage.",
                imageRes = R.drawable.cerita_kita_logo  //
            ),
            OnboardingSlide(
                title = "Browse Folklore Stories",
                description = "Explore hundreds of traditional stories from Malaysian, Batek, Semai, and Temuan communities. Read, listen, and translate stories to your preferred language.",
                imageRes = R.drawable.cerita_kita_logo
            ),
            OnboardingSlide(
                title = "Submit Your Stories",
                description = "Share your own folklore stories with the community. Upload text, audio, or video recordings to help preserve our cultural heritage for future generations.",
                imageRes = R.drawable.cerita_kita_logo
            ),
            OnboardingSlide(
                title = "Create AI Comics",
                description = "Transform folklore stories into beautiful visual comics using AI. Choose from watercolor, batik, line art, or modern styles to bring stories to life.",
                imageRes = R.drawable.cerita_kita_logo
            ),
            OnboardingSlide(
                title = "Test Your Knowledge",
                description = "Take interactive quizzes on Malaysian folklore. Earn stars, track your progress, and learn more about our cultural traditions through fun challenges.",
                imageRes = R.drawable.quiz_winner
            ),
            OnboardingSlide(
                title = "Ready to Begin?",
                description = "Let's explore CeritaKita together! You can replay this tutorial anytime from the Settings menu.",
                imageRes = R.drawable.cerita_kita_logo
            )
        )
    }
}