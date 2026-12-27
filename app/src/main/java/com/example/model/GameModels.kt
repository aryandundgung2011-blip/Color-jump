package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CritterSpecies {
    SLIME,
    BUNNY,
    CHICK,
    CAT,
    FOX,
    AXOLOTL
}

data class CharacterDef(
    val id: String,
    val name: String,
    val title: String,
    val price: Long,
    val species: CritterSpecies,
    val bodyColor: Color,
    val shadowColor: Color,
    val highlightColor: Color,
    val cheekColor: Color,
    val accentColor: Color,
    val trailColors: List<Color>
)

object CharacterCatalog {
    val all: List<CharacterDef> = listOf(
        CharacterDef(
            id = "pip",
            name = "Pip",
            title = "Mint Slime",
            price = 0L,
            species = CritterSpecies.SLIME,
            bodyColor = Color(0xFF4BE8B8),
            shadowColor = Color(0xFF1BB38A),
            highlightColor = Color(0xFFA8FFE4),
            cheekColor = Color(0xFFFF7FA3),
            accentColor = Color(0xFF0E6E54),
            trailColors = listOf(Color(0xFF4BE8B8), Color(0xFFA8FFE4), Color(0xFFFFFFFF))
        ),
        CharacterDef(
            id = "berry",
            name = "Berry",
            title = "Sweet Bunny",
            price = 50L,
            species = CritterSpecies.BUNNY,
            bodyColor = Color(0xFFFF7DA8),
            shadowColor = Color(0xFFD94477),
            highlightColor = Color(0xFFFFC7DA),
            cheekColor = Color(0xFFFF4D79),
            accentColor = Color(0xFFFFE5EE),
            trailColors = listOf(Color(0xFFFF7DA8), Color(0xFFFFC7DA), Color(0xFFFFE66D))
        ),
        CharacterDef(
            id = "zuzu",
            name = "Zuzu",
            title = "Sunny Chick",
            price = 120L,
            species = CritterSpecies.CHICK,
            bodyColor = Color(0xFFFFDC4A),
            shadowColor = Color(0xFFE0A400),
            highlightColor = Color(0xFFFFF3A8),
            cheekColor = Color(0xFFFF8566),
            accentColor = Color(0xFFFF8C24),
            trailColors = listOf(Color(0xFFFFDC4A), Color(0xFFFFA938), Color(0xFFFFFFFF))
        ),
        CharacterDef(
            id = "mochi",
            name = "Mochi",
            title = "Cloud Cat",
            price = 220L,
            species = CritterSpecies.CAT,
            bodyColor = Color(0xFFB5A4FF),
            shadowColor = Color(0xFF7B66E0),
            highlightColor = Color(0xFFE1DAFF),
            cheekColor = Color(0xFFFF8DC1),
            accentColor = Color(0xFF4F3DA3),
            trailColors = listOf(Color(0xFFB5A4FF), Color(0xFFFFB6E6), Color(0xFF8CEAFF))
        ),
        CharacterDef(
            id = "tango",
            name = "Tango",
            title = "Swift Fox",
            price = 350L,
            species = CritterSpecies.FOX,
            bodyColor = Color(0xFFFF9347),
            shadowColor = Color(0xFFD65E18),
            highlightColor = Color(0xFFFFC89E),
            cheekColor = Color(0xFFFF5E7E),
            accentColor = Color(0xFFFFF6EB),
            trailColors = listOf(Color(0xFFFF9347), Color(0xFFFFDC4A), Color(0xFFFF5C8A))
        ),
        CharacterDef(
            id = "nova",
            name = "Nova",
            title = "Star Axolotl",
            price = 500L,
            species = CritterSpecies.AXOLOTL,
            bodyColor = Color(0xFF64D8FF),
            shadowColor = Color(0xFF2395D1),
            highlightColor = Color(0xFFC9F2FF),
            cheekColor = Color(0xFFFF7DB8),
            accentColor = Color(0xFFFF5EA8),
            trailColors = listOf(Color(0xFF64D8FF), Color(0xFFFF7DB8), Color(0xFFFFE04F), Color(0xFFFFFFFF))
        )
    )

    val allowedIds: Set<String> = all.map { it.id }.toSet()

    fun byId(id: String): CharacterDef = all.firstOrNull { it.id == id } ?: all.first()
}

// --- Firestore Models ---

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Sky Jumper",
    val bestScore: Long = 0L,
    val totalCoins: Long = 0L,
    val totalRuns: Long = 0L,
    val selectedCharacterId: String = "pip",
    val unlockedCharacterIds: List<String> = listOf("pip"),
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Sky Jumper",
    val bestScore: Long = 0L,
    val selectedCharacterId: String = "pip",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- Game Simulation Models ---

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class PlatformKind {
    STANDARD,
    MOVING_VERTICAL,
    CRUMBLE
}

data class GamePlatform(
    val id: Int,
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val colorIndex: Int,
    val kind: PlatformKind,
    val baseY: Float = y,
    val moveAmp: Float = 0f,
    val moveSpeed: Float = 0f,
    val movePhase: Float = 0f,
    var scored: Boolean = false,
    var steppedOn: Boolean = false,
    var crumbleTimer: Float = 0f,
    var fallen: Boolean = false,
    var bounceOffset: Float = 0f
)

data class GameCoin(
    val id: Int,
    var x: Float,
    var y: Float,
    val baseY: Float = y,
    val bobPhase: Float = 0f,
    var collected: Boolean = false
)

data class GameSpike(
    val id: Int,
    val platformId: Int,
    val offsetX: Float,
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float
)

data class GameParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    val isStar: Boolean = false
)

data class SkyCloud(
    var x: Float,
    val y: Float,
    val scale: Float,
    val speedFactor: Float,
    val alpha: Float
)

data class FloatingPopup(
    var x: Float,
    var y: Float,
    var text: String,
    var color: Color,
    var life: Float,
    var maxLife: Float
)

enum class CritterExpression {
    HAPPY,
    EXCITED,
    WHOA,
    BONK
}

data class RunSummary(
    val score: Long,
    val coinsCollected: Long,
    val isNewBest: Boolean,
    val bestAfterRun: Long
)

data class GameSnapshot(
    val phase: GamePhase = GamePhase.READY,
    val score: Long = 0L,
    val coinsCollected: Long = 0L,
    val comboCount: Int = 0,
    val speedMultiplier: Float = 1f,
    val worldTime: Float = 0f,
    val scrollOffset: Float = 0f,
    val playerX: Float = 0.24f,
    val playerY: Float = 0.5f,
    val playerRadius: Float = 0.042f,
    val playerVy: Float = 0f,
    val squashX: Float = 1f,
    val squashY: Float = 1f,
    val rotationDeg: Float = 0f,
    val expression: CritterExpression = CritterExpression.HAPPY,
    val jumpsUsed: Int = 0,
    val screenShake: Float = 0f,
    val deathFlash: Float = 0f,
    val platforms: List<GamePlatform> = emptyList(),
    val coins: List<GameCoin> = emptyList(),
    val spikes: List<GameSpike> = emptyList(),
    val particles: List<GameParticle> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val clouds: List<SkyCloud> = emptyList(),
    val lastSummary: RunSummary? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
