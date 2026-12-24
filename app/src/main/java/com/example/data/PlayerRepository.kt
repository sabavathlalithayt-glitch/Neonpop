package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BUBBLE_SKINS
import com.example.model.CoinOrder
import com.example.model.CoinPack
import com.example.model.GameConstants
import com.example.model.LevelScore
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class PowerUpType {
    FIREBALL,
    BOMB
}

class PlayerRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing NeonPop cloud data.")
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLevelScores(): Flow<Map<Int, LevelScore>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/levelScores"
        emitAll(
            db.collection("users").document(uid).collection("levelScores")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LevelScore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.levelNumber.toInt() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoinOrders(): Flow<List<CoinOrder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/coinOrders"
        emitAll(
            db.collection("users").document(uid).collection("coinOrders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CoinOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
            val uid = user.uid
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName?.trim().takeIf { !it.isNullOrBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Player").take(60)
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to user.email?.take(120),
                    "coins" to GameConstants.STARTER_COINS.toLong(),
                    "highestUnlockedLevel" to 1L,
                    "fireballsOwned" to 0L,
                    "bombsOwned" to 0L,
                    "unlockedSkins" to listOf(GameConstants.DEFAULT_SKIN_ID),
                    "equippedSkinId" to GameConstants.DEFAULT_SKIN_ID,
                    "musicMuted" to false,
                    "sfxMuted" to false,
                    "totalWins" to 0L,
                    "totalAdsWatched" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProfileSettings(
        displayName: String,
        phoneNumber: String?,
        musicMuted: Boolean,
        sfxMuted: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60).ifEmpty { "Player" }
            val cleanPhone = phoneNumber?.trim()?.take(20)?.takeIf { it.isNotEmpty() }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updateMap = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "musicMuted" to musicMuted,
                "sfxMuted" to sfxMuted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhone != null) {
                updateMap["phoneNumber"] = cleanPhone
                updateMap["phoneLinkedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAudioPreferences(musicMuted: Boolean, sfxMuted: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "musicMuted" to musicMuted,
                    "sfxMuted" to sfxMuted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimLevelWin(
        currentProfile: UserProfile,
        levelNumber: Int,
        starsEarned: Int,
        scoreEarned: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeLevel = levelNumber.coerceIn(1, GameConstants.TOTAL_LEVELS)
            val safeStars = starsEarned.coerceIn(1, 3)
            val safeScore = scoreEarned.coerceIn(0, 1_000_000)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val scoreRef = userRef.collection("levelScores").document("level_$safeLevel")

            val nextUnlocked = if (safeLevel >= currentProfile.highestUnlockedLevel.toInt()) {
                (currentProfile.highestUnlockedLevel + 1L).coerceAtMost(GameConstants.TOTAL_LEVELS.toLong())
            } else {
                currentProfile.highestUnlockedLevel
            }

            userRef.update(
                mapOf(
                    "coins" to currentProfile.coins + GameConstants.WIN_COIN_REWARD.toLong(),
                    "highestUnlockedLevel" to nextUnlocked,
                    "totalWins" to currentProfile.totalWins + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val existingScore = scoreRef.get().await()
            if (!existingScore.exists()) {
                scoreRef.set(
                    mapOf(
                        "userId" to uid,
                        "levelNumber" to safeLevel.toLong(),
                        "stars" to safeStars.toLong(),
                        "highScore" to safeScore.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevStars = (existingScore.get("stars") as? Number)?.toLong() ?: 1L
                val prevHigh = (existingScore.get("highScore") as? Number)?.toLong() ?: 0L
                val bestStars = maxOf(prevStars, safeStars.toLong())
                val bestScore = maxOf(prevHigh, safeScore.toLong())
                if (bestStars > prevStars || bestScore > prevHigh) {
                    scoreRef.update(
                        mapOf(
                            "stars" to bestStars,
                            "highScore" to bestScore,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimAdReward(currentProfile: UserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "coins" to currentProfile.coins + GameConstants.AD_COIN_REWARD.toLong(),
                    "totalAdsWatched" to currentProfile.totalAdsWatched + 1L,
                    "lastAdRewardAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun buyPowerUp(currentProfile: UserProfile, type: PowerUpType): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cost = when (type) {
                PowerUpType.FIREBALL -> GameConstants.FIREBALL_COST.toLong()
                PowerUpType.BOMB -> GameConstants.BOMB_COST.toLong()
            }
            if (currentProfile.coins < cost) {
                return Result.failure(IllegalStateException("Not enough coins. Need $cost coins."))
            }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val payload = when (type) {
                PowerUpType.FIREBALL -> mapOf(
                    "coins" to currentProfile.coins - cost,
                    "fireballsOwned" to currentProfile.fireballsOwned + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                PowerUpType.BOMB -> mapOf(
                    "coins" to currentProfile.coins - cost,
                    "bombsOwned" to currentProfile.bombsOwned + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun consumeOrBuyPowerUp(currentProfile: UserProfile, type: PowerUpType): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val payload = when (type) {
                PowerUpType.FIREBALL -> {
                    if (currentProfile.fireballsOwned > 0L) {
                        mapOf(
                            "fireballsOwned" to currentProfile.fireballsOwned - 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    } else if (currentProfile.coins >= GameConstants.FIREBALL_COST.toLong()) {
                        mapOf(
                            "coins" to currentProfile.coins - GameConstants.FIREBALL_COST.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    } else {
                        return Result.failure(IllegalStateException("Need 50 coins to fire a Fireball."))
                    }
                }
                PowerUpType.BOMB -> {
                    if (currentProfile.bombsOwned > 0L) {
                        mapOf(
                            "bombsOwned" to currentProfile.bombsOwned - 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    } else if (currentProfile.coins >= GameConstants.BOMB_COST.toLong()) {
                        mapOf(
                            "coins" to currentProfile.coins - GameConstants.BOMB_COST.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    } else {
                        return Result.failure(IllegalStateException("Need 75 coins to launch a Bomb."))
                    }
                }
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun buyAndEquipSkin(currentProfile: UserProfile, skinId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val skin = BUBBLE_SKINS.firstOrNull { it.id == skinId }
                ?: return Result.failure(IllegalArgumentException("Unknown skin"))
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            if (currentProfile.unlockedSkins.contains(skinId)) {
                ref.update(
                    mapOf(
                        "equippedSkinId" to skinId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val cost = skin.priceCoins.toLong()
                if (currentProfile.coins < cost) {
                    return Result.failure(IllegalStateException("Need $cost coins to unlock ${skin.name}."))
                }
                ref.update(
                    mapOf(
                        "coins" to currentProfile.coins - cost,
                        "unlockedSkins" to (currentProfile.unlockedSkins + skinId).distinct(),
                        "equippedSkinId" to skinId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitCoinOrder(pack: CoinPack, utrReference: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/coinOrders"
        return try {
            val uid = requireUserId()
            val cleanUtr = utrReference.trim().uppercase()
            if (!cleanUtr.matches(Regex("^[A-Z0-9]{8,24}$"))) {
                return Result.failure(
                    IllegalArgumentException("Enter a valid 8–24 character alphanumeric UPI UTR / Reference ID.")
                )
            }
            val ref = db.collection("users").document(uid).collection("coinOrders").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "packId" to pack.id,
                    "amountInr" to pack.amountInr.toLong(),
                    "coinsRequested" to pack.coins.toLong(),
                    "upiId" to GameConstants.UPI_PAYEE_ID,
                    "utrReference" to cleanUtr,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
