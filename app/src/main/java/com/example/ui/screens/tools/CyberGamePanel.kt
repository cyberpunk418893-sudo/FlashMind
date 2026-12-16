package com.example.ui.screens.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CyberSoundEngine
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class GameShellPhase {
    TITLE,
    PLAYING,
    PAUSED,
    GAME_OVER
}

private enum class FallingEntityKind {
    DATA_NODE,
    POWER_ORB,
    HAZARD_SHARD
}

private data class FallingEntity(
    var xNorm: Float,
    var yNorm: Float,
    var speedNorm: Float,
    var radiusNorm: Float,
    val kind: FallingEntityKind,
    var rotation: Float = 0f
)

private data class ParticleDot(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    val color: Color
)

@Composable
fun CyberGamePanel() {
    val soundEngine = remember { CyberSoundEngine() }
    var phase by remember { mutableStateOf(GameShellPhase.TITLE) }
    var isMuted by remember { mutableStateOf(false) }

    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(1) }
    var shields by remember { mutableIntStateOf(3) }
    var waveLevel by remember { mutableIntStateOf(1) }

    // Simulation state kept in plain mutable objects so Canvas redraws at 60fps without recomposing UI wrappers
    val sim = remember {
        object {
            var playerX = 0.5f
            var targetX = 0.5f
            var empRadius = 0f
            var empActive = false
            var empCooldown = 0f
            var hitFlash = 0f
            var hitstopTimer = 0f
            var shakeTimer = 0f
            var spawnTimer = 0f
            var bgScroll = 0f
            var elapsed = 0f
            val entities = mutableListOf<FallingEntity>()
            val particles = mutableListOf<ParticleDot>()
            var frameTick by mutableLongStateOf(0L)
        }
    }

    fun resetAndStartGame() {
        sim.playerX = 0.5f
        sim.targetX = 0.5f
        sim.empRadius = 0f
        sim.empActive = false
        sim.empCooldown = 0f
        sim.hitFlash = 0f
        sim.hitstopTimer = 0f
        sim.shakeTimer = 0f
        sim.spawnTimer = 0.2f
        sim.elapsed = 0f
        sim.entities.clear()
        sim.particles.clear()
        score = 0
        combo = 1
        shields = 3
        waveLevel = 1
        phase = GameShellPhase.PLAYING
    }

    fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + Random.nextDouble(-0.25, 0.25)
            val speed = Random.nextFloat() * 0.45f + 0.18f
            sim.particles += ParticleDot(
                xNorm = x,
                yNorm = y,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                life = 0.38f,
                maxLife = 0.38f,
                color = color
            )
        }
    }

    LaunchedEffect(phase) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val rawDt = (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                val dt = rawDt.coerceIn(0f, 0.05f)

                sim.bgScroll = (sim.bgScroll + dt * 0.25f) % 1f

                if (phase == GameShellPhase.PLAYING) {
                    if (sim.hitstopTimer > 0f) {
                        sim.hitstopTimer = (sim.hitstopTimer - dt).coerceAtLeast(0f)
                    } else {
                        sim.elapsed += dt
                        waveLevel = 1 + (sim.elapsed / 14f).toInt()
                        val difficultyScale = 1f + (waveLevel - 1) * 0.18f

                        // Smooth exponential player damping
                        val blend = 1f - kotlin.math.exp(-16f * dt)
                        sim.playerX += (sim.targetX - sim.playerX) * blend
                        sim.playerX = sim.playerX.coerceIn(0.08f, 0.92f)

                        if (sim.empCooldown > 0f) sim.empCooldown = (sim.empCooldown - dt).coerceAtLeast(0f)
                        if (sim.hitFlash > 0f) sim.hitFlash = (sim.hitFlash - dt * 3f).coerceAtLeast(0f)
                        if (sim.shakeTimer > 0f) sim.shakeTimer = (sim.shakeTimer - dt).coerceAtLeast(0f)

                        if (sim.empActive) {
                            sim.empRadius += dt * 0.85f
                            if (sim.empRadius > 0.34f) {
                                sim.empActive = false
                                sim.empRadius = 0f
                            }
                        }

                        // Spawn entities
                        sim.spawnTimer -= dt
                        if (sim.spawnTimer <= 0f) {
                            sim.spawnTimer = (0.62f / difficultyScale).coerceAtLeast(0.24f)
                            val roll = Random.nextFloat()
                            val kind = when {
                                roll < 0.45f -> FallingEntityKind.HAZARD_SHARD
                                roll < 0.88f -> FallingEntityKind.DATA_NODE
                                else -> FallingEntityKind.POWER_ORB
                            }
                            sim.entities += FallingEntity(
                                xNorm = Random.nextFloat() * 0.82f + 0.09f,
                                yNorm = -0.05f,
                                speedNorm = (Random.nextFloat() * 0.22f + 0.30f) * difficultyScale,
                                radiusNorm = if (kind == FallingEntityKind.HAZARD_SHARD) 0.036f else 0.030f,
                                kind = kind
                            )
                        }

                        val playerY = 0.84f
                        val playerR = 0.045f
                        val iterator = sim.entities.iterator()
                        while (iterator.hasNext()) {
                            val e = iterator.next()
                            e.yNorm += e.speedNorm * dt
                            e.rotation += dt * 180f

                            // EMP pulse destroys nearby hazard shards
                            if (sim.empActive && e.kind == FallingEntityKind.HAZARD_SHARD) {
                                val distEmp = hypot(e.xNorm - sim.playerX, e.yNorm - playerY)
                                if (distEmp <= sim.empRadius) {
                                    spawnBurst(e.xNorm, e.yNorm, NeonCyan, 10)
                                    score += 15 * combo
                                    if (score > highScore) highScore = score
                                    soundEngine.playPickup()
                                    iterator.remove()
                                    continue
                                }
                            }

                            val distPlayer = hypot(e.xNorm - sim.playerX, e.yNorm - playerY)
                            if (distPlayer <= playerR + e.radiusNorm) {
                                when (e.kind) {
                                    FallingEntityKind.DATA_NODE -> {
                                        score += 10 * combo
                                        combo = (combo + 1).coerceAtMost(8)
                                        if (score > highScore) highScore = score
                                        spawnBurst(e.xNorm, e.yNorm, NeonCyan, 8)
                                        soundEngine.playPickup()
                                    }
                                    FallingEntityKind.POWER_ORB -> {
                                        score += 30 * combo
                                        combo = (combo + 1).coerceAtMost(8)
                                        if (shields < 3) shields++
                                        if (score > highScore) highScore = score
                                        spawnBurst(e.xNorm, e.yNorm, Color(0xFFF59E0B), 14)
                                        soundEngine.playCombo()
                                    }
                                    FallingEntityKind.HAZARD_SHARD -> {
                                        shields--
                                        combo = 1
                                        sim.hitFlash = 1f
                                        sim.hitstopTimer = 0.055f
                                        sim.shakeTimer = 0.22f
                                        spawnBurst(e.xNorm, e.yNorm, NeonCrimson, 14)
                                        if (shields <= 0) {
                                            soundEngine.playGameOver()
                                            phase = GameShellPhase.GAME_OVER
                                        } else {
                                            soundEngine.playDamage()
                                        }
                                    }
                                }
                                iterator.remove()
                                continue
                            }

                            if (e.yNorm > 1.08f) {
                                if (e.kind == FallingEntityKind.DATA_NODE && combo > 1) {
                                    combo = 1
                                }
                                iterator.remove()
                            }
                        }

                        // Update particles
                        val pIter = sim.particles.iterator()
                        while (pIter.hasNext()) {
                            val p = pIter.next()
                            p.xNorm += p.vx * dt
                            p.yNorm += p.vy * dt
                            p.life -= dt
                            if (p.life <= 0f) pIter.remove()
                        }
                    }
                }
                sim.frameTick++
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberVoid)
            .testTag("cyber_game_viewport")
    ) {
        // Full-viewport 60fps Game Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(phase) {
                    detectDragGestures { change, _ ->
                        if (phase == GameShellPhase.PLAYING) {
                            change.consume()
                            sim.targetX = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                        }
                    }
                }
                .pointerInput(phase) {
                    detectTapGestures { offset ->
                        if (phase == GameShellPhase.PLAYING) {
                            sim.targetX = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                            if (sim.empCooldown <= 0f && !sim.empActive) {
                                sim.empActive = true
                                sim.empRadius = 0.05f
                                sim.empCooldown = 1.6f
                                soundEngine.playCombo()
                            }
                        }
                    }
                }
        ) {
            // Read frameTick so Compose invalidates the Canvas smoothly every frame
            val tick = sim.frameTick
            if (size.width <= 2f || size.height <= 2f) return@Canvas
            val w = size.width
            val h = size.height

            val shakeOffset = if (sim.shakeTimer > 0f) {
                Offset(
                    x = (Random.nextFloat() - 0.5f) * 16f * (sim.shakeTimer / 0.22f),
                    y = (Random.nextFloat() - 0.5f) * 16f * (sim.shakeTimer / 0.22f)
                )
            } else Offset.Zero

            // Background cyber grid
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF04060B), Color(0xFF0A1224), Color(0xFF130816))
                )
            )
            val cols = 8
            val colStep = w / cols
            for (c in 1 until cols) {
                drawLine(
                    color = NeonCyan.copy(alpha = 0.08f),
                    start = Offset(c * colStep, 0f),
                    end = Offset(c * colStep, h),
                    strokeWidth = 1.5f
                )
            }
            val rowSpacing = h / 10f
            val yOffset = (sim.bgScroll * rowSpacing) + (tick * 0f)
            for (r in -1..11) {
                val y = r * rowSpacing + yOffset
                drawLine(
                    color = NeonCyan.copy(alpha = 0.08f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5f
                )
            }

            // EMP shockwave
            if (sim.empActive) {
                val center = Offset(sim.playerX * w + shakeOffset.x, 0.84f * h + shakeOffset.y)
                drawCircle(
                    color = NeonCyan.copy(alpha = 0.55f),
                    radius = sim.empRadius * w,
                    center = center,
                    style = Stroke(width = 5f)
                )
            }

            // Falling nodes & shards
            sim.entities.forEach { entity ->
                val cx = entity.xNorm * w + shakeOffset.x
                val cy = entity.yNorm * h + shakeOffset.y
                val r = entity.radiusNorm * w
                when (entity.kind) {
                    FallingEntityKind.DATA_NODE -> {
                        drawCircle(color = NeonCyan.copy(alpha = 0.24f), radius = r * 1.5f, center = Offset(cx, cy))
                        drawCircle(color = NeonCyan, radius = r, center = Offset(cx, cy))
                        drawCircle(color = Color.White, radius = r * 0.42f, center = Offset(cx, cy))
                    }
                    FallingEntityKind.POWER_ORB -> {
                        val gold = Color(0xFFF59E0B)
                        drawCircle(color = gold.copy(alpha = 0.25f), radius = r * 1.7f, center = Offset(cx, cy))
                        drawCircle(color = gold, radius = r * 1.05f, center = Offset(cx, cy))
                    }
                    FallingEntityKind.HAZARD_SHARD -> {
                        // Telegraph streak
                        drawLine(
                            color = NeonCrimson.copy(alpha = 0.35f),
                            start = Offset(cx, cy - r * 3.2f),
                            end = Offset(cx, cy),
                            strokeWidth = 4f
                        )
                        drawRoundRect(
                            color = NeonCrimson,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.7f),
                            topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f),
                            size = Size(r * 0.9f, r * 0.9f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }

            // Particles
            sim.particles.forEach { p ->
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = 5f * alpha + 2f,
                    center = Offset(p.xNorm * w + shakeOffset.x, p.yNorm * h + shakeOffset.y)
                )
            }

            // Player Cyber Core ship
            val px = sim.playerX * w + shakeOffset.x
            val py = 0.84f * h + shakeOffset.y
            val pr = 0.045f * w
            drawCircle(
                color = (if (sim.hitFlash > 0f) NeonCrimson else NeonCyan).copy(alpha = 0.28f),
                radius = pr * 1.6f,
                center = Offset(px, py)
            )
            drawCircle(
                color = if (sim.hitFlash > 0f) NeonCrimson else NeonCyan,
                radius = pr,
                center = Offset(px, py),
                style = Stroke(width = 6f)
            )
            drawCircle(
                color = Color.White,
                radius = pr * 0.45f,
                center = Offset(px, py)
            )

            if (sim.hitFlash > 0f) {
                drawRect(color = NeonCrimson.copy(alpha = sim.hitFlash * 0.25f))
            }
        }

        // Perimeter HUD (<15% viewport, unobstructed playfield)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color(0xCC0B101D),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SCORE $score",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                        if (combo > 1) {
                            Text(
                                text = "x$combo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF59E0B)
                            )
                        }
                    }
                }

                Surface(
                    color = Color(0xCC0B101D),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = if (idx < shields) NeonCrimson else Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        isMuted = !isMuted
                        soundEngine.isMuted = isMuted
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xCC0B101D))
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Unmute sound" else "Mute sound",
                        tint = NeonCyan
                    )
                }
                if (phase == GameShellPhase.PLAYING || phase == GameShellPhase.PAUSED) {
                    IconButton(
                        onClick = {
                            phase = if (phase == GameShellPhase.PLAYING) GameShellPhase.PAUSED else GameShellPhase.PLAYING
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xCC0B101D))
                    ) {
                        Icon(
                            imageVector = if (phase == GameShellPhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = "Pause or resume game",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Title / Pause / Game Over Overlays
        if (phase != GameShellPhase.PLAYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA05070D)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xFF0E1424),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(listOf(NeonCyan, NeonCrimson)),
                            shape = RoundedCornerShape(24.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = when (phase) {
                                GameShellPhase.TITLE -> "AYZENIX: CYBER PULSE"
                                GameShellPhase.PAUSED -> "SYSTEM PAUSED"
                                GameShellPhase.GAME_OVER -> "CORE OVERLOAD"
                                GameShellPhase.PLAYING -> ""
                            },
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (phase == GameShellPhase.GAME_OVER) NeonCrimson else NeonCyan
                        )

                        if (phase == GameShellPhase.GAME_OVER || phase == GameShellPhase.PAUSED) {
                            Text(
                                text = "Score: $score  •  Best: $highScore  •  Wave $waveLevel",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = "Best Score: $highScore",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Drag to steer  •  Tap for EMP Pulse  •  Catch Cyan Nodes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                if (phase == GameShellPhase.PAUSED) {
                                    phase = GameShellPhase.PLAYING
                                } else {
                                    resetAndStartGame()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = Color(0xFF05070D)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cyber_game_start_button")
                        ) {
                            Icon(
                                imageVector = if (phase == GameShellPhase.GAME_OVER) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (phase) {
                                    GameShellPhase.TITLE -> "Start Mission"
                                    GameShellPhase.PAUSED -> "Resume"
                                    GameShellPhase.GAME_OVER -> "Play Again"
                                    GameShellPhase.PLAYING -> ""
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (phase == GameShellPhase.PAUSED) {
                            OutlinedButton(
                                onClick = { resetAndStartGame() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Restart Mission")
                            }
                        }
                    }
                }
            }
        }
    }
}
