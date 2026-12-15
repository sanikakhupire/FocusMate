package com.focusmate.app.data.repository

import com.focusmate.app.domain.model.FriendProfile
import com.focusmate.app.domain.model.StudyRoom
import com.focusmate.app.domain.repository.SocialRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreSocialRepositoryImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : SocialRepository {

    override fun observeStudyRooms(): Flow<List<StudyRoom>> = callbackFlow {
        val registration = firestore.collection("study_rooms")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val currentUid = auth.currentUser?.uid
                val rooms = snapshot.documents.map { doc ->
                    val participants = (doc.get("participants") as? List<*>)
                        ?.filterIsInstance<String>()
                        .orEmpty()
                    StudyRoom(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        subject = doc.getString("subject").orEmpty(),
                        hostName = doc.getString("hostName").orEmpty(),
                        participantCount = participants.size,
                        isJoined = currentUid != null && currentUid in participants
                    )
                }
                trySend(rooms)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun createStudyRoom(name: String, subject: String): Result<Unit> {
        return runCatching {
            val user = auth.currentUser ?: error("Sign in required to create a study room")
            val hostName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Host"
            firestore.collection("study_rooms")
                .add(
                    mapOf(
                        "name" to name.trim(),
                        "subject" to subject.trim().ifEmpty { "General Study" },
                        "hostUid" to user.uid,
                        "hostName" to hostName,
                        "participants" to listOf(user.uid),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Unit
        }
    }

    override suspend fun toggleJoinRoom(roomId: String, currentlyJoined: Boolean): Result<Unit> {
        return runCatching {
            val uid = auth.currentUser?.uid ?: error("Sign in required to join a study room")
            val update = if (currentlyJoined) {
                FieldValue.arrayRemove(uid)
            } else {
                FieldValue.arrayUnion(uid)
            }
            firestore.collection("study_rooms")
                .document(roomId)
                .update("participants", update)
                .await()
            Unit
        }
    }

    override fun observeFriends(): Flow<List<FriendProfile>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = firestore.collection("users")
            .document(uid)
            .collection("friends")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val friends = snapshot.documents.map { doc ->
                    FriendProfile(
                        uid = doc.id,
                        displayName = doc.getString("displayName").orEmpty(),
                        email = doc.getString("email").orEmpty(),
                        examTarget = doc.getString("examTarget").orEmpty()
                    )
                }
                trySend(friends)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addFriendByEmail(email: String): Result<Unit> {
        return runCatching {
            val currentUser = auth.currentUser ?: error("Sign in required to add friends")
            val normalizedEmail = email.trim().lowercase()
            if (normalizedEmail == currentUser.email?.lowercase()) {
                error("You cannot add yourself as a friend")
            }

            val query = firestore.collection("users")
                .whereEqualTo("email", normalizedEmail)
                .limit(1)
                .get()
                .await()

            val targetDoc = query.documents.firstOrNull()
                ?: error("No user found with that email")

            val friendUid = targetDoc.id
            firestore.collection("users")
                .document(currentUser.uid)
                .collection("friends")
                .document(friendUid)
                .set(
                    mapOf(
                        "uid" to friendUid,
                        "displayName" to (targetDoc.getString("displayName") ?: normalizedEmail),
                        "email" to normalizedEmail,
                        "examTarget" to (targetDoc.getString("examTarget") ?: "")
                    )
                )
                .await()
            Unit
        }
    }
}
