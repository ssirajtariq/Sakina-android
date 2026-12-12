package com.sakina.app.friend

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.sakina.app.data.Prayer
import com.sakina.app.settings.SettingsStore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.random.Random

data class FriendState(
    val configured: Boolean = false,
    val loading: Boolean = true,
    val myUid: String = "",
    val pairId: String? = null,
    val code: String? = null,
    val myName: String = "",
    val friendUid: String? = null,
    val friendName: String? = null,
    val friendPrayersToday: Set<Prayer> = emptySet(),
    val error: String? = null
)

class FriendRepository(private val context: Context) {
    private val settings = SettingsStore(context)
    private val configured: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    private val auth: FirebaseAuth? = if (configured) FirebaseAuth.getInstance() else null
    private val db: FirebaseFirestore? = if (configured) FirebaseFirestore.getInstance() else null

    fun isConfigured(): Boolean = configured

    suspend fun ensureSignedIn(): String? {
        val a = auth ?: return null
        val current = a.currentUser
        if (current != null) return current.uid
        val result = a.signInAnonymously().await()
        return result.user?.uid
    }

    fun observe(uid: String): Flow<FriendState> = callbackFlow {
        val firestore = db
        if (!configured || firestore == null) {
            trySend(FriendState(configured = false, loading = false, myName = settings.displayName))
            close()
            return@callbackFlow
        }

        var pairListener: ListenerRegistration? = null
        var friendDayListener: ListenerRegistration? = null

        val userRef = firestore.collection("users").document(uid)
        val userListener = userRef.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(FriendState(configured = true, loading = false, myUid = uid, error = err.message, myName = settings.displayName))
                return@addSnapshotListener
            }
            val pairId = snap?.getString("pairId")
            if (pairId.isNullOrBlank()) {
                pairListener?.remove(); pairListener = null
                friendDayListener?.remove(); friendDayListener = null
                trySend(FriendState(configured = true, loading = false, myUid = uid, pairId = null, myName = settings.displayName))
            } else {
                pairListener?.remove()
                pairListener = firestore.collection("pairs").document(pairId).addSnapshotListener { pairSnap, pairErr ->
                    if (pairErr != null || pairSnap == null || !pairSnap.exists()) {
                        trySend(FriendState(configured = true, loading = false, myUid = uid, pairId = null, myName = settings.displayName))
                        return@addSnapshotListener
                    }
                    val code = pairSnap.getString("code")
                    val members = (pairSnap.get("members") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val friendUid = members.firstOrNull { it != uid }
                    val names = pairSnap.get("names") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val myName = (names[uid] as? String) ?: settings.displayName
                    val friendName = friendUid?.let { names[it] as? String }

                    fun emit(friendPrayers: Set<Prayer>) {
                        trySend(
                            FriendState(
                                configured = true,
                                loading = false,
                                myUid = uid,
                                pairId = pairId,
                                code = code,
                                myName = myName,
                                friendUid = friendUid,
                                friendName = friendName,
                                friendPrayersToday = friendPrayers
                            )
                        )
                    }

                    if (friendUid == null) {
                        friendDayListener?.remove(); friendDayListener = null
                        emit(emptySet())
                    } else {
                        friendDayListener?.remove()
                        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val dayRef = firestore.collection("pairs").document(pairId)
                            .collection("days").document("${today}_${friendUid}")
                        friendDayListener = dayRef.addSnapshotListener { daySnap, _ ->
                            val list = (daySnap?.get("prayers") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                            val set = list.mapNotNull { Prayer.fromName(it) }.toSet()
                            emit(set)
                        }
                    }
                }
            }
        }

        awaitClose {
            userListener.remove()
            pairListener?.remove()
            friendDayListener?.remove()
        }
    }

    suspend fun createPair(): String {
        val firestore = db ?: error("Friend connection is not configured yet.")
        val uid = ensureSignedIn() ?: error("Could not sign in.")
        val name = settings.displayName.ifBlank { "Friend" }
        val code = generateCode()
        val pairRef = firestore.collection("pairs").document()
        val codeRef = firestore.collection("codes").document(code)
        val userRef = firestore.collection("users").document(uid)
        val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()

        firestore.runBatch { b ->
            b.set(pairRef, mapOf(
                "code" to code,
                "createdAt" to FieldValue.serverTimestamp(),
                "members" to listOf(uid),
                "names" to mapOf(uid to name),
                "tokens" to mapOf(uid to (token ?: "")),
                "status" to "waiting"
            ))
            b.set(codeRef, mapOf("pairId" to pairRef.id, "createdAt" to FieldValue.serverTimestamp()))
            b.set(userRef, mapOf("pairId" to pairRef.id, "name" to name), SetOptions.merge())
        }.await()
        return code
    }

