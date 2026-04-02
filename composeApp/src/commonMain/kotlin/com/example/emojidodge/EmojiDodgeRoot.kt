package com.example.emojidodge

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emojidodge.game.EmojiDodgeGame
import com.example.emojidodge.game.GamePhase
import com.example.emojidodge.game.GameState
import com.example.emojidodge.game.LayoutMetrics

@Composable
fun EmojiDodgeRoot() {
    val game = remember { EmojiDodgeGame() }
    var render by remember { mutableIntStateOf(0) }
    val snapshot = remember(render) { game.snapshot() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val playerSizePx = with(density) { 52.dp.toPx() }
        val emojiSizePx = with(density) { 44.sp.toPx() }
        val metrics = remember(wPx, hPx, playerSizePx, emojiSizePx) {
            LayoutMetrics(
                widthPx = wPx,
                heightPx = hPx,
                playerSizePx = playerSizePx,
                emojiSizePx = emojiSizePx,
            )
        }

        LaunchedEffect(snapshot.phase, wPx, hPx, playerSizePx, emojiSizePx) {
            if (snapshot.phase != GamePhase.Playing) return@LaunchedEffect
            var lastT = 0L
            while (game.snapshot().phase == GamePhase.Playing) {
                withFrameMillis { t ->
                    if (lastT == 0L) {
                        lastT = t
                        return@withFrameMillis
                    }
                    val dt = (t - lastT).coerceAtMost(100L) / 1000f
                    lastT = t
                    game.tickFrame(dt, metrics)
                    render++
                }
            }
        }

        LaunchedEffect(snapshot.phase, wPx, hPx, playerSizePx, emojiSizePx) {
            if (snapshot.phase != GamePhase.Playing) return@LaunchedEffect
            game.runSpawnLoop(
                isPlaying = { game.snapshot().phase == GamePhase.Playing },
                layout = { metrics },
            )
        }

        val playModifier = Modifier
            .fillMaxSize()
            .pointerInput(snapshot.phase, maxWidth) {
                if (snapshot.phase != GamePhase.Playing) return@pointerInput
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                    val next =
                        game.snapshot().playerXFraction + dragAmount / widthPx
                    game.setPlayerXFraction(next)
                    render++
                }
            }
            .pointerInput(snapshot.phase, maxWidth) {
                if (snapshot.phase != GamePhase.Playing) return@pointerInput
                detectTapGestures { offset ->
                    val half = size.width / 2f
                    val step = 0.07f
                    val x = game.snapshot().playerXFraction
                    val next =
                        if (offset.x < half) x - step else x + step
                    game.setPlayerXFraction(next)
                    render++
                }
            }

        Box(modifier = if (snapshot.phase == GamePhase.Playing) playModifier else Modifier.fillMaxSize()) {
            when (snapshot.phase) {
                GamePhase.Home -> HomeContent(
                    onStart = {
                        game.startOrRestart()
                        render++
                    },
                )
                GamePhase.Playing -> GameplayCanvas(
                    snapshot = game.snapshot(),
                    renderTick = render,
                    emojiStyle = TextStyle(fontSize = 44.sp, color = Color(0xFF37474F)),
                    playerStyle = TextStyle(fontSize = 52.sp, color = Color(0xFF1565C0)),
                    playerSizePx = playerSizePx,
                )
                GamePhase.GameOver -> GameOverContent(
                    score = snapshot.score,
                    maxLives = snapshot.maxLives,
                    onPlayAgain = {
                        game.startOrRestart()
                        render++
                    },
                )
            }
        }
    }
}

private val HomeSkyGradient = listOf(Color(0xFFB3E5FC), Color(0xFF4FC3F7), Color(0xFF0288D1))
private val GameSkyGradient = listOf(Color(0xFFE1F5FE), Color(0xFF81D4FA), Color(0xFF4FC3F7))

