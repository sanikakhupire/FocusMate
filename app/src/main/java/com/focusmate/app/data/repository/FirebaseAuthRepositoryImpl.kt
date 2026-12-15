package com.focusmate.app.data.repository

import com.focusmate.app.domain.model.AuthUser
import com.focusmate.app.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepositoryImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override fun observeAuthState(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUser())
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signIn(email: String, password: String): Result<AuthUser> {
        return runCatching {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Authentication failed")
            user.toAuthUser()
        }
    }

    override suspend fun signUp(
        displayName: String,
        email: String,
        password: String,
        examTarget: String
    ): Result<AuthUser> {
        return runCatching {
            val normalizedEmail = email.trim().lowercase()
            val trimmedName = displayName.trim()
            val result = auth.createUserWithEmailAndPassword(normalizedEmail, password).await()
            val user = result.user ?: error("Account creation failed")

            if (trimmedName.isNotEmpty()) {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmedName)
                    .build()
                user.updateProfile(profileUpdate).await()
            }

            firestore.collection("users")
                .document(user.uid)
                .set(
                    mapOf(
                        "uid" to user.uid,
                        "email" to normalizedEmail,
                        "displayName" to trimmedName.ifEmpty { normalizedEmail.substringBefore("@") },
                        "examTarget" to examTarget
                    ),
                    SetOptions.merge()
                )
                .await()

            AuthUser(
                uid = user.uid,
                email = normalizedEmail,
                displayName = trimmedName.ifEmpty { normalizedEmail.substringBefore("@") }
            )
        }
    }

    override fun signOut() {
        auth.signOut()
    }

    private fun FirebaseUser.toAuthUser(): AuthUser {
        val safeEmail = email.orEmpty()
        val safeName = displayName?.takeIf { it.isNotBlank() }
            ?: safeEmail.substringBefore("@").ifBlank { "FocusMate User" }
        return AuthUser(
            uid = uid,
            email = safeEmail,
            displayName = safeName
        )
    }
}
