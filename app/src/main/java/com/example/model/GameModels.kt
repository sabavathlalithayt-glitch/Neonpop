package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object GameConstants {
    const val UPI_PAYEE_ID = "9347718394@fam"
    const val UPI_PAYEE_NAME = "NeonPop"
    const val STARTER_COINS = 100
    const val WIN_COIN_REWARD = 35
    const val AD_COIN_REWARD = 20
    const val FIREBALL_COST = 50
    const val BOMB_COST = 75
    const val TOTAL_LEVELS = 200
    const val DEFAULT_SKIN_ID = "neon_default"
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val email: String? = null,
    val phoneNumber: String? = null,
    @ServerTimestamp val phoneLinkedAt: Timestamp? = null,
    val coins: Long = GameConstants.STARTER_COINS.toLong(),
    val highestUnlockedLevel: Long = 1L,
    val fireballsOwned: Long = 0L,
    val bombsOwned: Long = 0L,
    val unlockedSkins: List<String> = listOf(GameConstants.DEFAULT_SKIN_ID),
    val equippedSkinId: String = GameConstants.DEFAULT_SKIN_ID,
    val musicMuted: Boolean = false,
    val sfxMuted: Boolean = false,
    val totalWins: Long = 0L,
    val totalAdsWatched: Long = 0L,
    @ServerTimestamp val lastAdRewardAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LevelScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val levelNumber: Long = 1L,
    val stars: Long = 1L,
    val highScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packId: String = "",
    val amountInr: Long = 0L,
    val coinsRequested: Long = 0L,
    val upiId: String = GameConstants.UPI_PAYEE_ID,
    val utrReference: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CoinPack(
    val id: String,
    val amountInr: Int,
    val coins: Int,
    val tag: String? = null
)

val COIN_PACKS: List<CoinPack> = listOf(
    CoinPack("pack_5", 5, 30),
    CoinPack("pack_10", 10, 65),
    CoinPack("pack_15", 15, 100),
    CoinPack("pack_20", 20, 135),
    CoinPack("pack_25", 25, 175),
    CoinPack("pack_35", 35, 200),
    CoinPack("pack_40", 40, 300),
    CoinPack("pack_50", 50, 500, tag = "POPULAR"),
    CoinPack("pack_60", 60, 600),
    CoinPack("pack_70", 70, 700),
    CoinPack("pack_80", 80, 800),
    CoinPack("pack_90", 90, 900),
    CoinPack("pack_100", 100, 1000, tag = "BEST VALUE")
)

data class BubbleSkin(
    val id: String,
    val name: String,
    val subtitle: String,
    val priceCoins: Int,
    val style: SkinStyle
)

enum class SkinStyle {
    CYBER_NEON,
    CANDY_CHROME,
    SOLAR_PLASMA,
    CRYSTAL_PRISM
}

val BUBBLE_SKINS: List<BubbleSkin> = listOf(
    BubbleSkin(
        id = "neon_default",
        name = "Cyber Neon",
        subtitle = "Electric gloss spheres",
        priceCoins = 0,
        style = SkinStyle.CYBER_NEON
    ),
    BubbleSkin(
        id = "candy_chrome",
        name = "Pink Pulse",
        subtitle = "Starlight chrome sheen",
        priceCoins = 120,
        style = SkinStyle.CANDY_CHROME
    ),
    BubbleSkin(
        id = "solar_plasma",
        name = "Solar Drift",
        subtitle = "Glowing orbital halo rings",
        priceCoins = 220,
        style = SkinStyle.SOLAR_PLASMA
    ),
    BubbleSkin(
        id = "crystal_prism",
        name = "Holo Prism",
        subtitle = "Faceted crystal core",
        priceCoins = 350,
        style = SkinStyle.CRYSTAL_PRISM
    )
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AppScreen {
    data object Home : AppScreen
    data object Levels : AppScreen
    data object Shop : AppScreen
    data class Game(val levelNumber: Int) : AppScreen
}