@Composable
private fun HomeContent(onStart: () -> Unit) {
    val float = rememberInfiniteTransition(label = "homeFloat")
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = HomeSkyGradient,
                        center = Offset(size.width * 0.5f, size.height * 0.28f),
                        radius = size.maxDimension * 1.05f,
                    ),
                )
            },
    ) {
        val w = maxWidth
        val h = maxHeight
        Box(modifier = Modifier.fillMaxSize()) {
            HomeFloatingEmoji(
                glyph = "🎮",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = w * 0.05f, top = h * 0.07f),
                transition = float,
                seed = 0,
                fontSize = 38.sp,
            )
            HomeFloatingEmoji(
                glyph = "🌈",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = w * 0.05f, top = h * 0.1f),
                transition = float,
                seed = 1,
                fontSize = 42.sp,
            )
            HomeFloatingEmoji(
                glyph = "🤩",
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = w * 0.03f),
                transition = float,
                seed = 2,
                fontSize = 36.sp,
            )
            HomeFloatingEmoji(
                glyph = "🦑",
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = w * 0.03f),
                transition = float,
                seed = 3,
                fontSize = 40.sp,
            )
            HomeFloatingEmoji(
                glyph = "✨",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = w * 0.1f, bottom = h * 0.2f),
                transition = float,
                seed = 4,
                fontSize = 34.sp,
            )
            HomeFloatingEmoji(
                glyph = "🎯",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = w * 0.1f, bottom = h * 0.2f),
                transition = float,
                seed = 5,
                fontSize = 36.sp,
            )
            HomeFloatingEmoji(
                glyph = "🚀",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = h * 0.04f),
                transition = float,
                seed = 6,
                fontSize = 32.sp,
            )
            HomeFloatingEmoji(
                glyph = "🍕",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = h * 0.08f),
                transition = float,
                seed = 7,
                fontSize = 30.sp,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
            Text(
                text = "EM😂JI",
                style = TextStyle(
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFEB3B), Color(0xFFFF9800)),
                    ),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.28f),
                        offset = Offset(4f, 5f),
                        blurRadius = 8f,
                    ),
                ),
            )
            Text(
                text = "DODGE",
                style = TextStyle(
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFB2EBF2)),
                    ),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.22f),
                        offset = Offset(3f, 4f),
                        blurRadius = 6f,
                    ),
                ),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                InstructionPill(
                    text = "Dodge!",
                    emoji = "😤",
                    color = Color(0xFFE53935),
                    modifier = Modifier.weight(1f),
                )
                InstructionPill(
                    text = "Survive!",
                    emoji = "🙂",
                    color = Color(0xFF1E88E5),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Learn to dodge, not catch. 😂",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Spacer(modifier = Modifier.height(28.dp))
            AnimatedPlayButton(onClick = onStart)
            }
        }
    }
}

@Composable
private fun HomeFloatingEmoji(
    glyph: String,
    modifier: Modifier,
    transition: InfiniteTransition,
    seed: Int,
    fontSize: androidx.compose.ui.unit.TextUnit,
) {
    val bob by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500 + seed * 140, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob$seed",
    )
    val rot by transition.animateFloat(
        initialValue = when (seed % 4) {
            0 -> -16f
            1 -> -22f
            2 -> -11f
            else -> -8f
        },
        targetValue = when (seed % 4) {
            0 -> 16f
            1 -> 22f
            2 -> 11f
            else -> 8f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (seed % 4) {
                    1 -> 1400 + seed * 50
                    else -> 2100 + seed * 85
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rot$seed",
    )
    val scale by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300 + seed * 110, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sc$seed",
    )
    val sway by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900 + seed * 75, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sway$seed",
    )
    val shimmer by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700 + seed * 40, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sh$seed",
    )
    val emojiRotationDeg = when (seed % 4) {
        1 -> rot * 1.15f
        2 -> rot * 0.4f
        3 -> rot * 0.6f
        else -> rot * 0.9f
    }
    val scaleXY = when (seed % 3) {
        0 -> scale
        1 -> 0.94f + (scale - 0.88f) * 0.7f
        else -> 0.92f + (scale - 0.88f) * 0.55f
    }
    val offsetX = when (seed % 3) {
        0 -> sway
        2 -> sway * 1.3f
        else -> 0f
    }
    Text(
        text = glyph,
        fontSize = fontSize,
        modifier = modifier
            .offset(x = offsetX.dp, y = bob.dp)
            .graphicsLayer {
                rotationZ = emojiRotationDeg
                scaleX = scaleXY
                scaleY = scaleXY
            }
            .alpha(shimmer * 0.95f),
    )
}