    suspend fun joinPair(codeInput: String): String {
        val firestore = db ?: error("Friend connection is not configured yet.")
        val uid = ensureSignedIn() ?: error("Could not sign in.")
        val name = settings.displayName.ifBlank { "Friend" }
        val code = codeInput.trim().uppercase()
        val codeRef = firestore.collection("codes").document(code)
        val codeSnap = codeRef.get().await()
        val pairId = codeSnap.getString("pairId") ?: error("Code not found. Check the code and try again.")
        val pairRef = firestore.collection("pairs").document(pairId)
        val userRef = firestore.collection("users").document(uid)
        val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()

        firestore.runTransaction { tx ->
            val pairSnap = tx.get(pairRef)
            if (!pairSnap.exists()) error("This code is no longer valid.")
            val members = (pairSnap.get("members") as? List<*>)?.filterIsInstance<String>()?.toMutableList() ?: mutableListOf()
            if (uid !in members) {
                if (members.size >= 2) error("This code is already used by two people.")
                members.add(uid)
            }
            tx.update(pairRef, mapOf(
                "members" to members,
                "names.$uid" to name,
                "tokens.$uid" to (token ?: ""),
                "status" to if (members.size >= 2) "connected" else "waiting"
            ))
            tx.set(userRef, mapOf("pairId" to pairId, "name" to name), SetOptions.merge())
            null
        }.await()
        return pairId
    }

    suspend fun publishToday(completed: Set<Prayer>) {
        val firestore = db ?: return
        val uid = ensureSignedIn() ?: return
        val userSnap = firestore.collection("users").document(uid).get().await()
        val pairId = userSnap.getString("pairId") ?: return
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val dayRef = firestore.collection("pairs").document(pairId)
            .collection("days").document("${today}_${uid}")
        val name = settings.displayName.ifBlank { "Friend" }
        dayRef.set(
            mapOf(
                "uid" to uid,
                "name" to name,
                "date" to today,
                "prayers" to completed.map { it.name }.sorted(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        // keep name/token fresh on pair
        val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
        val pairRef = firestore.collection("pairs").document(pairId)
        val updates = mutableMapOf<String, Any>("names.$uid" to name)
        if (token != null) updates["tokens.$uid"] = token
        pairRef.set(updates, SetOptions.merge()).await()
    }

    suspend fun disconnect() {
        val firestore = db ?: return
        val uid = ensureSignedIn() ?: return
        val userRef = firestore.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val pairId = userSnap.getString("pairId")
        if (pairId != null) {
            val pairRef = firestore.collection("pairs").document(pairId)
            firestore.runTransaction { tx ->
                val snap = tx.get(pairRef)
                val members = (snap.get("members") as? List<*>)?.filterIsInstance<String>()?.toMutableList() ?: mutableListOf()
                members.remove(uid)
                tx.update(pairRef, mapOf(
                    "members" to members,
                    "names.$uid" to FieldValue.delete(),
                    "tokens.$uid" to FieldValue.delete(),
                    "status" to "disconnected"
                ))
                tx.update(userRef, mapOf("pairId" to FieldValue.delete()))
                null
            }.await()
        } else {
            userRef.set(mapOf("pairId" to FieldValue.delete()), SetOptions.merge()).await()
        }
    }

    suspend fun refreshPushToken() {
        val firestore = db ?: return
        val uid = ensureSignedIn() ?: return
        val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull() ?: return
        val userSnap = firestore.collection("users").document(uid).get().await()
        val pairId = userSnap.getString("pairId") ?: return
        firestore.collection("pairs").document(pairId)
            .set(mapOf("tokens.$uid" to token), SetOptions.merge()).await()
    }

    private fun generateCode(length: Int = 6): String {
        // Avoid confusing chars (0/O, 1/I)
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..length).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    }
}
