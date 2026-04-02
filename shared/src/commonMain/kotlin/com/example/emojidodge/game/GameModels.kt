package com.example.emojidodge.game

data class FallingEmoji(
    val id: Long,
    val glyph: String,
    val xFraction: Float,
    val yPx: Float,
    val speedPxPerSec: Float,
)

enum class GamePhase {
    Home,
    Playing,
    GameOver,
}

const val MAX_LIVES = 3

data class GameState(
    val phase: GamePhase,
    val score: Int,
    val playerXFraction: Float,
    val obstacles: List<FallingEmoji>,
    val nextId: Long,
    val lives: Int,
    val maxLives: Int,
    /** Seconds remaining of post-hit invincibility (no extra life loss while positive). */
    val invincibilitySec: Float,
) {
    companion object {
        fun home(): GameState =
            GameState(
                phase = GamePhase.Home,
                score = 0,
                playerXFraction = 0.5f,
                obstacles = emptyList(),
                nextId = 0L,
                lives = MAX_LIVES,
                maxLives = MAX_LIVES,
                invincibilitySec = 0f,
            )

        fun playingFresh(): GameState =
            GameState(
                phase = GamePhase.Playing,
                score = 0,
                playerXFraction = 0.5f,
                obstacles = emptyList(),
                nextId = 0L,
                lives = MAX_LIVES,
                maxLives = MAX_LIVES,
                invincibilitySec = 0f,
            )
    }
}

data class LayoutMetrics(
    val widthPx: Float,
    val heightPx: Float,
    val playerSizePx: Float,
    val emojiSizePx: Float,
)

/** Obstacles & variety for spawns — faces, symbols, food, objects, creatures. */
internal val EMOJI_GLYPHS = listOf(
    "😈", "👻", "💀", "👹", "🤡", "💩", "🦠",
    "🔥", "⚡", "☄️", "💥", "🌪️", "🧨", "💣",
    "🎃", "🪨", "🗿", "🦴", "🪩", "🎯", "🎲",
    "🍕", "🍔", "🌶️", "🧿", "🔮", "✨", "🌈",
    "🐙", "🦀", "🐍", "🦇", "🦖", "👾", "🎮",
    "🏀", "⚽", "🎪", "🚀", "🛸", "📌", "⚓",
)
