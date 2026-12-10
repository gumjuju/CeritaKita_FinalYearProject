package com.example.ceritakita.utils

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

/**
 * Utility object for managing anonymous user restrictions
 *
 * Purpose: Balance accessibility for indigenous users with API abuse prevention
 *
 * Anonymous users CAN:
 * - Browse and read stories (accessibility)
 * - Submit stories (community participation)
 * - Take quizzes (education)
 *
 * Anonymous users CANNOT:
 * - Create AI comics (expensive API calls)
 * - Access global leaderboards (encourage registration)
 */
object AnonymousUserHelper {

    /**
     * Check if current user is anonymous
     */
    fun isAnonymous(): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
        return user?.isAnonymous == true
    }

    /**
     * Check if current user is logged in (anonymous or registered)
     */
    fun isLoggedIn(): Boolean {
        return FirebaseAuth.getInstance().currentUser != null
    }

    /**
     * Get current user
     */
    fun getCurrentUser(): FirebaseUser? {
        return FirebaseAuth.getInstance().currentUser
    }

    /**
     * Check if user can create AI comics
     * Only registered users can create AI comics to prevent API abuse
     */
    fun canCreateAIComics(): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
        return user != null && !user.isAnonymous
    }

    /**
     * Check if user can submit stories
     * ALL logged-in users (including anonymous) can submit stories
     */
    fun canSubmitStories(): Boolean {
        return isLoggedIn()
    }

    /**
     * Check if user can take quizzes
     * ALL logged-in users (including anonymous) can take quizzes
     */
    fun canTakeQuizzes(): Boolean {
        return isLoggedIn()
    }

    /**
     * Check if user can access global leaderboard
     * Only registered users can access global leaderboard
     */
    fun canAccessGlobalLeaderboard(): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
        return user != null && !user.isAnonymous
    }

    /**
     * Get user display name (for UI)
     */
    fun getUserDisplayName(): String {
        val user = FirebaseAuth.getInstance().currentUser
        return when {
            user == null -> "Guest"
            user.isAnonymous -> "Anonymous User"
            user.displayName != null -> user.displayName!!
            else -> "User"
        }
    }

    /**
     * Get user type for analytics
     */
    fun getUserType(): String {
        val user = FirebaseAuth.getInstance().currentUser
        return when {
            user == null -> "guest"
            user.isAnonymous -> "anonymous"
            else -> "registered"
        }
    }
}