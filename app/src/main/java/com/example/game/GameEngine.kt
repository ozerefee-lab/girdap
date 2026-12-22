package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.SoundManager
import com.example.data.AppScreen
import com.example.data.BurstSpark
import com.example.data.ConfettiPiece
import com.example.data.FloatingText
import com.example.data.GameMode
import com.example.data.HoleCatalog
import com.example.data.HoleEntity
import com.example.data.HoleRankItem
import com.example.data.HoleSkin
import com.example.data.HudSnapshot
import com.example.data.MapId
import com.example.data.MapPowerUp
import com.example.data.PlayerProfile
import com.example.data.PowerUpKind
import com.example.data.TrailStyle
import com.example.data.WorldLayout
import com.example.data.WorldProp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin 60fps Hole.io simulation engine.
 * Handles touch steering, gravity suction, object falling, growth, camera zoom-out,
 * AI bot hunting/evasion, Battle/Classic/Solo modes, combos, screen shake, and confetti.
 */
class GameEngine(
    private val soundManager: SoundManager
) {
    lateinit var world: WorldLayout
        private set

    val holes = mutableListOf<HoleEntity>()
    val powerUps = mutableListOf<MapPowerUp>()
    val floatingTexts = mutableListOf<FloatingText>()
    val sparks = mutableListOf<BurstSpark>()
    val confetti = mutableListOf<ConfettiPiece>()

    var screen: AppScreen = AppScreen.MENU
        private set

    var currentMode: GameMode = GameMode.CLASSIC
        private set

    var currentMap: MapId = MapId.CITY
        private set

    var currentStage: Int = 1
        private set

    var timeRemainingSec: Float = GameMode.CLASSIC.durationSec
        private set

    // Camera state in world units
    var camX: Float = MapGenerator.WORLD_SIZE * 0.5f
        private set
    var camY: Float = MapGenerator.WORLD_SIZE * 0.5f
        private set
    var camZoom: Float = 1.0f
        private set
    var worldTime: Float = 0f
        private set
    var boostActiveTimer: Float = 0f
        private set
    var boostCooldownTimer: Float = 0f
        private set
    var magnetTimer: Float = 0f
        private set
    var speedTimer: Float = 0f
        private set
    var doubleScoreTimer: Float = 0f
        private set
    var freezeTimer: Float = 0f
        private set
    var maxSparksLimit: Int = 70
    var playerTrailStyle: TrailStyle = TrailStyle.SPARK
    var shakeTimer: Float = 0f
        private set
    var shakeMagnitude: Float = 0f
        private set

    // Drag vector normalized -1..1
    var inputX: Float = 0f
    var inputY: Float = 0f
    var hasDraggedOnce: Boolean = false
        private set

    var lastComboCount: Int = 0
        private set
    private var comboTimer: Float = 0f
    private var lastUrgentSecond: Int = -1
    private var frameCounter: Long = 0L
    private var swallowedTotalCount: Int = 0
    private var powerUpRespawnTimer: Float = 14f
    private var ambientScanTimer: Float = 0.6f
    private var nextPowerUpId: Int = 1
    private val threatBuf = ArrayList<Triple<Float, Boolean, Color>>(8)

    var coinsEarnedLastMatch: Int = 0
    var isNewRecord: Boolean = false
    var onMatchFinished: ((rank: Int, score: Int, swallowed: Int, rivalsEaten: Int) -> Unit)? = null

    private var attractAngle = 0f
    private val rng = Random.Default

    val playerHole: HoleEntity
        get() = holes.firstOrNull { it.isPlayer } ?: holes.first()

    fun initMenuAttract(mapId: MapId, playerSkin: HoleSkin, nickname: String) {
        currentMap = mapId
        screen = AppScreen.MENU
        world = MapGenerator.generate(mapId, seed = mapId.ordinal * 997 + 13)
        holes.clear()
        powerUps.clear()
        floatingTexts.clear()
        sparks.clear()
        confetti.clear()
        camX = world.worldSize * 0.5f
        camY = world.worldSize * 0.5f
        camZoom = 0.85f
        boostActiveTimer = 0f
        boostCooldownTimer = 0f
        magnetTimer = 0f
        speedTimer = 0f
        doubleScoreTimer = 0f
        freezeTimer = 0f
        shakeTimer = 0f
        inputX = 0f
        inputY = 0f
        swallowedTotalCount = 0

        val names = HoleCatalog.aiBotNames.shuffled(rng)
        val count = 6
        for (i in 0 until count) {
            val ang = i * (2f * PI.toFloat() / count)
            val dist = 360f
            val sx = world.worldSize * 0.5f + cos(ang) * dist
            val sy = world.worldSize * 0.5f + sin(ang) * dist
            holes.add(
                HoleEntity(
                    id = i + 1,
                    name = if (i == 0) nickname else names[i % names.size],
                    isPlayer = (i == 0),
                    skin = if (i == 0) playerSkin else HoleCatalog.botRimSkins[i % HoleCatalog.botRimSkins.size],
                    x = sx,
                    y = sy,
                    radius = HoleEntity.STARTING_RADIUS + 8f + rng.nextFloat() * 16f,
                    targetRadius = HoleEntity.STARTING_RADIUS + 8f + rng.nextFloat() * 16f
                )
            )
        }
    }

    fun startMatch(profile: PlayerProfile) {
        currentMap = profile.selectedMapId
        currentMode = profile.selectedMode
        currentStage = profile.currentStage.coerceAtLeast(1)
        val stageSeed = currentStage * 7919 + currentMap.ordinal * 313
        world = MapGenerator.generate(currentMap, seed = stageSeed)
        holes.clear()
        powerUps.clear()
        floatingTexts.clear()
        sparks.clear()
        confetti.clear()
        inputX = 0f
        inputY = 0f
        hasDraggedOnce = false
        lastComboCount = 0
        comboTimer = 0f
        lastUrgentSecond = -1
        shakeTimer = 0f
        shakeMagnitude = 0f
        boostActiveTimer = 0f
        boostCooldownTimer = 0f
        magnetTimer = 0f
        speedTimer = 0f
        doubleScoreTimer = 0f
        freezeTimer = 0f
        maxSparksLimit = profile.graphicsQuality.maxSparks
        playerTrailStyle = profile.trailStyle
        powerUpRespawnTimer = 14f
        swallowedTotalCount = 0
        coinsEarnedLastMatch = 0
        isNewRecord = false
        timeRemainingSec = currentMode.durationSec
        spawnInitialPowerUps()

        val center = world.worldSize * 0.5f
        val playerSkin = HoleCatalog.skinById(profile.selectedSkinId)

        // Player starts right on the central sunlit avenue next to starter cones & pedestrians!
        val playerStartX = center
        val playerStartY = center + 88f
        holes.add(
            HoleEntity(
                id = 1,
                name = profile.nickname.ifBlank { "Sen" },
                isPlayer = true,
                skin = playerSkin,
                x = playerStartX,
                y = playerStartY,
                shieldTimer = 2.0f
            )
        )

        if (currentMode != GameMode.SOLO) {
            val botNames = HoleCatalog.aiBotNames.shuffled(rng)
            val botCount = 7
            for (i in 0 until botCount) {
                val ang = i * (2f * PI.toFloat() / botCount) + rng.nextFloat() * 0.3f
                val dist = 520f + rng.nextFloat() * 440f
                val bx = (center + cos(ang) * dist).coerceIn(140f, world.worldSize - 140f)
                val by = (center + sin(ang) * dist).coerceIn(140f, world.worldSize - 140f)
                holes.add(
                    HoleEntity(
                        id = i + 2,
                        name = botNames[i % botNames.size],
                        isPlayer = false,
                        skin = HoleCatalog.botRimSkins[i % HoleCatalog.botRimSkins.size],
                        x = bx,
                        y = by,
                        shieldTimer = 1.5f
                    )
                )
            }
        }

        camX = playerStartX
        camY = playerStartY
        camZoom = 0.96f
        screen = AppScreen.PLAYING
    }

    fun setPaused(paused: Boolean) {
        if (screen == AppScreen.PLAYING && paused) {
            screen = AppScreen.PAUSED
            inputX = 0f
            inputY = 0f
        } else if (screen == AppScreen.PAUSED && !paused) {
            screen = AppScreen.PLAYING
        }
    }

    fun setDragInput(dx: Float, dy: Float) {
        inputX = dx
        inputY = dy
        if (dx * dx + dy * dy > 0.04f) {
            hasDraggedOnce = true
        }
    }

    fun triggerBoost() {
        if (screen != AppScreen.PLAYING || boostCooldownTimer > 0f || !playerHole.alive) return
        boostActiveTimer = BOOST_DURATION
        boostCooldownTimer = BOOST_COOLDOWN
        playerHole.pulseTimer = 0.45f
        soundManager.playClick()
        spawnBurst(playerHole.x, playerHole.y, playerHole.skin.glowColor, count = 10)
    }

    fun update(rawDt: Float) {
        // Real-time substepping prevents slow-motion feel on low-FPS emulators/devices!
        val clamped = rawDt.coerceIn(0.001f, 0.11f)
        frameCounter++
        val steps = if (clamped > 0.042f) 2 else 1
        val subDt = clamped / steps
        repeat(steps) { stepSimulation(subDt) }
    }

    private fun stepSimulation(dt: Float) {
        worldTime += dt

        if (screen == AppScreen.PAUSED) return

        // Update confetti on results screen
        if (screen == AppScreen.RESULTS) {
            updateConfetti(dt)
            updateFloatingEffects(dt)
            return
        }

        // Update timer during active play
        if (screen == AppScreen.PLAYING) {
            timeRemainingSec = (timeRemainingSec - dt).coerceAtLeast(0f)
            val secInt = timeRemainingSec.toInt()
            if (secInt in 1..10 && secInt != lastUrgentSecond) {
                lastUrgentSecond = secInt
                soundManager.playTickUrgent()
            }
        }

        // Update combo decay
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                lastComboCount = 0
            }
        }

        // Update camera shake & boost cooldown
        if (shakeTimer > 0f) {
            shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        }
        if (boostActiveTimer > 0f) {
            boostActiveTimer = (boostActiveTimer - dt).coerceAtLeast(0f)
        }
        if (boostCooldownTimer > 0f) {
            boostCooldownTimer = (boostCooldownTimer - dt).coerceAtLeast(0f)
        }
        if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
        if (speedTimer > 0f) speedTimer = (speedTimer - dt).coerceAtLeast(0f)
        if (doubleScoreTimer > 0f) doubleScoreTimer = (doubleScoreTimer - dt).coerceAtLeast(0f)
        if (freezeTimer > 0f) freezeTimer = (freezeTimer - dt).coerceAtLeast(0f)

        // Move traffic & pedestrians
        updateMobileProps(dt)

        // Move holes
        val isAttract = (screen == AppScreen.MENU)
        for (hole in holes) {
            hole.spinAngle = (hole.spinAngle + dt * (1.2f + hole.level * 0.14f)) % (2f * PI.toFloat())
            if (hole.pulseTimer > 0f) hole.pulseTimer = (hole.pulseTimer - dt).coerceAtLeast(0f)
            if (hole.shieldTimer > 0f) hole.shieldTimer = (hole.shieldTimer - dt).coerceAtLeast(0f)

            if (!hole.alive) {
                if (!hole.eliminatedPermanently) {
                    hole.respawnTimer -= dt
                    if (hole.respawnTimer <= 0f) {
                        respawnHole(hole)
                    }
                }
                continue
            }

            // Smooth snappy radius interpolation
            hole.radius += (hole.targetRadius - hole.radius) * min(1f, dt * 11.5f)
            if (hole.radius > hole.maxRadiusReached) hole.maxRadiusReached = hole.radius

            // Calm, weighty, super comfortable ring speed — never frantic!
            val baseSpeed = (180f - (hole.radius - HoleEntity.STARTING_RADIUS) * 0.28f)
                .coerceIn(110f, 180f)
            val boostMul = if (hole.isPlayer) {
                var mul = 1.0f
                if (boostActiveTimer > 0f) mul *= 1.42f
                if (speedTimer > 0f) mul *= 1.22f
                mul
            } else 1.0f

            if (hole.isPlayer && !isAttract) {
                val mag = hypot(inputX, inputY)
                val targetVx = if (mag > 0.04f) (inputX / max(1f, mag)) * baseSpeed * boostMul else 0f
                val targetVy = if (mag > 0.04f) (inputY / max(1f, mag)) * baseSpeed * boostMul else 0f
                val accel = if (mag > 0.04f) 11f else 9f
                hole.vx += (targetVx - hole.vx) * min(1f, dt * accel)
                hole.vy += (targetVy - hole.vy) * min(1f, dt * accel)
                if (boostActiveTimer > 0f && frameCounter % 3L == 0L && sparks.size < maxSparksLimit) {
                    spawnBurst(hole.x, hole.y, hole.skin.glowColor.copy(alpha = 0.7f), count = 1)
                } else if (mag > 0.25f && playerTrailStyle != TrailStyle.NONE && frameCounter % 4L == 0L && sparks.size < maxSparksLimit) {
                    sparks.add(
                        BurstSpark(
                            x = hole.x + (rng.nextFloat() - 0.5f) * hole.radius * 0.55f,
                            y = hole.y + (rng.nextFloat() - 0.5f) * hole.radius * 0.55f,
                            vx = -hole.vx * 0.12f,
                            vy = -hole.vy * 0.12f,
                            color = playerTrailStyle.accentColor.copy(alpha = 0.8f),
                            radius = (5.5f + rng.nextFloat() * 3.5f)
                        )
                    )
                }
            } else if (!isAttract && freezeTimer > 0f) {
                // Frozen rival holes slide gently to a halt!
                hole.vx *= 0.86f
                hole.vy *= 0.86f
            } else {
                updateAiHole(hole, dt, baseSpeed * (if (isAttract) 0.58f else 0.72f))
            }

            val margin = (hole.radius * 0.58f).coerceAtMost(world.worldSize * 0.42f)
            hole.x = (hole.x + hole.vx * dt).coerceIn(margin, world.worldSize - margin)
            hole.y = (hole.y + hole.vy * dt).coerceIn(margin, world.worldSize - margin)
        }

        // Check prop suction & falling
        updatePropsSwallowing(dt, isAttract)

        // Update & collect on-map power-ups
        if (!isAttract) {
            updatePowerUps(dt)
        }

        // Check hole-vs-hole eating
        if (!isAttract && currentMode != GameMode.SOLO) {
            checkRivalCollisions()
        }

        // Update floating text & burst sparks
        updateFloatingEffects(dt)

        // Update camera
        if (isAttract) {
            attractAngle += dt * 0.18f
            val center = world.worldSize * 0.5f
            camX = center + cos(attractAngle) * 280f
            camY = center + sin(attractAngle * 0.8f) * 240f
            camZoom = 0.72f
        } else {
            val p = playerHole
            val followRate = min(1f, dt * 10.5f)
            camX += (p.x - camX) * followRate
            camY += (p.y - camY) * followRate
            // Update live physical proximity ambient sounds (footsteps, pets, vehicles, breeze)
            if (screen == AppScreen.PLAYING) {
                ambientScanTimer -= dt
                if (ambientScanTimer <= 0f) {
                    ambientScanTimer = 0.58f
                    val px = p.x; val py = p.y
                    val rangeSq = 230f * 230f
                    var bestDistSq = rangeSq
                    var bestKind: com.example.data.PropKind? = null
                    val props = world.props
                    var step = 0
                    while (step < props.size) {
                        val pr = props[step]
                        step += 3
                        if (pr.state != WorldProp.STATE_ALIVE) continue
                        val dx = pr.x - px
                        if (dx > 230f || dx < -230f) continue
                        val dy = pr.y - py
                        if (dy > 230f || dy < -230f) continue
                        val d2 = dx * dx + dy * dy
                        if (d2 < bestDistSq) {
                            when (pr.kind) {
                                com.example.data.PropKind.PERSON,
                                com.example.data.PropKind.DOG,
                                com.example.data.PropKind.CAT,
                                com.example.data.PropKind.BIRD,
                                com.example.data.PropKind.COW,
                                com.example.data.PropKind.CAR,
                                com.example.data.PropKind.TAXI,
                                com.example.data.PropKind.BUS,
                                com.example.data.PropKind.TRUCK,
                                com.example.data.PropKind.MOTORBIKE,
                                com.example.data.PropKind.POLICE,
                                com.example.data.PropKind.SPACE_ROVER,
                                com.example.data.PropKind.FOUNTAIN,
                                com.example.data.PropKind.TREE,
                                com.example.data.PropKind.PALM_TREE,
                                com.example.data.PropKind.PINE_TREE -> {
                                    bestDistSq = d2
                                    bestKind = pr.kind
                                }
                                else -> {}
                            }
                        }
                    }
                    if (bestKind != null) {
                        soundManager.playAmbientCue(bestKind)
                    }
                }
            }
            // Wide, comfortable camera zoom-out so the screen never feels cramped!
            val desiredZoom = (1.02f - (p.radius - HoleEntity.STARTING_RADIUS) / 215f)
                .coerceIn(0.40f, 1.02f)
            camZoom += (desiredZoom - camZoom) * min(1f, dt * 4.2f)
        }

        // Check end-of-match conditions
        if (screen == AppScreen.PLAYING) {
            val aliveCompetitors = holes.count { !it.eliminatedPermanently }
            val allSwallowed = currentMode == GameMode.SOLO &&
                swallowedTotalCount >= world.totalEdibleProps
            val battleEnded = currentMode == GameMode.BATTLE &&
                (playerHole.eliminatedPermanently || aliveCompetitors <= 1)

            if (timeRemainingSec <= 0f || allSwallowed || battleEnded) {
                finishMatch()
            }
        }
    }

    private fun updateMobileProps(dt: Float) {
        for (prop in world.props) {
            if (!prop.isMobile || prop.state != WorldProp.STATE_ALIVE) continue
            prop.animPhase += dt * 8f
            prop.x += prop.vx * dt
            prop.y += prop.vy * dt
            if (prop.patrolAxisHorizontal) {
                if (prop.x < prop.patrolMin) {
                    prop.x = prop.patrolMin
                    prop.vx = -prop.vx
                    if (prop.kind.tier >= 2 && prop.kind != com.example.data.PropKind.COW) prop.rotationRad = 0f
                } else if (prop.x > prop.patrolMax) {
                    prop.x = prop.patrolMax
                    prop.vx = -prop.vx
                    if (prop.kind.tier >= 2 && prop.kind != com.example.data.PropKind.COW) prop.rotationRad = PI.toFloat()
                }
            } else {
                if (prop.y < prop.patrolMin) {
                    prop.y = prop.patrolMin
                    prop.vy = -prop.vy
                    if (prop.kind.tier >= 2 && prop.kind != com.example.data.PropKind.COW) prop.rotationRad = (PI / 2).toFloat()
                } else if (prop.y > prop.patrolMax) {
                    prop.y = prop.patrolMax
                    prop.vy = -prop.vy
                    if (prop.kind.tier >= 2 && prop.kind != com.example.data.PropKind.COW) prop.rotationRad = (-PI / 2).toFloat()
                }
            }
        }
    }

    private fun updateAiHole(hole: HoleEntity, dt: Float, speed: Float) {
        hole.aiRetargetTimer -= dt
        var fleeX = 0f
        var fleeY = 0f
        var fleeing = false

        // Evade larger rival holes nearby
        for (other in holes) {
            if (other.id == hole.id || !other.alive || screen == AppScreen.MENU) continue
            val dx = hole.x - other.x
            val dy = hole.y - other.y
            val dist = hypot(dx, dy)
            if (other.radius > hole.radius * 1.10f && dist < other.radius * 3.1f + 90f && dist > 1f) {
                fleeX += dx / dist
                fleeY += dy / dist
                fleeing = true
            }
        }

        if (fleeing) {
            val mag = hypot(fleeX, fleeY).coerceAtLeast(0.01f)
            hole.aiTargetX = (hole.x + (fleeX / mag) * 260f).coerceIn(100f, world.worldSize - 100f)
            hole.aiTargetY = (hole.y + (fleeY / mag) * 260f).coerceIn(100f, world.worldSize - 100f)
            hole.aiRetargetTimer = 0.35f
        } else if (hole.aiRetargetTimer <= 0f) {
            hole.aiRetargetTimer = 0.65f + rng.nextFloat() * 0.85f

            // Look for edible smaller hole nearby first
            var bestScore = -1f
            var tx = hole.x
            var ty = hole.y
            var found = false

            if (screen != AppScreen.MENU) {
                for (other in holes) {
                    if (other.id == hole.id || !other.alive || other.shieldTimer > 0f) continue
                    if (hole.radius > other.radius * 1.14f) {
                        val d = hypot(other.x - hole.x, other.y - hole.y)
                        if (d < 460f) {
                            val score = 600f / (d + 40f)
                            if (score > bestScore) {
                                bestScore = score
                                tx = other.x
                                ty = other.y
                                found = true
                            }
                        }
                    }
                }
            }

            // Otherwise pick richest nearby edible prop
            val sampleStep = 3
            var i = rng.nextInt(sampleStep)
            while (i < world.props.size) {
                val p = world.props[i]
                i += sampleStep
                if (p.state != WorldProp.STATE_ALIVE) continue
                if (p.kind.swallowRadius > hole.radius * 0.94f) continue
                val d = hypot(p.x - hole.x, p.y - hole.y)
                if (d > 580f) continue
                val desirability = (p.kind.points * 24f + 22f) / (d + 50f)
                if (desirability > bestScore) {
                    bestScore = desirability
                    tx = p.x
                    ty = p.y
                    found = true
                }
            }

            if (found) {
                hole.aiTargetX = tx
                hole.aiTargetY = ty
            } else {
                hole.aiTargetX = 180f + rng.nextFloat() * (world.worldSize - 360f)
                hole.aiTargetY = 180f + rng.nextFloat() * (world.worldSize - 360f)
            }
        }

        val dx = hole.aiTargetX - hole.x
        val dy = hole.aiTargetY - hole.y
        val dist = hypot(dx, dy)
        val desiredVx = if (dist > 12f) (dx / dist) * speed else 0f
        val desiredVy = if (dist > 12f) (dy / dist) * speed else 0f
        hole.vx += (desiredVx - hole.vx) * min(1f, dt * 6f)
        hole.vy += (desiredVy - hole.vy) * min(1f, dt * 6f)
    }

    private fun updatePropsSwallowing(dt: Float, isAttract: Boolean) {
        for (prop in world.props) {
            if (prop.state == WorldProp.STATE_SWALLOWED) continue

            if (prop.state == WorldProp.STATE_FALLING) {
                var hole: HoleEntity? = null
                for (hi in holes.indices) {
                    val cand = holes[hi]
                    if (cand.id == prop.fallingByHoleId) {
                        hole = cand
                        break
                    }
                }
                if (hole == null || !hole.alive) {
                    prop.state = WorldProp.STATE_ALIVE
                    prop.fallingByHoleId = -1
                    prop.fallProgress = 0f
                    continue
                }
                val fallSpeed = 5.0f + (1f / max(1f, prop.kind.tier * 0.40f))
                prop.fallProgress += dt * fallSpeed
                val t = prop.fallProgress.coerceIn(0f, 1f)
                // Smooth spiral inward pull
                prop.x = prop.fallStartX + (hole.x - prop.fallStartX) * t
                prop.y = prop.fallStartY + (hole.y - prop.fallStartY) * t
                prop.rotationRad += dt * (3.8f + t * 6.5f)

                if (prop.fallProgress >= 1f) {
                    prop.state = WorldProp.STATE_SWALLOWED
                    swallowedTotalCount += 1
                    onPropSwallowedByHole(prop, hole, isAttract)
                }
                continue
            }

            // STATE_ALIVE: fast AABB pre-check + punchy magnetic lip suction!
            for (hole in holes) {
                if (!hole.alive) continue
                if (prop.kind.swallowRadius > hole.radius * 0.96f) continue
                val hasMagnet = hole.isPlayer && magnetTimer > 0f
                val pullRad = hole.radius * (if (hasMagnet) 2.65f else 1.44f)
                val dx = prop.x - hole.x
                if (dx > pullRad || dx < -pullRad) continue
                val dy = prop.y - hole.y
                if (dy > pullRad || dy < -pullRad) continue

                val distSq = dx * dx + dy * dy
                val catchRad = hole.radius * 0.96f
                if (distSq < catchRad * catchRad) {
                    prop.state = WorldProp.STATE_FALLING
                    prop.fallingByHoleId = hole.id
                    prop.fallProgress = 0f
                    prop.fallStartX = prop.x
                    prop.fallStartY = prop.y
                    break
                } else if (distSq < pullRad * pullRad && distSq > 1f) {
                    val dist = sqrt(distSq)
                    val strength = (1f - (dist - catchRad) / (pullRad - catchRad)).coerceIn(0f, 1f)
                    val pullStep = dt * ((if (hasMagnet) 360f else 150f) * strength)
                    prop.x -= (dx / dist) * pullStep
                    prop.y -= (dy / dist) * pullStep
                }
            }
        }
    }

    private fun onPropSwallowedByHole(prop: WorldProp, hole: HoleEntity, isAttract: Boolean) {
        val pts = if (hole.isPlayer && doubleScoreTimer > 0f) prop.kind.points * 2 else prop.kind.points
        hole.score += pts
        hole.swallowedCount += 1
        hole.mass += prop.kind.mass
        growHoleFromMass(hole, isAttract)

        if (hole.isPlayer && !isAttract) {
            soundManager.playSwallowForKind(prop.kind)
            lastComboCount += 1
            comboTimer = 1.65f

            val popupColor = when {
                doubleScoreTimer > 0f -> Color(0xFF22C55E)
                prop.kind.tier >= 4 -> Color(0xFFFFD166)
                else -> Color.White
            }
            floatingTexts.add(
                FloatingText(
                    text = "+$pts",
                    x = hole.x + (rng.nextFloat() - 0.5f) * hole.radius * 0.6f,
                    y = hole.y - hole.radius * 0.7f,
                    color = popupColor,
                    scale = (0.9f + prop.kind.tier * 0.14f).coerceAtMost(1.65f)
                )
            )
            if (lastComboCount >= 5 && lastComboCount % 5 == 0) {
                floatingTexts.add(
                    FloatingText(
                        text = "x$lastComboCount!",
                        x = hole.x,
                        y = hole.y - hole.radius - 22f,
                        color = Color(0xFF2EC4B6),
                        scale = 1.35f,
                        maxLife = 1.1f
                    )
                )
            }
            if (prop.kind.tier >= 4) {
                triggerShake(0.16f, prop.kind.tier * 2.2f)
            }
            spawnBurst(hole.x, hole.y, prop.roofColor, count = (4 + prop.kind.tier * 2).coerceAtMost(14))
        }
    }

    private fun growHoleFromMass(hole: HoleEntity, isAttract: Boolean) {
        val nextRadius = (HoleEntity.STARTING_RADIUS + sqrt(hole.mass) * 3.85f)
            .coerceAtMost(HoleEntity.MAX_RADIUS)
        hole.targetRadius = nextRadius

        val thresholds = HoleCatalog.levelMassThresholds
        var newLevel = 1
        for (i in 1 until thresholds.size) {
            if (hole.mass >= thresholds[i]) newLevel = i + 1
        }
        if (newLevel > hole.level) {
            hole.level = newLevel
            hole.pulseTimer = 0.75f
            if (hole.isPlayer && !isAttract) {
                soundManager.playLevelUp()
                triggerShake(0.22f, 8f)
                floatingTexts.add(
                    FloatingText(
                        text = "BÜYÜDÜ!",
                        x = hole.x,
                        y = hole.y - hole.radius - 30f,
                        color = Color(0xFFFFE066),
                        scale = 1.55f,
                        maxLife = 1.25f
                    )
                )
                spawnBurst(hole.x, hole.y, hole.skin.glowColor, count = 16)
            }
        }
    }

    private fun checkRivalCollisions() {
        for (i in holes.indices) {
            val a = holes[i]
            if (!a.alive) continue
            for (j in i + 1 until holes.size) {
                val b = holes[j]
                if (!b.alive) continue
                val dist = hypot(a.x - b.x, a.y - b.y)
                if (dist > max(a.radius, b.radius) * 0.78f) continue

                val predator: HoleEntity
                val prey: HoleEntity
                when {
                    a.radius > b.radius * 1.12f && b.shieldTimer <= 0f -> {
                        predator = a; prey = b
                    }
                    b.radius > a.radius * 1.12f && a.shieldTimer <= 0f -> {
                        predator = b; prey = a
                    }
                    else -> continue
                }

                // Swallow rival hole!
                val bonusPoints = max(15, (prey.score * 0.25f).toInt() + 18)
                predator.score += bonusPoints
                predator.rivalsEaten += 1
                predator.mass += max(18f, prey.mass * 0.28f)
                predator.pulseTimer = 0.85f
                growHoleFromMass(predator, isAttract = false)

                prey.alive = false
                prey.lastKillerName = predator.name
                if (currentMode == GameMode.BATTLE) {
                    prey.eliminatedPermanently = true
                } else {
                    prey.respawnTimer = 4.5f
                }

                if (predator.isPlayer) {
                    soundManager.playAteRival()
                    triggerShake(0.32f, 12f)
                    floatingTexts.add(
                        FloatingText(
                            text = "YUTTU! +$bonusPoints",
                            x = predator.x,
                            y = predator.y - predator.radius - 28f,
                            color = Color(0xFFFF5A5F),
                            scale = 1.65f,
                            maxLife = 1.35f
                        )
                    )
                    spawnBurst(prey.x, prey.y, prey.skin.outerRim, count = 22)
                } else if (prey.isPlayer) {
                    soundManager.playPlayerSwallowed()
                    triggerShake(0.45f, 16f)
                }
            }
        }
    }

    private fun respawnHole(hole: HoleEntity) {
        hole.alive = true
        hole.respawnTimer = 0f
        hole.shieldTimer = 2.8f
        // Keep partial progress so Classic mode feels fair and exciting
        hole.mass = (hole.mass * 0.72f).coerceAtLeast(0f)
        hole.targetRadius = (HoleEntity.STARTING_RADIUS + sqrt(hole.mass) * 3.85f)
            .coerceIn(HoleEntity.STARTING_RADIUS, HoleEntity.MAX_RADIUS)
        hole.radius = hole.targetRadius
        hole.pulseTimer = 0.6f

        // Spawn safely away from largest threats
        var bestX = 240f + rng.nextFloat() * (world.worldSize - 480f)
        var bestY = 240f + rng.nextFloat() * (world.worldSize - 480f)
        var bestMinDist = -1f
        repeat(8) {
            val rx = 200f + rng.nextFloat() * (world.worldSize - 400f)
            val ry = 200f + rng.nextFloat() * (world.worldSize - 400f)
            var minDist = 999f
            for (hi in holes.indices) {
                val other = holes[hi]
                if (other.id == hole.id || !other.alive) continue
                val d = hypot(other.x - rx, other.y - ry)
                if (d < minDist) minDist = d
            }
            if (minDist > bestMinDist) {
                bestMinDist = minDist
                bestX = rx
                bestY = ry
            }
        }
        hole.x = bestX
        hole.y = bestY
        hole.vx = 0f
        hole.vy = 0f
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        val room = (maxSparksLimit - sparks.size).coerceAtLeast(0)
        val n = min(count, room)
        repeat(n) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 70f + rng.nextFloat() * 170f
            sparks.add(
                BurstSpark(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    color = color,
                    radius = 4f + rng.nextFloat() * 5.5f
                )
            )
        }
    }

    private fun spawnInitialPowerUps() {
        val kinds = PowerUpKind.entries
        val rcs = world.roadCenters
        val count = 12
        for (i in 0 until count) {
            val rx = rcs[rng.nextInt(rcs.size)]
            val ry = rcs[rng.nextInt(rcs.size)]
            val px = (rx + (rng.nextFloat() - 0.5f) * 60f).coerceIn(140f, world.worldSize - 140f)
            val py = (ry + (rng.nextFloat() - 0.5f) * 60f).coerceIn(140f, world.worldSize - 140f)
            powerUps.add(
                MapPowerUp(
                    id = nextPowerUpId++,
                    kind = kinds[i % kinds.size],
                    x = px,
                    y = py,
                    active = true,
                    bobPhase = rng.nextFloat() * 6.28f
                )
            )
        }
    }

    private fun updatePowerUps(dt: Float) {
        val p = playerHole
        var inactiveCount = 0
        for (pu in powerUps) {
            if (!pu.active) {
                inactiveCount++
                continue
            }
            pu.bobPhase += dt * 3.8f
            if (p.alive) {
                val dx = pu.x - p.x
                val dy = pu.y - p.y
                val catchR = p.radius + 24f
                if (dx * dx + dy * dy <= catchR * catchR) {
                    pu.active = false
                    soundManager.playLevelUp()
                    spawnBurst(pu.x, pu.y, pu.kind.color, count = 14)
                    when (pu.kind) {
                        PowerUpKind.MAGNET -> magnetTimer = 10f
                        PowerUpKind.SPEED -> speedTimer = 8f
                        PowerUpKind.DOUBLE -> doubleScoreTimer = 10f
                        PowerUpKind.FREEZE -> freezeTimer = 5.5f
                    }
                    floatingTexts.add(
                        FloatingText(
                            text = pu.kind.label,
                            x = p.x,
                            y = p.y - p.radius - 26f,
                            color = pu.kind.color,
                            scale = 1.45f,
                            maxLife = 1.2f
                        )
                    )
                }
            }
        }
        if (inactiveCount > 0) {
            powerUpRespawnTimer -= dt
            if (powerUpRespawnTimer <= 0f) {
                powerUpRespawnTimer = 14f
                val dead = powerUps.firstOrNull { !it.active }
                if (dead != null) {
                    val rcs = world.roadCenters
                    dead.x = (rcs[rng.nextInt(rcs.size)] + (rng.nextFloat() - 0.5f) * 80f).coerceIn(140f, world.worldSize - 140f)
                    dead.y = (rcs[rng.nextInt(rcs.size)] + (rng.nextFloat() - 0.5f) * 80f).coerceIn(140f, world.worldSize - 140f)
                    dead.active = true
                }
            }
        }
    }

    private fun triggerShake(duration: Float, mag: Float) {
        shakeTimer = max(shakeTimer, duration)
        shakeMagnitude = max(shakeMagnitude, mag)
    }

    private fun updateFloatingEffects(dt: Float) {
        floatingTexts.removeAll { ft ->
            ft.life -= dt / ft.maxLife
            ft.y -= dt * 62f
            ft.life <= 0f
        }
        sparks.removeAll { sp ->
            sp.life -= dt * 2.1f
            sp.x += sp.vx * dt
            sp.y += sp.vy * dt
            sp.vx *= 0.92f
            sp.vy *= 0.92f
            sp.life <= 0f
        }
    }

    private fun finishMatch() {
        screen = AppScreen.RESULTS
        inputX = 0f
        inputY = 0f
        val rankings = buildLeaderboard()
        val pRank = rankings.firstOrNull { it.isPlayer }?.rank ?: 1
        val p = playerHole

        val baseCoins = when {
            currentMode == GameMode.SOLO -> 35 + (p.score / 5).coerceAtMost(240)
            pRank == 1 -> 120 + (p.score / 6).coerceAtMost(200)
            pRank == 2 -> 80 + (p.score / 7).coerceAtMost(150)
            pRank == 3 -> 55 + (p.score / 8).coerceAtMost(120)
            else -> 25 + (p.score / 10).coerceAtMost(90)
        }
        val stageCleared = (currentMode != GameMode.SOLO && pRank <= 3) ||
            (currentMode == GameMode.SOLO && citySwallowedPercent() >= 40)
        val stageBonus = if (stageCleared) 25 else 0
        coinsEarnedLastMatch = baseCoins + stageBonus

        if (pRank == 1 || (currentMode == GameMode.SOLO && citySwallowedPercent() >= 80)) {
            soundManager.playVictory()
            spawnConfetti()
        } else {
            soundManager.playFinish()
        }

        onMatchFinished?.invoke(pRank, p.score, p.swallowedCount, p.rivalsEaten)
    }

    private fun spawnConfetti() {
        confetti.clear()
        val colors = listOf(
            Color(0xFFFF5A5F), Color(0xFF00C2B8), Color(0xFFFFB703),
            Color(0xFF7C3AED), Color(0xFF22C55E), Color(0xFF38BDF8)
        )
        repeat(80) {
            confetti.add(
                ConfettiPiece(
                    x = rng.nextFloat(),
                    y = -rng.nextFloat() * 0.4f,
                    vx = (rng.nextFloat() - 0.5f) * 0.25f,
                    vy = 0.28f + rng.nextFloat() * 0.35f,
                    angle = rng.nextFloat() * 360f,
                    spin = (rng.nextFloat() - 0.5f) * 360f,
                    color = colors[rng.nextInt(colors.size)],
                    w = 10f + rng.nextFloat() * 8f,
                    h = 6f + rng.nextFloat() * 6f
                )
            )
        }
    }

    private fun updateConfetti(dt: Float) {
        confetti.forEach { c ->
            c.x += c.vx * dt
            c.y += c.vy * dt
            c.angle += c.spin * dt
            if (c.y > 1.15f) {
                c.y = -0.08f
                c.x = rng.nextFloat()
            }
        }
    }

    private fun citySwallowedPercent(): Int {
        val total = world.totalEdibleProps.coerceAtLeast(1)
        return ((swallowedTotalCount * 100f) / total).toInt().coerceIn(0, 100)
    }

    private fun buildLeaderboard(): List<HoleRankItem> {
        val sorted = holes.sortedWith(
            compareByDescending<HoleEntity> { if (currentMode == GameMode.BATTLE) (if (it.eliminatedPermanently) 0 else 1) else 1 }
                .thenByDescending { it.score }
                .thenByDescending { it.radius }
        )
        return sorted.mapIndexed { idx, h ->
            HoleRankItem(
                id = h.id,
                name = h.name,
                score = h.score,
                swallowedCount = h.swallowedCount,
                rivalsEaten = h.rivalsEaten,
                isPlayer = h.isPlayer,
                color = h.skin.outerRim,
                alive = !h.eliminatedPermanently,
                rank = idx + 1
            )
        }
    }

    fun snapshot(): HudSnapshot {
        val p = playerHole
        val board = buildLeaderboard()
        val pRank = board.firstOrNull { it.isPlayer }?.rank ?: 1
        val thresholds = HoleCatalog.levelMassThresholds
        val curThreshold = thresholds.getOrElse(p.level - 1) { 0f }
        val nextThreshold = thresholds.getOrElse(p.level) { curThreshold + 600f }
        val progress = ((p.mass - curThreshold) / max(1f, nextThreshold - curThreshold)).coerceIn(0f, 1f)

        return HudSnapshot(
            screen = screen,
            timeRemainingSec = timeRemainingSec,
            score = p.score,
            rank = pRank,
            level = p.level,
            levelProgress = progress,
            swallowedCount = p.swallowedCount,
            totalWorldProps = world.totalEdibleProps,
            cityPercent = citySwallowedPercent(),
            rivalsEaten = p.rivalsEaten,
            maxRadius = p.maxRadiusReached,
            aliveCount = holes.count { !it.eliminatedPermanently },
            totalCompetitors = holes.size,
            respawnTimer = p.respawnTimer,
            killerName = p.lastKillerName,
            eliminatedPermanently = p.eliminatedPermanently,
            leaderboard = board,
            coinsEarnedLastMatch = coinsEarnedLastMatch,
            isNewRecord = isNewRecord,
            showDragHint = !hasDraggedOnce && screen == AppScreen.PLAYING,
            comboCount = lastComboCount,
            gameMode = currentMode,
            mapId = currentMap,
            boostReadyRatio = (1f - (boostCooldownTimer / BOOST_COOLDOWN)).coerceIn(0f, 1f),
            boostActive = boostActiveTimer > 0f,
            magnetTimer = magnetTimer,
            speedTimer = speedTimer,
            doubleScoreTimer = doubleScoreTimer,
            freezeTimer = freezeTimer,
            stageNumber = currentStage,
            stageDistrict = MapGenerator.districtNameFor(currentMap, currentStage),
            playerRadius = p.radius,
            frameTick = frameCounter
        )
    }

    companion object {
        const val BOOST_DURATION = 1.50f
        const val BOOST_COOLDOWN = 2.50f
    }

    fun angleToOffscreenThreats(): List<Triple<Float, Boolean, Color>> {
        if (currentMode == GameMode.SOLO || screen != AppScreen.PLAYING) return emptyList()
        val p = playerHole
        if (!p.alive) return emptyList()
        threatBuf.clear()
        val threshold = 340f / camZoom.coerceAtLeast(0.45f)
        for (other in holes) {
            if (other.id == p.id || !other.alive) continue
            val dx = other.x - p.x
            val dy = other.y - p.y
            val dist = hypot(dx, dy)
            if (dist > threshold * 0.72f) {
                val isThreat = other.radius > p.radius * 1.10f
                val isPrey = p.radius > other.radius * 1.12f
                if (isThreat || isPrey) {
                    threatBuf.add(
                        Triple(
                            atan2(dy, dx),
                            isThreat,
                            if (isThreat) Color(0xFFFF5A5F) else Color(0xFF22C55E)
                        )
                    )
                    if (threatBuf.size >= 5) break
                }
            }
        }
        return threatBuf
    }
}
