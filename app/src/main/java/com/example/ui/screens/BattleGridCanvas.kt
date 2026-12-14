package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BattleUiState
import com.example.game.EnemyType
import com.example.game.EscortStance
import com.example.game.ParticleKind
import com.example.game.WeaponType
import com.example.ui.components.CrtStaticOverlay
import com.example.ui.components.RetroFrame
import com.example.ui.components.ScanlineOverlay
import com.example.ui.components.ShipRenderer
import com.example.ui.theme.FlameCoreWhite
import com.example.ui.theme.FlameDeepRed
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.FlameYellow
import com.example.ui.theme.GridLine
import com.example.ui.theme.PhosphorWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SilverBright
import com.example.ui.theme.SmokeDark
import com.example.ui.theme.SmokeLight
import com.example.ui.theme.SteelDim
import com.example.ui.theme.SteelMid
import com.example.ui.theme.VoidBlack
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BattleGridCanvas(
    state: BattleUiState,
    onSelectSlot: (Int?) -> Unit,
    onAssignStationaryAnchor: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val ship = state.mothership
    val infinite = rememberInfiniteTransition(label = "grid_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    // Continuous monotonic clock so multi-layer parallax stars & drifting wreckage NEVER loop-jump
    var bgTimeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val frameDt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    bgTimeSec += frameDt
                }
                lastNs = nowNs
            }
        }
    }
    val thrusterFlicker = (0.5f + 0.34f * sin(bgTimeSec * 36f) + 0.16f * sin(bgTimeSec * 61f)).coerceIn(0f, 1f)

    val textMeasurer = rememberTextMeasurer()
    val floatTextStyle = remember {
        TextStyle(
            fontFamily = SilkscreenFontFamily,
            fontSize = 9.sp,
            color = PhosphorWhite
        )
    }

    RetroFrame(
        modifier = modifier,
        backgroundColor = VoidBlack,
        borderColor = if (state.hullShakeTimerSec > 0f) PureWhite else SilverBright,
        cornerColor = PhosphorWhite,
        contentPadding = 4.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val gridAspect = ship.cols.toFloat() / ship.rows.toFloat()
            val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else gridAspect
            val boardModifier = if (containerAspect > gridAspect) {
                Modifier.aspectRatio(gridAspect)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(gridAspect)
            }

            Box(
                modifier = boardModifier
                    .background(VoidBlack)
                    .testTag("battle_grid_canvas")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(ship.tier, state.placingStationaryForEscortId) {
                            detectTapGestures { offset ->
                                val cellW = size.width.toFloat() / ship.cols
                                val cellH = size.height.toFloat() / ship.rows
                                val tapCol = offset.x / cellW
                                val tapRow = offset.y / cellH

                                if (state.placingStationaryForEscortId != null) {
                                    onAssignStationaryAnchor(tapCol, tapRow)
                                    return@detectTapGestures
                                }

                                var bestIdx: Int? = null
                                var bestDist = 0.88f
                                ship.hardpoints.forEachIndexed { idx, pos ->
                                    val d = hypot(tapCol - pos.x, tapRow - pos.y)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                onSelectSlot(bestIdx)
                            }
                        }
                ) {
                    val cellW = size.width / ship.cols
                    val cellH = size.height / ship.rows
                    val shakeOffset = if (state.hullShakeTimerSec > 0f) {
                        Offset(
                            (Random.nextFloat() - 0.5f) * 6.dp.toPx(),
                            (Random.nextFloat() - 0.5f) * 6.dp.toPx()
                        )
                    } else Offset.Zero

                    // 1. Deep space ash starfield (seamless continuous parallax)
                    for (i in 0 until 46) {
                        val layerSpeed = when (i % 3) {
                            0 -> 0.092f
                            1 -> 0.056f
                            else -> 0.030f
                        }
                        val baseX = ((i * 61 + 13) % 100) / 100f
                        val rawX = baseX - bgTimeSec * layerSpeed
                        val sx = ((rawX % 1f) + 1f) % 1f
                        val sy = ((i * 37 + 29) % 100) / 100f
                        val sz = if (i % 4 == 0) 2.2.dp.toPx() else 1.2.dp.toPx()
                        drawRect(
                            color = if (i % 3 == 0) SilverBright.copy(alpha = 0.65f) else SteelDim,
                            topLeft = Offset(sx * size.width, sy * size.height) + shakeOffset,
                            size = Size(sz, sz)
                        )
                    }

                    // 2. Drifting post-apocalyptic wreckage (seamless off-screen wrap + continuous spin)
                    val wreckSpan = 1.28f
                    for ((idx, wrk) in state.mission.wreckage.withIndex()) {
                        val driftSpeed = 0.022f * wrk.speedFactor
                        val wrapped = (((wrk.xFrac + 0.14f - bgTimeSec * driftSpeed) % wreckSpan) + wreckSpan) % wreckSpan
                        val wx = wrapped - 0.14f
                        val wy = wrk.yFrac
                        with(ShipRenderer) {
                            drawWreckageDebris(
                                center = Offset(wx * size.width, wy * size.height),
                                radius = cellW * if (wrk.large) 0.45f else 0.28f,
                                large = wrk.large,
                                rotationDeg = (idx * 55f) + bgTimeSec * 12f * wrk.speedFactor
                            )
                        }
                    }

                    // 3. Faint tactical grid
                    for (c in 0..ship.cols) {
                        val x = c * cellW
                        drawLine(GridLine.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), 1f)
                    }
                    for (r in 0..ship.rows) {
                        val y = r * cellH
                        drawLine(GridLine.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1f)
                    }

                    // 4. Deployed Proximity Mines & Floating Salvage Drops (drawn beneath ships)
                    val mineRadius = cellW * 0.055f
                    for (mine in state.mines) {
                        val mx = mine.x * cellW + shakeOffset.x
                        val my = mine.y * cellH + shakeOffset.y
                        val mPulse = (sin(mine.pulsePhase) * 0.5f + 0.5f).coerceIn(0f, 1f)
                        with(ShipRenderer) {
                            drawMine(
                                center = Offset(mx, my),
                                radius = mineRadius,
                                armed = mine.armTimerSec <= 0f,
                                pulse = mPulse
                            )
                        }
                    }
                    val dropRadius = cellW * 0.16f
                    for (drop in state.salvageDrops) {
                        val dx = drop.x * cellW + shakeOffset.x
                        val dy = drop.y * cellH + shakeOffset.y
                        val dPulse = (0.5f + 0.5f * sin(bgTimeSec * 5.2f + drop.id * 1.1f)).coerceIn(0f, 1f)
                        with(ShipRenderer) {
                            drawSalvageDrop(
                                center = Offset(dx, dy),
                                radius = dropRadius,
                                rotationDeg = drop.rotationDeg,
                                hasElectronics = drop.electronics > 0,
                                hasAlienTech = drop.alienTech > 0,
                                pulse = dPulse
                            )
                        }
                    }

                    // 5. STATIC SCULPTED MOTHERSHIP HULL & CORE
                    with(ShipRenderer) {
                        drawMothership(
                            spec = ship,
                            thrusterPulse = thrusterFlicker,
                            corePulse = pulse,
                            shakeOffset = shakeOffset
                        )
                    }

                    // 6. Hardpoints & Mounted Weapons (with recoil & muzzle flash!)
                    val weaponBySlot = state.weapons.associateBy { it.slotIndex }
                    val moduleRadius = cellW * 0.35f
                    ship.hardpoints.forEachIndexed { idx, pos ->
                        val isSelected = state.selectedSlotIndex == idx
                        val cx = pos.x * cellW + shakeOffset.x
                        val cy = pos.y * cellH + shakeOffset.y
                        val center = Offset(cx, cy)
                        val weapon = weaponBySlot[idx]

                        with(ShipRenderer) {
                            if (weapon == null) {
                                drawHardpointModule(
                                    center = center,
                                    radius = moduleRadius,
                                    isSelected = isSelected,
                                    pulse = pulse
                                )
                            } else {
                                val recoilNorm = (weapon.recoilSec / 0.25f).coerceIn(0f, 1f)
                                val flashNorm = (weapon.muzzleFlashSec / 0.16f).coerceIn(0f, 1f)
                                drawWeaponModule(
                                    type = weapon.type,
                                    center = center,
                                    radius = moduleRadius,
                                    angleDeg = weapon.angleDeg,
                                    isSelected = isSelected,
                                    pulse = pulse,
                                    cycleFraction = weapon.cycleBarFraction,
                                    isCoolingDown = weapon.isCoolingDown,
                                    isHeatWeapon = weapon.type.isContinuousHeat,
                                    recoilKick = recoilNorm,
                                    muzzleFlash = flashNorm,
                                    hpFraction = weapon.hp.toFloat() / weapon.maxHp.coerceAtLeast(1),
                                    hitFlash = weapon.hitFlashSec > 0f
                                )
                            }
                        }

                        if (isSelected && weapon != null) {
                            drawCircle(
                                color = SilverBright.copy(alpha = 0.55f),
                                radius = weapon.effectiveRange * state.galaxy.modifier.weaponRangeMult * cellW,
                                center = center,
                                style = Stroke(
                                    width = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            )
                        }
                    }

                    // 7. Fighter Bay Squadron + Patrol Zone Indicator
                    val fighterRadius = cellW * 0.23f
                    if (state.squadronStance == EscortStance.STATIONARY && state.escorts.isNotEmpty()) {
                        val avgX = state.escorts.map { it.anchorX }.average().toFloat() * cellW
                        val avgY = state.escorts.map { it.anchorY }.average().toFloat() * cellH
                        drawCircle(
                            color = SilverBright.copy(alpha = 0.55f),
                            radius = 1.15f * cellW,
                            center = Offset(avgX, avgY),
                            style = Stroke(
                                width = 1.1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                            )
                        )
                    }
                    for (esc in state.escorts) {
                        if (!esc.isAlive) continue
                        val ex = esc.x * cellW + shakeOffset.x
                        val ey = esc.y * cellH + shakeOffset.y
                        val shipFlicker = (0.5f + 0.35f * sin(bgTimeSec * 38f + esc.id * 2.1f) + 0.15f * sin(bgTimeSec * 67f + esc.id)).coerceIn(0f, 1f)
                        with(ShipRenderer) {
                            drawEscortShip(
                                center = Offset(ex, ey),
                                radius = fighterRadius,
                                angleDeg = esc.angleDeg,
                                isSelected = false,
                                muzzleFlash = esc.muzzleFlashSec > 0f,
                                thrusterFlicker = shipFlicker
                            )
                        }
                        if (esc.hp < esc.maxHp) {
                            val bw = cellW * 0.48f
                            val bx = ex - bw / 2f
                            val by = ey - fighterRadius - 4.5.dp.toPx()
                            val hpPct = (esc.hp.toFloat() / esc.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                            drawRect(VoidBlack, Offset(bx, by), Size(bw, 2.dp.toPx()))
                            drawRect(PhosphorWhite, Offset(bx, by), Size(bw * hpPct, 2.dp.toPx()))
                        }
                    }

                    // 7b. Automatic Salvage Collector Ship (launches from bay to retrieve scrap)
                    if (!state.collector.isDocked) {
                        val col = state.collector
                        val cx = col.x * cellW + shakeOffset.x
                        val cy = col.y * cellH + shakeOffset.y
                        val colFlicker = (0.5f + 0.36f * sin(bgTimeSec * 42f + 1.3f) + 0.14f * sin(bgTimeSec * 71f)).coerceIn(0f, 1f)
                        with(ShipRenderer) {
                            drawCollectorShip(
                                center = Offset(cx, cy),
                                radius = cellW * 0.24f,
                                angleDeg = col.angleDeg,
                                hasCargo = col.hasCargo,
                                hasElectronics = col.cargoElectronics > 0,
                                hasAlienTech = col.cargoAlienTech > 0,
                                grabFlash = col.grabFlashSec > 0f,
                                thrusterFlicker = colFlicker
                            )
                        }
                    }

                    // 8. Shield Carrier Barrier Auras (disabled visually when EMP-stunned!)
                    val auraPhase = (bgTimeSec * 16f) % 12f
                    for (enemy in state.enemies) {
                        if (enemy.type == EnemyType.SHIELD_CARRIER && !enemy.isEmpStunned) {
                            val ex = enemy.x * cellW
                            val ey = enemy.y * cellH
                            drawCircle(
                                color = SilverBright.copy(alpha = 0.35f + 0.25f * pulse),
                                radius = 2.15f * cellW,
                                center = Offset(ex, ey),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), phase = auraPhase)
                                )
                            )
                        }
                    }

                    // 9. Shockwave / Airburst / Mine / Ion Barrage rings
                    for (ring in state.rings) {
                        val progress = 1f - (ring.lifeSec / ring.maxLifeSec)
                        val radius = ring.maxRadius * cellW * progress.coerceIn(0.05f, 1f)
                        val alpha = (1f - progress).coerceIn(0f, 1f)
                        drawCircle(
                            color = (if (ring.isBarrage) PureWhite else SilverBright).copy(alpha = alpha),
                            radius = radius,
                            center = Offset(ring.x * cellW, ring.y * cellH),
                            style = Stroke(width = if (ring.isBarrage) 3.2.dp.toPx() else 2.0.dp.toPx())
                        )
                    }

                    // 10. Enemies (with thruster fire & EMP weapons-jam lightning arcs!)
                    for (enemy in state.enemies) {
                        val ex = enemy.x * cellW + shakeOffset.x
                        val ey = enemy.y * cellH + shakeOffset.y
                        val enemyRadius = cellW * when (enemy.type) {
                            EnemyType.SWARM_DRONE -> 0.27f
                            EnemyType.RAMMER -> 0.34f
                            EnemyType.GUNSHIP -> 0.37f
                            EnemyType.SHIELD_CARRIER -> 0.45f
                            EnemyType.ALIEN_VISITOR -> 0.38f
                        }
                        val enemyFlicker = (0.5f + 0.35f * sin(bgTimeSec * 36f + enemy.id * 1.9f) + 0.15f * sin(bgTimeSec * 63f + enemy.id)).coerceIn(0f, 1f)

                        with(ShipRenderer) {
                            drawEnemyCraft(
                                type = enemy.type,
                                center = Offset(ex, ey),
                                radius = enemyRadius,
                                angleDeg = enemy.angleDeg,
                                hitFlash = enemy.hitFlashSec > 0f,
                                shielded = enemy.shieldedByCarrier,
                                empStunned = enemy.isEmpStunned,
                                pulse = pulse,
                                thrusterFlicker = enemyFlicker
                            )
                        }

                        if (enemy.type == EnemyType.ALIEN_VISITOR) {
                            drawRect(
                                color = PureWhite.copy(alpha = 0.5f + 0.5f * pulse),
                                topLeft = Offset(ex - enemyRadius * 1.35f, ey - enemyRadius * 1.35f),
                                size = Size(enemyRadius * 2.7f, enemyRadius * 2.7f),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }

                        if (enemy.hp < enemy.maxHp || enemy.shieldHp > 0 || enemy.type == EnemyType.SHIELD_CARRIER || enemy.type == EnemyType.ALIEN_VISITOR) {
                            val barW = cellW * 0.78f
                            val barH = 3.dp.toPx()
                            val barLeft = ex - barW / 2f
                            val barTop = ey - enemyRadius - 7.dp.toPx()
                            val pct = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
                            drawRect(VoidBlack, Offset(barLeft, barTop), Size(barW, barH))
                            drawRect(PhosphorWhite, Offset(barLeft, barTop), Size(barW * pct, barH))
                            drawRect(SteelMid, Offset(barLeft, barTop), Size(barW, barH), style = Stroke(width = 0.8f))

                            if (enemy.maxShieldHp > 0 && enemy.shieldHp > 0) {
                                val shPct = (enemy.shieldHp.toFloat() / enemy.maxShieldHp).coerceIn(0f, 1f)
                                drawRect(SilverBright, Offset(barLeft, barTop - 3.5.dp.toPx()), Size(barW * shPct, 2.dp.toPx()))
                            }
                        }
                    }

                    // 11. Beams: Jagged Lightning Bolts (Arc Stasis) & Massive Double-Core Rail Beams
                    for (beam in state.beams) {
                        val alpha = (beam.lifeSec / beam.maxLifeSec).coerceIn(0f, 1f)
                        val start = Offset(beam.x1 * cellW, beam.y1 * cellH)
                        val end = Offset(beam.x2 * cellW, beam.y2 * cellH)

                        if (beam.isLightning) {
                            val segments = 7
                            val dx = end.x - start.x
                            val dy = end.y - start.y
                            val len = hypot(dx, dy).coerceAtLeast(1f)
                            val perpX = -dy / len
                            val perpY = dx / len
                            val rng = Random(beam.seed + (beam.lifeSec * 30f).toInt())

                            val boltPath = Path().apply {
                                moveTo(start.x, start.y)
                                for (s in 1 until segments) {
                                    val t = s.toFloat() / segments
                                    val jitter = (rng.nextFloat() - 0.5f) * cellW * 0.58f
                                    lineTo(start.x + dx * t + perpX * jitter, start.y + dy * t + perpY * jitter)
                                }
                                lineTo(end.x, end.y)
                            }
                            drawPath(boltPath, SilverBright.copy(alpha = alpha * 0.55f), style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(boltPath, PureWhite.copy(alpha = alpha), style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round))

                            // Secondary crackling fork near midpoint
                            val midX = start.x + dx * 0.55f
                            val midY = start.y + dy * 0.55f
                            val forkEnd = Offset(
                                midX + perpX * (rng.nextFloat() - 0.5f) * cellW * 0.9f + dx * 0.18f,
                                midY + perpY * (rng.nextFloat() - 0.5f) * cellW * 0.9f + dy * 0.18f
                            )
                            drawLine(PureWhite.copy(alpha = alpha * 0.8f), Offset(midX, midY), forkEnd, 1.4.dp.toPx(), cap = StrokeCap.Round)
                        } else if (beam.isRail) {
                            // Heavy hyper-velocity Rail Cannon discharge
                            drawLine(SilverBright.copy(alpha = alpha * 0.45f), start, end, strokeWidth = 8.5.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(PhosphorWhite.copy(alpha = alpha * 0.85f), start, end, strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Square)
                            drawLine(PureWhite.copy(alpha = alpha), start, end, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Square)
                        } else {
                            drawLine(PureWhite.copy(alpha = alpha), start, end, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Square)
                        }
                    }

                    // 12. Friendly Projectiles: High-velocity directional tracers & heavy Flak shells
                    for (proj in state.projectiles) {
                        if (proj.delaySec > 0f) continue
                        val px = proj.x * cellW
                        val py = proj.y * cellH
                        val prevPx = proj.prevX * cellW
                        val prevPy = proj.prevY * cellH
                        val vx = px - prevPx
                        val vy = py - prevPy
                        val vLen = hypot(vx, vy).coerceAtLeast(0.01f)

                        if (proj.isFlakShell) {
                            // Heavy artillery shell with bright tail
                            val tailLen = 10.dp.toPx()
                            val tx = px - (vx / vLen) * tailLen
                            val ty = py - (vy / vLen) * tailLen
                            drawLine(SilverBright.copy(alpha = 0.75f), Offset(tx, ty), Offset(px, py), 3.4.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(PureWhite, 3.6.dp.toPx(), Offset(px, py))
                        } else {
                            // Punchy kinetic tracer streak (Autocannon / Gatling / Fighter)
                            val streakLen = when (proj.sourceWeapon) {
                                WeaponType.PULSE_TURRET -> 11.dp.toPx()
                                WeaponType.GATLING_GUN -> 9.dp.toPx()
                                else -> 7.dp.toPx()
                            }
                            val strokeW = when (proj.sourceWeapon) {
                                WeaponType.PULSE_TURRET -> 2.8.dp.toPx()
                                WeaponType.GATLING_GUN -> 2.2.dp.toPx()
                                else -> 1.8.dp.toPx()
                            }
                            val tx = px - (vx / vLen) * streakLen
                            val ty = py - (vy / vLen) * streakLen
                            drawLine(SilverBright.copy(alpha = 0.55f), Offset(tx, ty), Offset(px, py), strokeW + 1.4.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(PureWhite, Offset(tx, ty), Offset(px, py), strokeW, cap = StrokeCap.Round)
                        }
                    }

                    // 13. Enemy Gunship Bolts (directional straight-line tracers)
                    for (bolt in state.enemyBolts) {
                        val bx = bolt.x * cellW
                        val by = bolt.y * cellH
                        val dvx = bolt.vx * cellW
                        val dvy = bolt.vy * cellH
                        val vLen = hypot(dvx, dvy).coerceAtLeast(0.01f)
                        val streakLen = 10.dp.toPx()
                        val tx = bx - (dvx / vLen) * streakLen
                        val ty = by - (dvy / vLen) * streakLen
                        drawLine(PureWhite, Offset(tx, ty), Offset(bx, by), 3.4.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(VoidBlack, Offset(tx, ty), Offset(bx, by), 1.4.dp.toPx(), cap = StrokeCap.Round)
                        val sz = 4.6.dp.toPx()
                        drawRect(VoidBlack, Offset(bx - sz / 2f, by - sz / 2f), Size(sz, sz))
                        drawRect(PureWhite, Offset(bx - sz / 2f, by - sz / 2f), Size(sz, sz), style = Stroke(width = 1.4.dp.toPx()))
                    }

                    // 14. Billowing Smoke Clouds (rendered behind bright fireballs)
                    for (p in state.particles) {
                        if (p.kind != ParticleKind.SMOKE) continue
                        val lifeFrac = (p.lifeSec / p.maxLifeSec).coerceIn(0f, 1f)
                        val ageFrac = 1f - lifeFrac
                        val puffRadius = p.sizePx * (0.55f + ageFrac * 1.15f)
                        val baseSmoke = if (p.shade == 0) SmokeLight else SmokeDark
                        drawCircle(
                            color = baseSmoke.copy(alpha = (lifeFrac * 0.58f).coerceIn(0f, 0.58f)),
                            radius = puffRadius,
                            center = Offset(p.x * cellW, p.y * cellH)
                        )
                    }

                    // 14b. Destruction Fireball Flashes
                    for (ex in state.explosions) {
                        val lifeFrac = (ex.lifeSec / ex.maxLifeSec).coerceIn(0f, 1f)
                        val progress = 1f - lifeFrac
                        val r = ex.maxRadius * cellW * (0.28f + 0.82f * progress)
                        val center = Offset(ex.x * cellW + shakeOffset.x, ex.y * cellH + shakeOffset.y)
                        drawCircle(
                            color = FlameDeepRed.copy(alpha = (lifeFrac * 0.65f).coerceIn(0f, 0.65f)),
                            radius = r * 1.12f,
                            center = center
                        )
                        drawCircle(
                            color = FlameOrange.copy(alpha = (lifeFrac * 0.85f).coerceIn(0f, 0.85f)),
                            radius = r * 0.84f,
                            center = center
                        )
                        if (lifeFrac > 0.25f) {
                            val coreAlpha = ((lifeFrac - 0.25f) / 0.75f).coerceIn(0f, 1f)
                            drawCircle(
                                color = FlameYellow.copy(alpha = coreAlpha * 0.95f),
                                radius = r * 0.56f,
                                center = center
                            )
                            drawCircle(
                                color = FlameCoreWhite.copy(alpha = coreAlpha),
                                radius = r * 0.30f,
                                center = center
                            )
                        }
                    }

                    // 14c. Fire Embers & Metallic Explosion Sparks
                    for (p in state.particles) {
                        if (p.kind == ParticleKind.SMOKE) continue
                        val alpha = (p.lifeSec / p.maxLifeSec).coerceIn(0f, 1f)
                        if (p.kind == ParticleKind.FIRE) {
                            val fireColor = when {
                                alpha > 0.68f -> FlameYellow
                                alpha > 0.34f -> FlameOrange
                                else -> FlameDeepRed
                            }.copy(alpha = alpha)
                            drawCircle(
                                color = fireColor,
                                radius = (p.sizePx * (0.45f + 0.55f * alpha)) * 0.55f,
                                center = Offset(p.x * cellW, p.y * cellH)
                            )
                        } else {
                            val color = when (p.shade) {
                                0 -> PureWhite
                                1 -> SilverBright
                                else -> SteelMid
                            }.copy(alpha = alpha)
                            drawRect(
                                color = color,
                                topLeft = Offset(p.x * cellW, p.y * cellH),
                                size = Size(p.sizePx, p.sizePx)
                            )
                        }
                    }

                    // 15. Salvage & Combat Popups
                    for (ft in state.floatingTexts) {
                        val alpha = (ft.lifeSec / 0.85f).coerceIn(0f, 1f)
                        drawText(
                            textMeasurer = textMeasurer,
                            text = ft.text,
                            style = floatTextStyle.copy(color = PhosphorWhite.copy(alpha = alpha)),
                            topLeft = Offset(
                                (ft.x * cellW - 18.dp.toPx()).coerceIn(2f, (size.width - 75.dp.toPx()).coerceAtLeast(2f)),
                                (ft.y * cellH).coerceIn(2f, (size.height - 16.dp.toPx()).coerceAtLeast(2f))
                            )
                        )
                    }

                    if (state.hullShakeTimerSec > 0.12f) {
                        drawRect(
                            color = Color.White.copy(alpha = 0.14f),
                            topLeft = Offset.Zero,
                            size = size
                        )
                    }
                }

                ScanlineOverlay(alpha = 0.055f)
                if (state.crtStaticTimerSec > 0f) {
                    CrtStaticOverlay(intensity = (state.crtStaticTimerSec * 2.5f).coerceIn(0.15f, 0.9f))
                }
            }
        }
    }
}
