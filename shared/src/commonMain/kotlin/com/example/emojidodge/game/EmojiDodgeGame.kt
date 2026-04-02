package com.example.emojidodge.game

import kotlin.math.max
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext

private const val SCORE_PER_SEC = 22f
private const val INVINCIBILITY_AFTER_HIT_SEC = 1.85f
/** Pixels per second downward at score 0; higher = reaches bottom faster. */
private const val BASE_FALL_SPEED = 540f
/** Extra px/s per score point — ramps difficulty as you survive. */
private const val SCORE_SPEED_BONUS = 1.05f
private const val SPAWN_INTERVAL_MIN_SEC = 0.22f
private const val SPAWN_INTERVAL_MAX_SEC = 0.72f

class EmojiDodgeGame {
    private var state: GameState = GameState.home()

    fun snapshot(): GameState = state

    fun goHome() {
        state = GameState.home()
    }

    fun startOrRestart() {
        state = GameState.playingFresh()
    }

    fun setPlayerXFraction(x: Float) {
        if (state.phase != GamePhase.Playing) return
        state = state.copy(playerXFraction = x.coerceIn(0.08f, 0.92f))
    }

    /**
     * Advances score (time-based), moves falling emojis, culls off-screen.
     * On collision: lose one life, clear hit emojis, grant brief invincibility; at 0 lives → Game Over.
     */
    fun tickFrame(dtSeconds: Float, metrics: LayoutMetrics): Boolean {
        if (state.phase != GamePhase.Playing) return false

        val nextScore = state.score + max(1, (dtSeconds * SCORE_PER_SEC).toInt())
        val moved = state.obstacles.map { e ->
            e.copy(yPx = e.yPx + e.speedPxPerSec * dtSeconds)
        }
        val kept = moved.filter { it.yPx <= metrics.heightPx + 120f }
        var inv = (state.invincibilitySec - dtSeconds).coerceAtLeast(0f)
        var next = state.copy(score = nextScore, obstacles = kept, invincibilitySec = inv)

        if (inv <= 0f) {
            val hitIds = collidingObstacleIds(next, metrics)
            if (hitIds.isNotEmpty()) {
                val survived = next.obstacles.filter { it.id !in hitIds }
                val newLives = next.lives - 1
                if (newLives <= 0) {
                    state = next.copy(
                        phase = GamePhase.GameOver,
                        obstacles = survived,
                        lives = 0,
                        invincibilitySec = 0f,
                    )
                    return true
                }
                next = next.copy(
                    obstacles = survived,
                    lives = newLives,
                    invincibilitySec = INVINCIBILITY_AFTER_HIT_SEC,
                )
            }
        }

        state = next
        return false
    }

    fun spawnEmoji(metrics: LayoutMetrics, random: Random = Random.Default) {
        if (state.phase != GamePhase.Playing) return
        val speed = BASE_FALL_SPEED + state.score * SCORE_SPEED_BONUS
        val emoji = FallingEmoji(
            id = state.nextId,
            glyph = EMOJI_GLYPHS.random(random),
            xFraction = random.nextFloat().coerceIn(0.12f, 0.88f),
            yPx = -80f,
            speedPxPerSec = speed,
        )
        state = state.copy(
            obstacles = state.obstacles + emoji,
            nextId = state.nextId + 1L,
        )
    }

    fun spawnDelayMillis(): Long {
        val scoreFactor = (state.score / 1800f).coerceAtMost(0.42f)
        val spawnEverySec =
            (SPAWN_INTERVAL_MAX_SEC - scoreFactor).coerceAtLeast(SPAWN_INTERVAL_MIN_SEC)
        return (spawnEverySec * 1000L).toLong().coerceAtLeast(32L)
    }

    suspend fun runSpawnLoop(
        isPlaying: () -> Boolean,
        layout: () -> LayoutMetrics,
        random: Random = Random.Default,
    ) {
        while (coroutineContext.isActive && isPlaying()) {
            delay(spawnDelayMillis())
            if (!isPlaying()) break
            spawnEmoji(layout(), random)
        }
    }
}