@Composable
private fun AnimatedPlayButton(onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "playBtn")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringSc",
    )
    val ringAlpha by pulse.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringAl",
    )
    val btnBreath by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )
    val sheenShift by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sheen",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = if (pressed) 0.93f else 1f
    val combinedScale = btnBreath * pressScale

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 288.dp)
                .height(70.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    alpha = ringAlpha
                }
                .border(
                    width = 3.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.75f),
                            Color(0xFFFFEA00).copy(alpha = 0.9f),
                            Color.White.copy(alpha = 0.75f),
                        ),
                        startX = sheenShift * 80f,
                        endX = sheenShift * 80f + 400f,
                    ),
                    shape = RoundedCornerShape(35.dp),
                ),
        )
        Box(
            modifier = Modifier
                .widthIn(min = 268.dp)
                .height(62.dp)
                .graphicsLayer {
                    scaleX = ringScale * 0.97f
                    scaleY = ringScale * 0.97f
                    alpha = ringAlpha * 0.65f
                }
                .border(
                    width = 2.dp,
                    color = Color(0xFFFF6F00).copy(alpha = 0.45f),
                    shape = RoundedCornerShape(31.dp),
                ),
        )
        Button(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .widthIn(min = 252.dp)
                .heightIn(min = 56.dp)
                .graphicsLayer {
                    scaleX = combinedScale
                    scaleY = combinedScale
                }
                .clip(RoundedCornerShape(28.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFEE58),
                            Color(0xFFFFCA28),
                            Color(0xFFFF9100),
                            Color(0xFFFF6D00),
                        ),
                        start = Offset(0f + sheenShift * 120f, 0f),
                        end = Offset(280f + sheenShift * 80f, 90f),
                    ),
                ),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color.White,
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 12.dp,
                pressedElevation = 4.dp,
            ),
        ) {
            Text(
                text = "▶  START GAME",
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.4f),
                        offset = Offset(0f, 2f),
                        blurRadius = 5f,
                    ),
                ),
            )
        }
    }
}

@Composable
private fun InstructionPill(
    text: String,
    emoji: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun GameplayCanvas(
    snapshot: GameState,
    renderTick: Int,
    emojiStyle: TextStyle,
    playerStyle: TextStyle,
    playerSizePx: Float,
) {
    val textMeasurer = rememberTextMeasurer()
    val blinkInvincible =
        snapshot.invincibilitySec > 0f && (renderTick / 5) % 2 == 0
    val playerAlpha =
        if (snapshot.invincibilitySec > 0f) {
            if (blinkInvincible) 0.38f else 0.95f
        } else {
            1f
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = GameSkyGradient,
                        startY = 0f,
                        endY = size.height,
                    ),
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            snapshot.obstacles.forEach { obs ->
                val layout = textMeasurer.measure(
                    text = AnnotatedString(obs.glyph),
                    style = emojiStyle,
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        x = obs.xFraction * size.width - layout.size.width / 2f,
                        y = obs.yPx,
                    ),
                )
            }
            val playerDrawStyle = playerStyle.copy(
                color = Color(0xFF1565C0).copy(alpha = playerAlpha),
            )
            val playerLayout = textMeasurer.measure(
                text = AnnotatedString("🙂"),
                style = playerDrawStyle,
            )
            val cx = snapshot.playerXFraction * size.width
            val cy = size.height - playerSizePx * 0.85f
            drawText(
                textLayoutResult = playerLayout,
                topLeft = Offset(
                    x = cx - playerLayout.size.width / 2f,
                    y = cy - playerLayout.size.height / 2f,
                ),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Score\n${snapshot.score}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0D47A1),
                lineHeight = 20.sp,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Life line",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF37474F),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                LifeLineRow(lives = snapshot.lives, maxLives = snapshot.maxLives)
            }
        }
    }
}

@Composable
private fun LifeLineRow(lives: Int, maxLives: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(maxLives) { index ->
            Text(
                text = if (index < lives) "❤️" else "♡",
                fontSize = 22.sp,
                color = if (index < lives) Color.Unspecified else Color(0xFF90A4AE),
            )
        }
    }
}

@Composable
private fun GameOverContent(score: Int, maxLives: Int, onPlayAgain: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE082), Color(0xFFFFB74D), Color(0xFFFF8A65)),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = size.maxDimension,
                    ),
                )
            }
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Game Over",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = Color(0xFFBF360C),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "All $maxLives lives used up",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF5D4037),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LifeLineRow(lives = 0, maxLives = maxLives)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Final score",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF6D4C41),
            )
            Text(
                text = "$score",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3E2723),
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .widthIn(min = 220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF29B6F6), Color(0xFF0288D1)),
                        ),
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
            ) {
                Text("Play again", fontWeight = FontWeight.Bold)
            }
        }
    }
}
