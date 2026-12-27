package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.model.CharacterDef
import com.example.model.CritterExpression
import com.example.model.GameCoin
import com.example.model.GameParticle
import com.example.model.GamePhase
import com.example.model.GamePlatform
import com.example.model.GameSnapshot
import com.example.model.GameSpike
import com.example.model.FloatingPopup
import com.example.model.PlatformKind
import com.example.model.RunSummary
import com.example.model.SkyCloud
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Resolution-independent 2D platform runner simulation.
 * Vertical world space is normalized [0f = top, 1f = bottom].
 * Horizontal space spans [0f, worldAspect] so gameplay feels identical on phones and tablets.
 */
class ColorJumpEngine(
    private val onJump: () -> Unit = {},
    private val onDoubleJump: () -> Unit = {},
    private val onLand: () -> Unit = {},
    private val onCoin: (combo: Int) -> Unit = {},
    private val onGameOver: (RunSummary) -> Unit = {}
) {
    private val rng = Random(System.currentTimeMillis())

    var worldAspect: Float = 0.56f
        set(value) {
            field = value.coerceIn(0.42f, 2.2f)
        }

    var activeCharacter: CharacterDef? = null
    var currentBestScore: Long = 0L

    private var phase: GamePhase = GamePhase.READY
    private var score: Long = 0L
    private var coinsCollected: Long = 0L
    private var comboCount: Int = 0
    private var comboTimer: Float = 0f
    private var speedMultiplier: Float = 1f
    private var worldTime: Float = 0f
    private var scrollOffset: Float = 0f

    // Player kinematics
    private val playerRadius = 0.039f
    private var playerX = 0.24f
    private var playerY = 0.55f
    private var playerVy = 0f
    private var grounded = false
    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    private var jumpsUsed = 0
    private var squashX = 1f
    private var squashY = 1f
    private var rotationDeg = 0f
    private var expression = CritterExpression.HAPPY
    private var screenShake = 0f
    private var deathFlash = 0f
    private var trailTimer = 0f

    private var nextId = 1
    private val platforms = mutableListOf<GamePlatform>()
    private val coins = mutableListOf<GameCoin>()
    private val spikes = mutableListOf<GameSpike>()
    private val particles = mutableListOf<GameParticle>()
    private val popups = mutableListOf<FloatingPopup>()
    private val clouds = mutableListOf<SkyCloud>()
    private var lastSummary: RunSummary? = null

    private val gravity = 2.65f
    private val jumpVelocity = -1.03f
    private val doubleJumpVelocity = -0.94f
    private val baseSpeed = 0.44f
    private val maxSpeedMult = 1.95f
    private val platformHeight = 0.042f

    init {
        initClouds()
        resetToReady()
    }

    private fun initClouds() {
        clouds.clear()
        val ys = listOf(0.11f, 0.19f, 0.28f, 0.15f, 0.36f, 0.24f)
        ys.forEachIndexed { idx, y ->
            clouds.add(
                SkyCloud(
                    x = (idx * 0.38f) % 2.2f,
                    y = y,
                    scale = 0.65f + (idx % 3) * 0.25f,
                    speedFactor = 0.12f + (idx % 3) * 0.05f,
                    alpha = 0.68f + (idx % 2) * 0.18f
                )
            )
        }
    }

    fun resetToReady() {
        phase = GamePhase.READY
        score = 0L
        coinsCollected = 0L
        comboCount = 0
        comboTimer = 0f
        speedMultiplier = 1f
        playerX = (worldAspect * 0.30f).coerceIn(0.16f, 0.34f)
        playerY = 0.56f
        playerVy = 0f
        grounded = true
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        jumpsUsed = 0
        squashX = 1f
        squashY = 1f
        rotationDeg = 0f
        expression = CritterExpression.HAPPY
        screenShake = 0f
        deathFlash = 0f
        lastSummary = null

        platforms.clear()
        coins.clear()
        spikes.clear()
        particles.clear()
        popups.clear()

        // Starter wide platform directly under player
        val startPlat = GamePlatform(
            id = nextId++,
            x = playerX - 0.16f,
            y = 0.60f,
            width = 0.44f,
            height = platformHeight,
            colorIndex = 0,
            kind = PlatformKind.STANDARD,
            scored = true,
            steppedOn = true
        )
        platforms.add(startPlat)
        ensurePlatformsSpawned()
    }

    fun startRun() {
        resetToReady()
        phase = GamePhase.PLAYING
        performJump(isDouble = false)
    }

    fun pause() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
        }
    }

    fun resume() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun onTap() {
        when (phase) {
            GamePhase.READY -> startRun()
            GamePhase.PLAYING -> {
                jumpBufferTimer = 0.13f
                tryConsumeJump()
            }
            GamePhase.PAUSED -> resume()
            GamePhase.GAME_OVER -> Unit
        }
    }

    private fun tryConsumeJump() {
        if (grounded || coyoteTimer > 0f) {
            performJump(isDouble = false)
            jumpBufferTimer = 0f
        } else if (jumpsUsed < 2) {
            performJump(isDouble = true)
            jumpBufferTimer = 0f
        }
    }

    private fun performJump(isDouble: Boolean) {
        playerVy = if (isDouble) doubleJumpVelocity else jumpVelocity
        grounded = false
        coyoteTimer = 0f
        jumpsUsed = if (isDouble) 2 else 1
        squashX = if (isDouble) 0.74f else 0.78f
        squashY = if (isDouble) 1.32f else 1.26f
        rotationDeg = if (isDouble) -18f else -8f
        expression = if (isDouble) CritterExpression.EXCITED else CritterExpression.HAPPY

        val colors = activeCharacter?.trailColors
            ?: listOf(Color(0xFF4BE8B8), Color(0xFFFFFFFF))
        val count = if (isDouble) 14 else 9
        repeat(count) { i ->
            val angle = PI * 0.15 + rng.nextFloat() * PI * 0.70
            val speed = (0.18f + rng.nextFloat() * 0.34f) * (if (isDouble) 1.3f else 1f)
            particles.add(
                GameParticle(
                    x = playerX + (rng.nextFloat() - 0.5f) * 0.03f,
                    y = playerY + playerRadius * 0.7f,
                    vx = (cos(angle) * speed * 0.9f).toFloat(),
                    vy = (sin(angle) * speed * 0.6f).toFloat(),
                    radius = 0.007f + rng.nextFloat() * 0.009f,
                    color = colors[i % colors.size],
                    life = 0.42f + rng.nextFloat() * 0.18f,
                    maxLife = 0.6f,
                    isStar = isDouble && i % 3 == 0
                )
            )
        }
        if (isDouble) onDoubleJump() else onJump()
    }

    fun step(rawDt: Float): GameSnapshot {
        val dt = rawDt.coerceIn(0f, 0.045f)
        worldTime += dt

        // Update drifting clouds always (even on READY/Home live sky preview)
        clouds.forEach { cloud ->
            val speed = if (phase == GamePhase.PLAYING) baseSpeed * speedMultiplier else 0.08f
            cloud.x -= speed * cloud.speedFactor * dt
            if (cloud.x < -0.35f) {
                cloud.x = worldAspect + 0.35f + rng.nextFloat() * 0.25f
            }
        }

        // Decay screen shake & death flash
        screenShake = (screenShake - dt * 2.8f).coerceAtLeast(0f)
        deathFlash = (deathFlash - dt * 2.5f).coerceAtLeast(0f)

        // Update particles & floating popups
        updateParticles(dt)
        updatePopups(dt)

        if (phase == GamePhase.READY) {
            // Cheerful idle bounce on starter platform
            val bob = abs(sin(worldTime * 3.8f))
            val startPlatY = platforms.firstOrNull()?.y ?: 0.60f
            playerX = (worldAspect * 0.30f).coerceIn(0.16f, 0.34f)
            platforms.firstOrNull()?.let { it.x = playerX - it.width * 0.5f }
            playerY = startPlatY - playerRadius - bob * 0.065f
            squashX = 1f + (1f - bob) * 0.09f - bob * 0.04f
            squashY = 1f - (1f - bob) * 0.09f + bob * 0.04f
            rotationDeg = sin(worldTime * 3.8f) * 3.5f
            expression = CritterExpression.HAPPY
            coins.forEach { c ->
                c.y = c.baseY + sin(worldTime * 3.8f + c.bobPhase) * 0.011f
            }
            return buildSnapshot()
        }

        if (phase != GamePhase.PLAYING) {
            return buildSnapshot()
        }

        // Keep horizontal anchor synced smoothly when screen rotates/resizes
        val targetX = (worldAspect * 0.28f).coerceIn(0.16f, 0.36f)
        playerX += (targetX - playerX) * (dt * 6f).coerceAtMost(1f)

        // Progressive difficulty ramp
        speedMultiplier = (1f + score * 0.014f).coerceAtMost(maxSpeedMult)
        val scrollDx = baseSpeed * speedMultiplier * dt
        scrollOffset += scrollDx

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) comboCount = 0
        }

        // Update player timers & physics
        val prevBottom = playerY + playerRadius
        if (grounded) {
            coyoteTimer = 0.11f
        } else {
            coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
        }
        if (jumpBufferTimer > 0f) {
            jumpBufferTimer = (jumpBufferTimer - dt).coerceAtLeast(0f)
        }

        playerVy += gravity * dt
        playerY += playerVy * dt

        // Move platforms
        val newBottom = playerY + playerRadius
        var landedThisFrame = false
        val landedPlatform: GamePlatform? = findLandingPlatform(prevBottom, newBottom)

        for (plat in platforms) {
            plat.x -= scrollDx
            plat.bounceOffset *= (1f - (dt * 12f).coerceAtMost(1f))

            if (plat.kind == PlatformKind.MOVING_VERTICAL) {
                plat.y = plat.baseY + sin(worldTime * plat.moveSpeed + plat.movePhase) * plat.moveAmp
            }
            if (plat.kind == PlatformKind.CRUMBLE && plat.steppedOn) {
                plat.crumbleTimer += dt
                if (plat.crumbleTimer > 0.38f) {
                    plat.fallen = true
                }
                if (plat.fallen) {
                    plat.y += dt * 1.15f
                }
            }

            // Score when platform cleanly passes player center
            if (!plat.scored && plat.x + plat.width < playerX) {
                plat.scored = true
                score += 1L
                popups.add(
                    FloatingPopup(
                        x = playerX,
                        y = playerY - playerRadius - 0.03f,
                        text = "+1",
                        color = Color(0xFFFFFFFF),
                        life = 0.55f,
                        maxLife = 0.55f
                    )
                )
            }
        }

        if (landedPlatform != null && playerVy >= 0f) {
            playerY = landedPlatform.y - playerRadius
            playerVy = 0f
            if (!grounded) {
                landedThisFrame = true
                squashX = 1.28f
                squashY = 0.74f
                landedPlatform.bounceOffset = 0.012f
                spawnLandingDust(landedPlatform.y)
                onLand()
            }
            grounded = true
            jumpsUsed = 0
            landedPlatform.steppedOn = true
            rotationDeg = 0f
            if (jumpBufferTimer > 0f) {
                tryConsumeJump()
            }
        } else {
            grounded = false
        }

        // Update coins & check collection
        for (coin in coins) {
            coin.x -= scrollDx
            coin.y = coin.baseY + sin(worldTime * 4.5f + coin.bobPhase) * 0.012f
            if (!coin.collected) {
                val dx = coin.x - playerX
                val dy = coin.y - playerY
                val hitR = playerRadius + 0.030f
                if (dx * dx + dy * dy <= hitR * hitR) {
                    coin.collected = true
                    coinsCollected += 1L
                    comboCount = (comboCount + 1).coerceAtMost(9)
                    comboTimer = 1.6f
                    spawnCoinBurst(coin.x, coin.y)
                    popups.add(
                        FloatingPopup(
                            x = coin.x,
                            y = coin.y - 0.02f,
                            text = if (comboCount >= 3) "x$comboCount" else "+1",
                            color = Color(0xFFFFE047),
                            life = 0.65f,
                            maxLife = 0.65f
                        )
                    )
                    onCoin(comboCount)
                }
            }
        }

        // Update spikes & check collision
        for (spike in spikes) {
            val host = platforms.firstOrNull { it.id == spike.platformId }
            if (host != null) {
                spike.x = host.x + spike.offsetX
                spike.y = host.y
                if (!host.fallen && checkSpikeCollision(spike)) {
                    triggerGameOver()
                    return buildSnapshot()
                }
            } else {
                spike.x -= scrollDx
            }
        }

        // Soften squash & stretch back to normal
        squashX += (1f - squashX) * (dt * 11f).coerceAtMost(1f)
        squashY += (1f - squashY) * (dt * 11f).coerceAtMost(1f)
        val targetRot = when {
            grounded -> 0f
            playerVy < 0f -> (playerVy * 14f).coerceIn(-20f, 12f)
            else -> (playerVy * 18f).coerceIn(-12f, 22f)
        }
        rotationDeg += (targetRot - rotationDeg) * (dt * 9f).coerceAtMost(1f)

        expression = when {
            playerY > 0.80f -> CritterExpression.WHOA
            jumpsUsed == 2 && playerVy < 0.1f -> CritterExpression.EXCITED
            landedThisFrame -> CritterExpression.HAPPY
            else -> CritterExpression.HAPPY
        }

        // Trail sparkles while airborne
        if (!grounded) {
            trailTimer += dt
            if (trailTimer >= 0.04f) {
                trailTimer = 0f
                val colors = activeCharacter?.trailColors
                    ?: listOf(Color(0xFF4BE8B8), Color(0xFFFFFFFF))
                particles.add(
                    GameParticle(
                        x = playerX - playerRadius * 0.6f,
                        y = playerY + (rng.nextFloat() - 0.5f) * 0.025f,
                        vx = -0.14f - rng.nextFloat() * 0.08f,
                        vy = (rng.nextFloat() - 0.5f) * 0.06f,
                        radius = 0.005f + rng.nextFloat() * 0.006f,
                        color = colors[rng.nextInt(colors.size)],
                        life = 0.28f,
                        maxLife = 0.28f,
                        isStar = jumpsUsed == 2 && rng.nextBoolean()
                    )
                )
            }
        }

        // Check fall off bottom
        if (playerY - playerRadius > 1.06f) {
            triggerGameOver()
            return buildSnapshot()
        }

        // Prune off-screen objects & spawn ahead
        platforms.removeAll { it.x + it.width < -0.25f || it.y > 1.45f }
        coins.removeAll { it.collected || it.x < -0.15f }
        spikes.removeAll { it.x + it.width < -0.15f }
        ensurePlatformsSpawned()

        return buildSnapshot()
    }

    private fun findLandingPlatform(prevBottom: Float, newBottom: Float): GamePlatform? {
        if (playerVy < 0f) return null
        val footLeft = playerX - playerRadius * 0.62f
        val footRight = playerX + playerRadius * 0.62f
        for (plat in platforms) {
            if (plat.fallen) continue
            val overlapsX = footRight >= plat.x && footLeft <= plat.x + plat.width
            val crossedTop = prevBottom <= plat.y + 0.024f && newBottom >= plat.y
            if (overlapsX && crossedTop) {
                return plat
            }
        }
        return null
    }

    private fun checkSpikeCollision(spike: GameSpike): Boolean {
        // Forgiving inner triangle hitbox so near-misses feel fair and thrilling
        val spikeLeft = spike.x + spike.width * 0.22f
        val spikeRight = spike.x + spike.width * 0.78f
        val spikeTop = spike.y - spike.height * 0.72f
        val spikeBottom = spike.y

        val pLeft = playerX - playerRadius * 0.64f
        val pRight = playerX + playerRadius * 0.64f
        val pTop = playerY - playerRadius * 0.64f
        val pBottom = playerY + playerRadius * 0.72f

        return pRight > spikeLeft && pLeft < spikeRight && pBottom > spikeTop && pTop < spikeBottom
    }

    private fun triggerGameOver() {
        phase = GamePhase.GAME_OVER
        expression = CritterExpression.BONK
        screenShake = 1f
        deathFlash = 0.85f
        val isNewBest = score > currentBestScore
        val bestAfter = maxOf(currentBestScore, score)
        currentBestScore = bestAfter

        // Burst confetti/bonk particles
        val burstColors = listOf(Color(0xFFFF4D79), Color(0xFFFFC82C), Color(0xFFFFFFFF))
        repeat(18) { i ->
            val angle = (i / 18f) * (2f * PI.toFloat())
            val spd = 0.25f + rng.nextFloat() * 0.35f
            particles.add(
                GameParticle(
                    x = playerX,
                    y = playerY.coerceIn(0.1f, 0.92f),
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 0.12f,
                    radius = 0.008f + rng.nextFloat() * 0.008f,
                    color = burstColors[i % burstColors.size],
                    life = 0.6f,
                    maxLife = 0.6f,
                    isStar = i % 2 == 0
                )
            )
        }

        val summary = RunSummary(
            score = score,
            coinsCollected = coinsCollected,
            isNewBest = isNewBest,
            bestAfterRun = bestAfter
        )
        lastSummary = summary
        onGameOver(summary)
    }

    private fun ensurePlatformsSpawned() {
        val rightEdgeLimit = worldAspect + 0.65f
        while ((platforms.lastOrNull()?.let { it.x + it.width } ?: 0f) < rightEdgeLimit) {
            spawnNextPlatform()
        }
    }

    private fun spawnNextPlatform() {
        val prev = platforms.last()
        val difficulty = (score / 35f).coerceIn(0f, 1f)

        val minGap = 0.12f + difficulty * 0.05f
        val maxGap = 0.22f + difficulty * 0.10f
        val gap = minGap + rng.nextFloat() * (maxGap - minGap)

        val minW = (0.20f - difficulty * 0.055f).coerceAtLeast(0.135f)
        val maxW = (0.31f - difficulty * 0.075f).coerceAtLeast(0.19f)
        val width = minW + rng.nextFloat() * (maxW - minW)

        val deltaY = (rng.nextFloat() - 0.5f) * (0.22f + difficulty * 0.06f)
        val y = (prev.y + deltaY).coerceIn(0.32f, 0.74f)
        val x = prev.x + prev.width + gap

        val movingChance = if (score < 4) 0f else (0.14f + difficulty * 0.22f)
        val crumbleChance = if (score < 7) 0f else (0.10f + difficulty * 0.12f)
        val roll = rng.nextFloat()
        val kind = when {
            roll < movingChance -> PlatformKind.MOVING_VERTICAL
            roll < movingChance + crumbleChance -> PlatformKind.CRUMBLE
            else -> PlatformKind.STANDARD
        }

        val plat = GamePlatform(
            id = nextId++,
            x = x,
            y = y,
            width = width,
            height = platformHeight,
            colorIndex = rng.nextInt(5),
            kind = kind,
            baseY = y,
            moveAmp = if (kind == PlatformKind.MOVING_VERTICAL) 0.055f + rng.nextFloat() * 0.045f else 0f,
            moveSpeed = if (kind == PlatformKind.MOVING_VERTICAL) 1.8f + rng.nextFloat() * 1.1f else 0f,
            movePhase = rng.nextFloat() * (2f * PI.toFloat())
        )
        platforms.add(plat)

        // Optional spikes only on wide standard platforms after early warmup
        val canHaveSpikes = kind == PlatformKind.STANDARD && score >= 3 && width >= 0.21f
        val spikeChance = 0.20f + difficulty * 0.28f
        if (canHaveSpikes && rng.nextFloat() < spikeChance) {
            val spikeW = 0.042f
            val spikeH = 0.036f
            val safeMargin = 0.058f
            val offsetX = (width * 0.5f - spikeW * 0.5f).coerceIn(safeMargin, width - safeMargin - spikeW)
            spikes.add(
                GameSpike(
                    id = nextId++,
                    platformId = plat.id,
                    offsetX = offsetX,
                    x = x + offsetX,
                    y = y,
                    width = spikeW,
                    height = spikeH
                )
            )
            // High reward coin arc right over the spike!
            coins.add(
                GameCoin(
                    id = nextId++,
                    x = x + offsetX + spikeW * 0.5f,
                    y = y - 0.13f,
                    baseY = y - 0.13f,
                    bobPhase = rng.nextFloat() * 6f
                )
            )
        } else {
            // Friendly coin row or jump-arc coins
            val coinRoll = rng.nextFloat()
            if (coinRoll < 0.72f) {
                val count = if (coinRoll < 0.30f) 3 else 2
                val arcAboveGap = rng.nextBoolean()
                if (arcAboveGap) {
                    repeat(count) { i ->
                        val t = (i + 1f) / (count + 1f)
                        val cx = prev.x + prev.width + gap * t
                        val base = (prev.y * (1f - t) + y * t)
                        val cy = base - 0.09f - sin(t * PI).toFloat() * 0.08f
                        coins.add(
                            GameCoin(
                                id = nextId++,
                                x = cx,
                                y = cy,
                                baseY = cy,
                                bobPhase = i * 0.6f
                            )
                        )
                    }
                } else {
                    repeat(count) { i ->
                        val t = (i + 1f) / (count + 1f)
                        val cx = x + width * t
                        val cy = y - 0.082f
                        coins.add(
                            GameCoin(
                                id = nextId++,
                                x = cx,
                                y = cy,
                                baseY = cy,
                                bobPhase = i * 0.5f
                            )
                        )
                    }
                }
            }
        }
    }

    private fun spawnLandingDust(surfaceY: Float) {
        repeat(6) { i ->
            val dir = if (i % 2 == 0) -1f else 1f
            particles.add(
                GameParticle(
                    x = playerX + dir * 0.015f,
                    y = surfaceY - 0.004f,
                    vx = dir * (0.08f + rng.nextFloat() * 0.12f),
                    vy = -0.05f - rng.nextFloat() * 0.08f,
                    radius = 0.006f + rng.nextFloat() * 0.005f,
                    color = Color(0xFFFFFFFF).copy(alpha = 0.9f),
                    life = 0.25f,
                    maxLife = 0.25f
                )
            )
        }
    }

    private fun spawnCoinBurst(cx: Float, cy: Float) {
        val goldColors = listOf(Color(0xFFFFE047), Color(0xFFFFB800), Color(0xFFFFFFFF))
        repeat(10) { i ->
            val angle = (i / 10f) * (2f * PI.toFloat())
            val spd = 0.15f + rng.nextFloat() * 0.20f
            particles.add(
                GameParticle(
                    x = cx,
                    y = cy,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    radius = 0.006f + rng.nextFloat() * 0.006f,
                    color = goldColors[i % goldColors.size],
                    life = 0.36f,
                    maxLife = 0.36f,
                    isStar = i % 2 == 0
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vy += 0.55f * dt
            }
        }
    }

    private fun updatePopups(dt: Float) {
        val it = popups.iterator()
        while (it.hasNext()) {
            val pop = it.next()
            pop.life -= dt
            if (pop.life <= 0f) {
                it.remove()
            } else {
                pop.y -= 0.16f * dt
            }
        }
    }

    private fun buildSnapshot(): GameSnapshot = GameSnapshot(
        phase = phase,
        score = score,
        coinsCollected = coinsCollected,
        comboCount = comboCount,
        speedMultiplier = speedMultiplier,
        worldTime = worldTime,
        scrollOffset = scrollOffset,
        playerX = playerX,
        playerY = playerY,
        playerRadius = playerRadius,
        playerVy = playerVy,
        squashX = squashX,
        squashY = squashY,
        rotationDeg = rotationDeg,
        expression = expression,
        jumpsUsed = jumpsUsed,
        screenShake = screenShake,
        deathFlash = deathFlash,
        platforms = platforms.map { it.copy() },
        coins = coins.map { it.copy() },
        spikes = spikes.map { it.copy() },
        particles = particles.map { it.copy() },
        popups = popups.map { it.copy() },
        clouds = clouds.map { it.copy() },
        lastSummary = lastSummary
    )
}
