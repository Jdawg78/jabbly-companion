package com.jabbly.companion.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

data class JabblyUser(
    val uid: String? = null,
    val username: String = "Guest-${Random.nextInt(100, 999)}",
    val isGuest: Boolean = true,
    val color: String = "#F59E0B",
)

data class SessionItem(
    val id: String,
    val name: String,
    val system: String,
    val description: String,
    val gmName: String,
    val inviteCode: String,
    val playerCount: Int,
    val isPublic: Boolean,
)

data class CharacterItem(
    val id: String,
    val name: String,
    val system: String,
    val subtitle: String,
    val stats: List<Pair<String, String>>,
)

data class ChatMessageItem(
    val id: String,
    val author: String,
    val text: String,
    val isSystem: Boolean,
    val clientTs: Long,
)

class JabblyRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val guestName = "Guest-${Random.nextInt(100, 999)}"

    fun observeUser(): Flow<JabblyUser> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val current = firebaseAuth.currentUser
            if (current == null) {
                trySend(JabblyUser(username = guestName, isGuest = true))
            } else {
                db.collection("users").document(current.uid).get()
                    .addOnSuccessListener { doc ->
                        val uname = doc.getString("username")
                            ?: current.displayName
                            ?: current.email?.substringBefore("@")
                            ?: "Player"
                        val color = doc.getString("color") ?: "#F59E0B"
                        trySend(JabblyUser(uid = current.uid, username = uname, isGuest = false, color = color))
                    }
                    .addOnFailureListener {
                        val fallback = current.email?.substringBefore("@") ?: "Player"
                        trySend(JabblyUser(uid = current.uid, username = fallback, isGuest = false))
                    }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(usernameOrEmail: String, password: String) {
        val trimmed = usernameOrEmail.trim()
        val email = if (trimmed.contains("@")) {
            trimmed
        } else {
            val slug = trimmed.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9._-]"), "")
            "$slug@users.jabbly.app"
        }
        auth.signInWithEmailAndPassword(email, password).await()
    }

    fun signOut() {
        auth.signOut()
    }

    fun observePublicSessions(): Flow<List<SessionItem>> = callbackFlow {
        val reg = db.collection("sessions")
            .whereEqualTo("isPublic", true)
            .limit(30)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snap.documents.map { doc ->
                    val players = doc.get("players") as? Map<*, *>
                    SessionItem(
                        id = doc.id,
                        name = doc.getString("name") ?: "Untitled Session",
                        system = doc.getString("system") ?: "TTRPG",
                        description = doc.getString("description") ?: "",
                        gmName = doc.getString("gmName") ?: "GM",
                        inviteCode = doc.getString("inviteCode") ?: "",
                        playerCount = players?.size ?: 1,
                        isPublic = doc.getBoolean("isPublic") ?: true,
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    suspend fun findSessionByInviteCode(code: String): SessionItem? {
        val normalized = code.trim().uppercase(Locale.ROOT)
        if (normalized.isEmpty()) return null
        val snap = db.collection("sessions")
            .whereEqualTo("inviteCode", normalized)
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull() ?: return null
        val players = doc.get("players") as? Map<*, *>
        return SessionItem(
            id = doc.id,
            name = doc.getString("name") ?: "Untitled Session",
            system = doc.getString("system") ?: "TTRPG",
            description = doc.getString("description") ?: "",
            gmName = doc.getString("gmName") ?: "GM",
            inviteCode = doc.getString("inviteCode") ?: normalized,
            playerCount = players?.size ?: 1,
            isPublic = doc.getBoolean("isPublic") ?: false,
        )
    }

    fun observeCharacters(uid: String?): Flow<List<CharacterItem>> = callbackFlow {
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val gurpsList = mutableListOf<CharacterItem>()
        val d20List = mutableListOf<CharacterItem>()

        fun emitCombined() {
            trySend((gurpsList + d20List).sortedBy { it.name.lowercase(Locale.ROOT) })
        }

        val regGurps = db.collection("users").document(uid).collection("characters")
            .addSnapshotListener { snap, _ ->
                gurpsList.clear()
                snap?.documents?.forEach { doc ->
                    val stats = listOfNotNull(
                        doc.get("st")?.let { "ST" to it.toString() },
                        doc.get("dx")?.let { "DX" to it.toString() },
                        doc.get("iq")?.let { "IQ" to it.toString() },
                        doc.get("ht")?.let { "HT" to it.toString() },
                        doc.get("hp")?.let { "HP" to it.toString() },
                    )
                    gurpsList.add(
                        CharacterItem(
                            id = doc.id,
                            name = doc.getString("name") ?: "Unnamed Character",
                            system = "GURPS 4e",
                            subtitle = doc.getString("player") ?: "Character Vault",
                            stats = stats,
                        )
                    )
                }
                emitCombined()
            }

        val regD20 = db.collection("users").document(uid).collection("d20_characters")
            .addSnapshotListener { snap, _ ->
                d20List.clear()
                snap?.documents?.forEach { doc ->
                    val cls = doc.getString("className") ?: doc.getString("class") ?: "Adventurer"
                    val level = doc.get("level")?.toString() ?: "1"
                    val stats = listOfNotNull(
                        doc.get("str")?.let { "STR" to it.toString() },
                        doc.get("dex")?.let { "DEX" to it.toString() },
                        doc.get("con")?.let { "CON" to it.toString() },
                        doc.get("int")?.let { "INT" to it.toString() },
                        doc.get("wis")?.let { "WIS" to it.toString() },
                        doc.get("cha")?.let { "CHA" to it.toString() },
                    )
                    d20List.add(
                        CharacterItem(
                            id = doc.id,
                            name = doc.getString("name") ?: "Unnamed Hero",
                            system = "D&D 5e / d20",
                            subtitle = "Level $level $cls",
                            stats = stats,
                        )
                    )
                }
                emitCombined()
            }

        awaitClose {
            regGurps.remove()
            regD20.remove()
        }
    }

    fun observeChatMessages(roomId: String): Flow<List<ChatMessageItem>> = callbackFlow {
        val reg = db.collection("channels").document(roomId).collection("messages")
            .orderBy("clientTs", Query.Direction.ASCENDING)
            .limitToLast(50)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap.documents.map { doc ->
                    ChatMessageItem(
                        id = doc.id,
                        author = doc.getString("author") ?: "Guest",
                        text = doc.getString("text") ?: "",
                        isSystem = doc.getBoolean("system") ?: false,
                        clientTs = doc.getLong("clientTs") ?: 0L,
                    )
                }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendChatMessage(roomId: String, user: JabblyUser, rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val rollResult = tryParseSlashRoll(trimmed, user.username)
        val payload = if (rollResult != null) {
            mapOf(
                "author" to "Dice Bot",
                "color" to "#9900CC",
                "text" to rollResult,
                "system" to true,
                "ts" to FieldValue.serverTimestamp(),
                "clientTs" to System.currentTimeMillis(),
            )
        } else {
            mapOf(
                "author" to user.username.take(32),
                "color" to user.color,
                "textColor" to "#f8fafc",
                "bold" to false,
                "italic" to false,
                "text" to trimmed.take(500),
                "system" to false,
                "ts" to FieldValue.serverTimestamp(),
                "clientTs" to System.currentTimeMillis(),
            )
        }
        db.collection("channels").document(roomId).collection("messages").add(payload).await()
    }

    private fun tryParseSlashRoll(text: String, username: String): String? {
        val match = Regex("^/roll\\s+(\\d+)d(\\d+)(?:([+-])(\\d+))?$", RegexOption.IGNORE_CASE)
            .matchEntire(text) ?: return null
        val count = match.groupValues[1].toIntOrNull()?.coerceIn(1, 30) ?: return null
        val sides = match.groupValues[2].toIntOrNull()?.coerceIn(2, 1000) ?: return null
        val sign = match.groupValues[3]
        val mod = match.groupValues[4].toIntOrNull() ?: 0
        val rolls = List(count) { Random.nextInt(1, sides + 1) }
        val sum = rolls.sum() + if (sign == "-") -mod else mod
        val modStr = if (mod > 0) " $sign $mod" else ""
        return "$username rolled ${count}d$sides$modStr → [${rolls.joinToString(", ")}] = $sum"
    }
}
