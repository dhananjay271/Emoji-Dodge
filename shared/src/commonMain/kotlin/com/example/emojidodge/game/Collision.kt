package com.example.emojidodge.game

data class HitRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

fun HitRect.overlaps(other: HitRect): Boolean =
    !(right < other.left || left > other.right || bottom < other.top || top > other.bottom)

fun playerHitRect(metrics: LayoutMetrics, playerXFraction: Float): HitRect {
    val cx = playerXFraction * metrics.widthPx
    val cy = metrics.heightPx - metrics.playerSizePx * 0.85f
    val half = metrics.playerSizePx * 0.45f
    return HitRect(
        left = cx - half,
        top = cy - half,
        right = cx + half,
        bottom = cy + half,
    )
}

fun emojiHitRect(metrics: LayoutMetrics, emoji: FallingEmoji): HitRect {
    val cx = emoji.xFraction * metrics.widthPx
    val half = metrics.emojiSizePx * 0.42f
    return HitRect(
        left = cx - half,
        top = emoji.yPx - half,
        right = cx + half,
        bottom = emoji.yPx + half,
    )
}

fun collidesWithAnyObstacle(state: GameState, metrics: LayoutMetrics): Boolean {
    val player = playerHitRect(metrics, state.playerXFraction)
    return state.obstacles.any { emoji -> player.overlaps(emojiHitRect(metrics, emoji)) }
}

fun collidingObstacleIds(state: GameState, metrics: LayoutMetrics): Set<Long> {
    val player = playerHitRect(metrics, state.playerXFraction)
    return state.obstacles
        .filter { player.overlaps(emojiHitRect(metrics, it)) }
        .map { it.id }
        .toSet()
}
