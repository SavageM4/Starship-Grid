package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.game.EnemyType
import com.example.game.MothershipTierSpec
import com.example.game.ShipCoord
import com.example.game.WeaponType
import com.example.ui.theme.AlienTechBlue
import com.example.ui.theme.ElectronicsYellow
import com.example.ui.theme.FlameCoreWhite
import com.example.ui.theme.FlameDeepRed
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.FlameYellow
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelMid
import com.example.ui.theme.PhosphorWhite
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ScrapMetalGray
import com.example.ui.theme.SilverBright
import com.example.ui.theme.SpaceCharcoal
import com.example.ui.theme.SteelDim
import com.example.ui.theme.SteelMid
import com.example.ui.theme.VoidBlack

/**
 * Smooth sculpted monochrome spaceship, module, turret, escort, and enemy vector-pixel renderer.
 */
object ShipRenderer {

    private val HullShadow = Color(0xFF16191F)
    private val HullBase = Color(0xFF232832)
    private val HullDeck = Color(0xFF303744)
    private val HullHighlight = Color(0xFFBFC6D1)

    fun DrawScope.drawMothership(
        spec: MothershipTierSpec,
        thrusterPulse: Float,
        corePulse: Float,
        shakeOffset: Offset = Offset.Zero,
        showFutureOverlaySpec: MothershipTierSpec? = null,
        focusZoom: Float = 1f
    ) {
        val cw = (size.width / spec.cols) * focusZoom
        val ch = (size.height / spec.rows) * focusZoom
        val ox = size.width / 2f - spec.corePos.x * cw
        val oy = size.height / 2f - spec.corePos.y * ch
        fun pt(gx: Float, gy: Float): Offset {
            return if (focusZoom == 1f) {
                Offset(gx * cw + shakeOffset.x, gy * ch + shakeOffset.y)
            } else {
                Offset(ox + gx * cw + shakeOffset.x, oy + gy * ch + shakeOffset.y)
            }
        }

        val dx = spec.corePos.x - (if (spec.tier == 3) 5.1f else 5.2f)
        val dy = spec.corePos.y - 4.0f
        fun hpt(lx: Float, ly: Float) = pt(lx + dx, ly + dy)

        // Optional translucent blueprint preview for next Tier in Workshop
        if (showFutureOverlaySpec != null && showFutureOverlaySpec.tier > spec.tier) {
            drawHullBody(
                tier = showFutureOverlaySpec.tier,
                pt = ::hpt,
                blueprintOnly = true
            )
        }

        // Engine thruster fire exhaust plumes (behind hull)
        val engineYs = when (spec.tier) {
            1 -> listOf(3.55f to 2.35f, 4.45f to 2.35f)
            2 -> listOf(3.45f to 2.05f, 4.55f to 2.05f)
            else -> listOf(2.70f to 1.85f, 3.55f to 1.75f, 4.45f to 1.75f, 5.30f to 1.85f)
        }
        engineYs.forEachIndexed { idx, (ey, ex) ->
            val phaseFlicker = if (idx % 2 == 0) thrusterPulse else (1f - thrusterPulse)
            val len = cw * (0.66f + 0.38f * phaseFlicker)
            val nozzle = hpt(ex, ey)
            drawThrusterFlameLeft(
                nozzle = nozzle,
                length = len,
                halfWidth = ch * 0.22f,
                flicker = phaseFlicker
            )
        }

        // Main sculpted Mothership silhouette + layered armor modules
        drawHullBody(
            tier = spec.tier,
            pt = ::hpt,
            blueprintOnly = false
        )

        // Power conduit traces linking every gun module to the Command Core
        val corePt = pt(spec.corePos.x, spec.corePos.y)
        for (hp in spec.hardpoints) {
            val hpPt = pt(hp.x, hp.y)
            drawLine(
                color = PanelElevated.copy(alpha = 0.9f),
                start = corePt,
                end = hpPt,
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = SteelDim.copy(alpha = 0.65f),
                start = corePt,
                end = hpPt,
                strokeWidth = 0.8.dp.toPx()
            )
        }

        // Central Armored Command Core / Bridge Dome
        val coreR = cw * 0.44f
        drawCircle(VoidBlack, radius = coreR + 2.dp.toPx(), center = corePt)
        drawCircle(HullShadow, radius = coreR, center = corePt)
        drawCircle(HullDeck, radius = coreR * 0.78f, center = corePt)
        drawCircle(
            color = HullHighlight.copy(alpha = 0.6f + 0.4f * corePulse),
            radius = coreR * 0.42f,
            center = corePt
        )
        drawCircle(
            color = PhosphorWhite,
            radius = coreR * 0.18f,
            center = corePt
        )
        drawCircle(
            color = SilverBright.copy(alpha = 0.7f),
            radius = coreR,
            center = corePt,
            style = Stroke(width = 1.4.dp.toPx())
        )
    }

    fun hardpointPixelCenter(
        hp: ShipCoord,
        spec: MothershipTierSpec,
        canvasSize: Size,
        focusZoom: Float = 1f,
        shakeOffset: Offset = Offset.Zero
    ): Offset {
        val cw = (canvasSize.width / spec.cols) * focusZoom
        val ch = (canvasSize.height / spec.rows) * focusZoom
        return if (focusZoom == 1f) {
            Offset(hp.x * cw + shakeOffset.x, hp.y * ch + shakeOffset.y)
        } else {
            val ox = canvasSize.width / 2f - spec.corePos.x * cw
            val oy = canvasSize.height / 2f - spec.corePos.y * ch
            Offset(ox + hp.x * cw + shakeOffset.x, oy + hp.y * ch + shakeOffset.y)
        }
    }

    private fun DrawScope.drawHullBody(
        tier: Int,
        pt: (Float, Float) -> Offset,
        blueprintOnly: Boolean
    ) {
        val hullOutline = Path()
        val innerSpine = Path()

        when (tier) {
            1 -> {
                // MK-I REMNANT HULK: Compact salvaged frigate with aft wing pods & tapered bow
                hullOutline.apply {
                    moveTo(pt(2.35f, 3.20f).x, pt(2.35f, 3.20f).y)
                    lineTo(pt(2.90f, 2.15f).x, pt(2.90f, 2.15f).y)
                    lineTo(pt(4.25f, 2.05f).x, pt(4.25f, 2.05f).y)
                    lineTo(pt(4.85f, 2.40f).x, pt(4.85f, 2.40f).y)
                    lineTo(pt(6.65f, 2.85f).x, pt(6.65f, 2.85f).y)
                    lineTo(pt(7.75f, 3.65f).x, pt(7.75f, 3.65f).y)
                    lineTo(pt(7.75f, 4.35f).x, pt(7.75f, 4.35f).y)
                    lineTo(pt(6.65f, 5.15f).x, pt(6.65f, 5.15f).y)
                    lineTo(pt(4.85f, 5.60f).x, pt(4.85f, 5.60f).y)
                    lineTo(pt(4.25f, 5.95f).x, pt(4.25f, 5.95f).y)
                    lineTo(pt(2.90f, 5.85f).x, pt(2.90f, 5.85f).y)
                    lineTo(pt(2.35f, 4.80f).x, pt(2.35f, 4.80f).y)
                    close()
                }
                innerSpine.apply {
                    moveTo(pt(2.85f, 3.45f).x, pt(2.85f, 3.45f).y)
                    lineTo(pt(6.95f, 3.45f).x, pt(6.95f, 3.45f).y)
                    lineTo(pt(7.45f, 4.00f).x, pt(7.45f, 4.00f).y)
                    lineTo(pt(6.95f, 4.55f).x, pt(6.95f, 4.55f).y)
                    lineTo(pt(2.85f, 4.55f).x, pt(2.85f, 4.55f).y)
                    close()
                }
            }

            2 -> {
                // MK-II BASTION CRUISER: Swept wing sponsons + elongated reinforced spearhead bow
                hullOutline.apply {
                    moveTo(pt(2.05f, 3.10f).x, pt(2.05f, 3.10f).y)
                    lineTo(pt(2.65f, 1.50f).x, pt(2.65f, 1.50f).y)
                    lineTo(pt(4.10f, 1.45f).x, pt(4.10f, 1.45f).y)
                    lineTo(pt(4.75f, 2.15f).x, pt(4.75f, 2.15f).y)
                    lineTo(pt(6.15f, 2.25f).x, pt(6.15f, 2.25f).y)
                    lineTo(pt(7.35f, 2.95f).x, pt(7.35f, 2.95f).y)
                    lineTo(pt(8.65f, 3.72f).x, pt(8.65f, 3.72f).y)
                    lineTo(pt(8.65f, 4.28f).x, pt(8.65f, 4.28f).y)
                    lineTo(pt(7.35f, 5.05f).x, pt(7.35f, 5.05f).y)
                    lineTo(pt(6.15f, 5.75f).x, pt(6.15f, 5.75f).y)
                    lineTo(pt(4.75f, 5.85f).x, pt(4.75f, 5.85f).y)
                    lineTo(pt(4.10f, 6.55f).x, pt(4.10f, 6.55f).y)
                    lineTo(pt(2.65f, 6.50f).x, pt(2.65f, 6.50f).y)
                    lineTo(pt(2.05f, 4.90f).x, pt(2.05f, 4.90f).y)
                    close()
                }
                innerSpine.apply {
                    moveTo(pt(2.55f, 3.20f).x, pt(2.55f, 3.20f).y)
                    lineTo(pt(7.20f, 3.35f).x, pt(7.20f, 3.35f).y)
                    lineTo(pt(8.25f, 4.00f).x, pt(8.25f, 4.00f).y)
                    lineTo(pt(7.20f, 4.65f).x, pt(7.20f, 4.65f).y)
                    lineTo(pt(2.55f, 4.80f).x, pt(2.55f, 4.80f).y)
                    close()
                }
            }

            else -> {
                // MK-III LEVIATHAN ARK: Heavy twin-prow hammerhead apocalypse ark
                hullOutline.apply {
                    moveTo(pt(1.85f, 2.35f).x, pt(1.85f, 2.35f).y)
                    lineTo(pt(2.45f, 1.25f).x, pt(2.45f, 1.25f).y)
                    lineTo(pt(4.15f, 1.25f).x, pt(4.15f, 1.25f).y)
                    lineTo(pt(4.85f, 1.85f).x, pt(4.85f, 1.85f).y)
                    lineTo(pt(6.65f, 1.95f).x, pt(6.65f, 1.95f).y)
                    lineTo(pt(7.85f, 1.80f).x, pt(7.85f, 1.80f).y)
                    lineTo(pt(8.85f, 2.35f).x, pt(8.85f, 2.35f).y)
                    lineTo(pt(8.65f, 3.20f).x, pt(8.65f, 3.20f).y)
                    lineTo(pt(8.25f, 3.55f).x, pt(8.25f, 3.55f).y)
                    lineTo(pt(8.25f, 4.45f).x, pt(8.25f, 4.45f).y)
                    lineTo(pt(8.65f, 4.80f).x, pt(8.65f, 4.80f).y)
                    lineTo(pt(8.85f, 5.65f).x, pt(8.85f, 5.65f).y)
                    lineTo(pt(7.85f, 6.20f).x, pt(7.85f, 6.20f).y)
                    lineTo(pt(6.65f, 6.05f).x, pt(6.65f, 6.05f).y)
                    lineTo(pt(4.85f, 6.15f).x, pt(4.85f, 6.15f).y)
                    lineTo(pt(4.15f, 6.75f).x, pt(4.15f, 6.75f).y)
                    lineTo(pt(2.45f, 6.75f).x, pt(2.45f, 6.75f).y)
                    lineTo(pt(1.85f, 5.65f).x, pt(1.85f, 5.65f).y)
                    close()
                }
                innerSpine.apply {
                    moveTo(pt(2.35f, 3.05f).x, pt(2.35f, 3.05f).y)
                    lineTo(pt(7.70f, 3.15f).x, pt(7.70f, 3.15f).y)
                    lineTo(pt(8.05f, 4.00f).x, pt(8.05f, 4.00f).y)
                    lineTo(pt(7.70f, 4.85f).x, pt(7.70f, 4.85f).y)
                    lineTo(pt(2.35f, 4.95f).x, pt(2.35f, 4.95f).y)
                    close()
                }
            }
        }

        if (blueprintOnly) {
            drawPath(hullOutline, color = SteelDim.copy(alpha = 0.25f))
            drawPath(
                hullOutline,
                color = SilverBright.copy(alpha = 0.65f),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                )
            )
            return
        }

        // Outer shadow drop + armored body
        drawPath(hullOutline, color = HullBase)
        drawPath(innerSpine, color = HullDeck)
        drawPath(innerSpine, color = HullShadow, style = Stroke(width = 1.4.dp.toPx()))

        // Armor seam ribs across the fuselage
        val ribXs = if (tier == 1) listOf(3.8f, 5.0f, 6.1f) else listOf(3.4f, 4.8f, 6.2f, 7.2f)
        for (rx in ribXs) {
            drawLine(
                color = HullShadow,
                start = pt(rx, 2.75f),
                end = pt(rx, 5.25f),
                strokeWidth = 1.4.dp.toPx()
            )
        }

        // Post-apocalyptic salvage weld scars & patch plates
        drawLine(
            color = VoidBlack,
            start = pt(4.25f, 3.55f),
            end = pt(4.75f, 3.90f),
            strokeWidth = 1.8.dp.toPx()
        )
        drawLine(
            color = SilverBright.copy(alpha = 0.55f),
            start = pt(4.28f, 3.52f),
            end = pt(4.78f, 3.87f),
            strokeWidth = 0.8.dp.toPx()
        )
        drawLine(
            color = VoidBlack,
            start = pt(5.75f, 4.35f),
            end = pt(6.25f, 4.65f),
            strokeWidth = 1.8.dp.toPx()
        )

        // Bright top-edge metallic rim + crisp black outer contour
        drawPath(
            hullOutline,
            color = HullHighlight.copy(alpha = 0.72f),
            style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Miter)
        )
        drawPath(
            hullOutline,
            color = VoidBlack,
            style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Miter)
        )

        // Forward nose navigation lights
        val noseTipX = when (tier) {
            1 -> 7.65f
            2 -> 8.55f
            else -> 8.70f
        }
        if (tier < 3) {
            drawCircle(PhosphorWhite, radius = 2.dp.toPx(), center = pt(noseTipX, 4.0f))
        } else {
            drawCircle(PhosphorWhite, radius = 2.dp.toPx(), center = pt(noseTipX, 2.65f))
            drawCircle(PhosphorWhite, radius = 2.dp.toPx(), center = pt(noseTipX, 5.35f))
        }
    }

    fun DrawScope.drawHardpointModule(
        center: Offset,
        radius: Float,
        isSelected: Boolean,
        pulse: Float
    ) {
        // Recessed octagonal/circular module bay bolted into the ship hull
        drawCircle(VoidBlack, radius = radius * 1.05f, center = center)
        drawCircle(PanelDark, radius = radius * 0.92f, center = center)
        drawCircle(
            color = SteelMid,
            radius = radius * 0.92f,
            center = center,
            style = Stroke(width = 1.3.dp.toPx())
        )
        drawCircle(
            color = SteelDim,
            radius = radius * 0.58f,
            center = center,
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        )
        // Crosshair socket tick
        val tick = radius * 0.32f
        drawLine(SilverBright.copy(alpha = 0.7f), Offset(center.x - tick, center.y), Offset(center.x + tick, center.y), 1.2.dp.toPx())
        drawLine(SilverBright.copy(alpha = 0.7f), Offset(center.x, center.y - tick), Offset(center.x, center.y + tick), 1.2.dp.toPx())

        if (isSelected) {
            drawCircle(
                color = PhosphorWhite.copy(alpha = 0.65f + 0.35f * pulse),
                radius = radius * 1.18f,
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
    }

    fun DrawScope.drawWeaponModule(
        type: WeaponType,
        center: Offset,
        radius: Float,
        angleDeg: Float,
        isSelected: Boolean,
        pulse: Float,
        cycleFraction: Float = 1f,
        isCoolingDown: Boolean = false,
        isHeatWeapon: Boolean = false,
        recoilKick: Float = 0f,
        muzzleFlash: Float = 0f,
        hpFraction: Float = 1f,
        hitFlash: Boolean = false,
        showStatusBar: Boolean = true
    ) {
        // Armored mounting collar
        drawCircle(VoidBlack, radius = radius * 1.08f, center = center)
        drawCircle(PanelMid, radius = radius * 0.95f, center = center)
        drawCircle(SilverBright.copy(alpha = 0.7f), radius = radius * 0.95f, center = center, style = Stroke(width = 1.2.dp.toPx()))

        val kick = recoilKick.coerceIn(0f, 1f) * radius * 0.34f
        val flash = muzzleFlash.coerceIn(0f, 1f)

        rotate(degrees = angleDeg, pivot = center) {
            when (type) {
                WeaponType.PULSE_TURRET -> {
                    // Heavy twin-barrel recoiling autocannon
                    val bw = radius * 0.22f
                    val bl = radius * 1.02f
                    drawRect(SilverBright, Offset(center.x - radius * 0.36f, center.y - bl + kick), Size(bw, bl * 0.85f))
                    drawRect(SilverBright, Offset(center.x + radius * 0.14f, center.y - bl + kick), Size(bw, bl * 0.85f))
                    drawRect(PureWhite, Offset(center.x - radius * 0.36f, center.y - bl + kick), Size(bw, radius * 0.20f))
                    drawRect(PureWhite, Offset(center.x + radius * 0.14f, center.y - bl + kick), Size(bw, radius * 0.20f))
                    drawCircle(HullDeck, radius * 0.58f, center)
                    drawCircle(PhosphorWhite, radius * 0.58f, center, style = Stroke(width = 1.3.dp.toPx()))
                    drawCircle(SilverBright, radius * 0.22f, center)
                    if (flash > 0f) {
                        drawMuzzleCone(Offset(center.x - radius * 0.25f, center.y - bl), radius * 0.65f, flash)
                        drawMuzzleCone(Offset(center.x + radius * 0.25f, center.y - bl), radius * 0.65f, flash)
                    }
                }

                WeaponType.STASIS_TURRET -> {
                    // Twin Tesla arc prongs + capacitor dome
                    val dish = Path().apply {
                        moveTo(center.x - radius * 0.58f, center.y - radius * 0.12f)
                        quadraticTo(center.x, center.y - radius * 0.62f, center.x + radius * 0.58f, center.y - radius * 0.12f)
                        lineTo(center.x + radius * 0.38f, center.y + radius * 0.42f)
                        lineTo(center.x - radius * 0.38f, center.y + radius * 0.42f)
                        close()
                    }
                    drawPath(dish, HullDeck)
                    drawPath(dish, PhosphorWhite, style = Stroke(width = 1.3.dp.toPx()))
                    drawLine(SilverBright, Offset(center.x - radius * 0.28f, center.y - radius * 0.2f), Offset(center.x - radius * 0.18f, center.y - radius * 0.86f + kick * 0.5f), 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(SilverBright, Offset(center.x + radius * 0.28f, center.y - radius * 0.2f), Offset(center.x + radius * 0.18f, center.y - radius * 0.86f + kick * 0.5f), 2.dp.toPx(), cap = StrokeCap.Round)
                    val tip = Offset(center.x, center.y - radius * 0.82f)
                    drawCircle(PureWhite, radius * (0.20f + 0.12f * flash), tip)
                    if (flash > 0f) {
                        drawCircle(PureWhite.copy(alpha = 0.7f * flash), radius * 0.62f, tip, style = Stroke(width = 1.6.dp.toPx()))
                    }
                }

                WeaponType.MINE_LAUNCHER -> {
                    // Hexagonal mine bay with 3 armed mine chutes
                    val bay = Path().apply {
                        moveTo(center.x, center.y - radius * 0.76f)
                        lineTo(center.x + radius * 0.68f, center.y - radius * 0.34f)
                        lineTo(center.x + radius * 0.68f, center.y + radius * 0.38f)
                        lineTo(center.x, center.y + radius * 0.74f)
                        lineTo(center.x - radius * 0.68f, center.y + radius * 0.38f)
                        lineTo(center.x - radius * 0.68f, center.y - radius * 0.34f)
                        close()
                    }
                    drawPath(bay, HullDeck)
                    drawPath(bay, SilverBright, style = Stroke(width = 1.4.dp.toPx()))
                    drawCircle(VoidBlack, radius * 0.24f, Offset(center.x, center.y - radius * 0.28f))
                    drawCircle(PureWhite, radius * 0.14f, Offset(center.x, center.y - radius * 0.28f))
                    drawCircle(VoidBlack, radius * 0.20f, Offset(center.x - radius * 0.30f, center.y + radius * 0.22f))
                    drawCircle(SilverBright, radius * 0.12f, Offset(center.x - radius * 0.30f, center.y + radius * 0.22f))
                    drawCircle(VoidBlack, radius * 0.20f, Offset(center.x + radius * 0.30f, center.y + radius * 0.22f))
                    drawCircle(SilverBright, radius * 0.12f, Offset(center.x + radius * 0.30f, center.y + radius * 0.22f))
                    if (flash > 0f) {
                        drawCircle(PureWhite.copy(alpha = 0.65f * flash), radius * 0.85f, center, style = Stroke(width = 1.6.dp.toPx()))
                    }
                }

                WeaponType.FLAK_CANNON -> {
                    // Heavy long-range artillery barrel with muzzle brake & armored breech
                    val bLen = radius * 1.15f
                    drawRect(
                        color = SilverBright,
                        topLeft = Offset(center.x - radius * 0.20f, center.y - bLen + kick),
                        size = Size(radius * 0.40f, bLen * 0.92f)
                    )
                    // Heavy muzzle brake at barrel tip
                    drawRect(
                        color = PureWhite,
                        topLeft = Offset(center.x - radius * 0.32f, center.y - bLen - radius * 0.08f + kick),
                        size = Size(radius * 0.64f, radius * 0.22f)
                    )
                    // Heavy breech housing
                    drawRect(
                        color = HullDeck,
                        topLeft = Offset(center.x - radius * 0.58f, center.y - radius * 0.34f),
                        size = Size(radius * 1.16f, radius * 0.84f)
                    )
                    drawRect(
                        color = PhosphorWhite,
                        topLeft = Offset(center.x - radius * 0.58f, center.y - radius * 0.34f),
                        size = Size(radius * 1.16f, radius * 0.84f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    if (flash > 0f) {
                        drawMuzzleCone(Offset(center.x, center.y - bLen - radius * 0.05f), radius * 1.15f, flash)
                    }
                }

                WeaponType.GATLING_GUN -> {
                    // Close-range 4-barrel rotary cluster + circular ammo drum
                    val bLen = radius * 0.96f
                    for (dx in listOf(-0.30f, -0.10f, 0.10f, 0.30f)) {
                        drawLine(
                            color = SilverBright,
                            start = Offset(center.x + radius * dx, center.y - radius * 0.12f + kick * 0.6f),
                            end = Offset(center.x + radius * dx, center.y - bLen + kick * 0.6f),
                            strokeWidth = 1.8.dp.toPx()
                        )
                    }
                    // Cooling barrel clamp ring
                    drawRect(
                        color = PureWhite,
                        topLeft = Offset(center.x - radius * 0.36f, center.y - bLen * 0.72f + kick * 0.6f),
                        size = Size(radius * 0.72f, radius * 0.14f)
                    )
                    // Rotary drum receiver
                    drawCircle(HullDeck, radius * 0.54f, Offset(center.x, center.y + radius * 0.10f))
                    drawCircle(PhosphorWhite, radius * 0.54f, Offset(center.x, center.y + radius * 0.10f), style = Stroke(width = 1.3.dp.toPx()))
                    drawCircle(SilverBright, radius * 0.24f, Offset(center.x + radius * 0.42f, center.y + radius * 0.18f))
                    if (flash > 0f) {
                        drawMuzzleCone(Offset(center.x, center.y - bLen), radius * 0.80f, flash)
                    }
                }

                WeaponType.RAIL_CANNON -> {
                    // Extended twin magnetic accelerator rails + heavy capacitor spine
                    val rLen = radius * 1.24f
                    drawRect(SilverBright, Offset(center.x - radius * 0.30f, center.y - rLen + kick), Size(radius * 0.16f, rLen * 0.95f))
                    drawRect(SilverBright, Offset(center.x + radius * 0.14f, center.y - rLen + kick), Size(radius * 0.16f, rLen * 0.95f))
                    drawLine(PureWhite, Offset(center.x, center.y + kick * 0.4f), Offset(center.x, center.y - rLen + kick), (1.8f + 2.0f * flash).dp.toPx())
                    val housing = Path().apply {
                        moveTo(center.x - radius * 0.46f, center.y - radius * 0.22f)
                        lineTo(center.x + radius * 0.46f, center.y - radius * 0.22f)
                        lineTo(center.x + radius * 0.56f, center.y + radius * 0.52f)
                        lineTo(center.x - radius * 0.56f, center.y + radius * 0.52f)
                        close()
                    }
                    drawPath(housing, HullDeck)
                    drawPath(housing, PhosphorWhite, style = Stroke(width = 1.4.dp.toPx()))
                    if (flash > 0f) {
                        drawMuzzleCone(Offset(center.x, center.y - rLen), radius * 1.35f, flash)
                    }
                }
            }
        }

        if (hitFlash) {
            drawCircle(PureWhite.copy(alpha = 0.55f), radius * 1.05f, center)
        }

        // Armor HP bar above turret if damaged by enemy fire/rammers
        if (hpFraction < 0.999f) {
            val barW = radius * 1.6f
            val barH = 2.4.dp.toPx()
            val bx = center.x - barW / 2f
            val by = center.y - radius * 1.22f
            drawRect(VoidBlack, Offset(bx, by), Size(barW, barH))
            drawRect(SilverBright, Offset(bx, by), Size(barW * hpFraction.coerceIn(0f, 1f), barH))
        }

        // Cooldown or Continuous-Fire Heat micro-bar below module
        if (showStatusBar) {
            val barW = radius * 1.55f
            val barH = 2.4.dp.toPx()
            val bx = center.x - barW / 2f
            val by = center.y + radius * 0.94f
            when {
                isCoolingDown -> {
                    drawRect(VoidBlack, Offset(bx, by), Size(barW, barH))
                    drawRect(
                        SilverBright.copy(alpha = 0.55f + 0.45f * pulse),
                        Offset(bx, by),
                        Size(barW * cycleFraction.coerceIn(0f, 1f), barH)
                    )
                }
                isHeatWeapon && cycleFraction > 0.04f -> {
                    drawRect(VoidBlack, Offset(bx, by), Size(barW, barH))
                    drawRect(PureWhite, Offset(bx, by), Size(barW * cycleFraction.coerceIn(0f, 1f), barH))
                }
            }
        }

        if (isSelected) {
            drawCircle(
                color = PhosphorWhite.copy(alpha = 0.65f + 0.35f * pulse),
                radius = radius * 1.24f,
                center = center,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
    }

    private fun DrawScope.drawMuzzleCone(tip: Offset, size: Float, intensity: Float) {
        val cone = Path().apply {
            moveTo(tip.x, tip.y - size)
            lineTo(tip.x + size * 0.38f, tip.y + size * 0.05f)
            lineTo(tip.x - size * 0.38f, tip.y + size * 0.05f)
            close()
        }
        drawPath(cone, PureWhite.copy(alpha = (0.95f * intensity).coerceIn(0f, 1f)))
        drawLine(
            color = PureWhite.copy(alpha = (0.9f * intensity).coerceIn(0f, 1f)),
            start = Offset(tip.x - size * 0.55f, tip.y - size * 0.15f),
            end = Offset(tip.x + size * 0.55f, tip.y - size * 0.15f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    fun DrawScope.drawMine(
        center: Offset,
        radius: Float,
        armed: Boolean,
        pulse: Float
    ) {
        // Subtle compact proximity trigger perimeter
        if (armed) {
            drawCircle(
                color = SteelDim.copy(alpha = 0.30f + 0.18f * pulse),
                radius = radius * 2.0f,
                center = center,
                style = Stroke(width = 0.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f, 3f)))
            )
        }
        // Compact spiked proximity mine body
        val spikeLen = radius * 1.42f
        drawLine(SilverBright, Offset(center.x - spikeLen, center.y), Offset(center.x + spikeLen, center.y), 0.9.dp.toPx())
        drawLine(SilverBright, Offset(center.x, center.y - spikeLen), Offset(center.x, center.y + spikeLen), 0.9.dp.toPx())
        val diag = spikeLen * 0.74f
        drawLine(SteelMid, Offset(center.x - diag, center.y - diag), Offset(center.x + diag, center.y + diag), 0.75.dp.toPx())
        drawLine(SteelMid, Offset(center.x + diag, center.y - diag), Offset(center.x - diag, center.y + diag), 0.75.dp.toPx())

        drawCircle(VoidBlack, radius * 0.95f, center)
        drawCircle(HullDeck, radius * 0.82f, center)
        drawCircle(PhosphorWhite, radius * 0.82f, center, style = Stroke(width = 0.8.dp.toPx()))
        drawCircle(
            color = if (armed) PureWhite.copy(alpha = 0.50f + 0.50f * pulse) else SteelDim,
            radius = radius * 0.38f,
            center = center
        )
    }

    private fun DrawScope.drawThrusterFlameLeft(
        nozzle: Offset,
        length: Float,
        halfWidth: Float,
        flicker: Float
    ) {
        val sway = (flicker - 0.5f) * halfWidth * 0.28f
        val outer = Path().apply {
            moveTo(nozzle.x, nozzle.y - halfWidth)
            lineTo(nozzle.x - length * 1.12f, nozzle.y + sway)
            lineTo(nozzle.x, nozzle.y + halfWidth)
            close()
        }
        val mid = Path().apply {
            moveTo(nozzle.x, nozzle.y - halfWidth * 0.68f)
            lineTo(nozzle.x - length * 0.78f, nozzle.y + sway * 0.5f)
            lineTo(nozzle.x, nozzle.y + halfWidth * 0.68f)
            close()
        }
        val core = Path().apply {
            moveTo(nozzle.x, nozzle.y - halfWidth * 0.36f)
            lineTo(nozzle.x - length * 0.44f, nozzle.y)
            lineTo(nozzle.x, nozzle.y + halfWidth * 0.36f)
            close()
        }
        drawPath(outer, FlameOrange.copy(alpha = 0.78f + 0.18f * flicker))
        drawPath(mid, FlameYellow.copy(alpha = 0.88f))
        drawPath(core, FlameCoreWhite)
    }

    private fun DrawScope.drawThrusterFlameDown(
        nozzle: Offset,
        length: Float,
        halfWidth: Float,
        flicker: Float,
        isAlien: Boolean = false
    ) {
        val sway = (flicker - 0.5f) * halfWidth * 0.32f
        val flameLen = length * (0.76f + 0.46f * flicker)
        val outer = Path().apply {
            moveTo(nozzle.x - halfWidth, nozzle.y)
            lineTo(nozzle.x + sway, nozzle.y + flameLen * 1.12f)
            lineTo(nozzle.x + halfWidth, nozzle.y)
            close()
        }
        val mid = Path().apply {
            moveTo(nozzle.x - halfWidth * 0.66f, nozzle.y)
            lineTo(nozzle.x + sway * 0.5f, nozzle.y + flameLen * 0.76f)
            lineTo(nozzle.x + halfWidth * 0.66f, nozzle.y)
            close()
        }
        val core = Path().apply {
            moveTo(nozzle.x - halfWidth * 0.34f, nozzle.y)
            lineTo(nozzle.x, nozzle.y + flameLen * 0.42f)
            lineTo(nozzle.x + halfWidth * 0.34f, nozzle.y)
            close()
        }
        if (isAlien) {
            drawPath(outer, AlienTechBlue.copy(alpha = 0.72f + 0.22f * flicker))
            drawPath(mid, PureWhite.copy(alpha = 0.82f))
            drawPath(core, PureWhite)
        } else {
            drawPath(outer, FlameDeepRed.copy(alpha = 0.62f))
            drawPath(outer, FlameOrange.copy(alpha = 0.78f + 0.18f * flicker))
            drawPath(mid, FlameYellow.copy(alpha = 0.90f))
            drawPath(core, FlameCoreWhite)
        }
    }

    fun DrawScope.drawEscortShip(
        center: Offset,
        radius: Float,
        angleDeg: Float,
        isSelected: Boolean,
        muzzleFlash: Boolean = false,
        thrusterFlicker: Float = 0.5f
    ) {
        rotate(degrees = angleDeg, pivot = center) {
            // Twin flickering thruster flames trailing behind fighter nozzles
            drawThrusterFlameDown(
                nozzle = Offset(center.x - radius * 0.17f, center.y + radius * 0.84f),
                length = radius * 0.82f,
                halfWidth = radius * 0.15f,
                flicker = thrusterFlicker
            )
            drawThrusterFlameDown(
                nozzle = Offset(center.x + radius * 0.17f, center.y + radius * 0.84f),
                length = radius * 0.82f,
                halfWidth = radius * 0.15f,
                flicker = 1f - thrusterFlicker * 0.65f
            )

            val body = Path().apply {
                moveTo(center.x, center.y - radius * 1.12f)
                lineTo(center.x + radius * 0.30f, center.y - radius * 0.25f)
                lineTo(center.x + radius * 0.96f, center.y + radius * 0.42f)
                lineTo(center.x + radius * 0.34f, center.y + radius * 0.55f)
                lineTo(center.x + radius * 0.20f, center.y + radius * 0.86f)
                lineTo(center.x - radius * 0.20f, center.y + radius * 0.86f)
                lineTo(center.x - radius * 0.34f, center.y + radius * 0.55f)
                lineTo(center.x - radius * 0.96f, center.y + radius * 0.42f)
                lineTo(center.x - radius * 0.30f, center.y - radius * 0.25f)
                close()
            }
            drawPath(body, HullDeck)
            drawPath(body, PhosphorWhite, style = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Miter))
            drawLine(PureWhite, Offset(center.x, center.y - radius * 0.55f), Offset(center.x, center.y - radius * 0.05f), 2.dp.toPx(), cap = StrokeCap.Round)
            if (muzzleFlash) {
                drawMuzzleCone(Offset(center.x, center.y - radius * 1.12f), radius * 0.65f, 1f)
            }
        }
        if (isSelected) {
            drawCircle(
                color = PhosphorWhite.copy(alpha = 0.8f),
                radius = radius * 1.28f,
                center = center,
                style = Stroke(width = 1.3.dp.toPx())
            )
        }
    }

    fun DrawScope.drawCollectorShip(
        center: Offset,
        radius: Float,
        angleDeg: Float,
        hasCargo: Boolean,
        hasElectronics: Boolean,
        hasAlienTech: Boolean,
        grabFlash: Boolean,
        thrusterFlicker: Float
    ) {
        rotate(degrees = angleDeg, pivot = center) {
            // Twin rear utility thruster flames
            drawThrusterFlameDown(
                nozzle = Offset(center.x - radius * 0.34f, center.y + radius * 0.78f),
                length = radius * 0.78f,
                halfWidth = radius * 0.17f,
                flicker = thrusterFlicker
            )
            drawThrusterFlameDown(
                nozzle = Offset(center.x + radius * 0.34f, center.y + radius * 0.78f),
                length = radius * 0.78f,
                halfWidth = radius * 0.17f,
                flicker = 1f - thrusterFlicker * 0.55f
            )

            // Forward twin grapple arms
            drawLine(
                color = SilverBright,
                start = Offset(center.x - radius * 0.44f, center.y - radius * 0.32f),
                end = Offset(center.x - radius * 0.52f, center.y - radius * 0.98f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = SilverBright,
                start = Offset(center.x - radius * 0.52f, center.y - radius * 0.98f),
                end = Offset(center.x - radius * 0.24f, center.y - radius * 1.12f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = SilverBright,
                start = Offset(center.x + radius * 0.44f, center.y - radius * 0.32f),
                end = Offset(center.x + radius * 0.52f, center.y - radius * 0.98f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = SilverBright,
                start = Offset(center.x + radius * 0.52f, center.y - radius * 0.98f),
                end = Offset(center.x + radius * 0.24f, center.y - radius * 1.12f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Carried salvage nugget held in front grapple jaws
            if (hasCargo) {
                val cargoColor = when {
                    hasAlienTech -> AlienTechBlue
                    hasElectronics -> ElectronicsYellow
                    else -> ScrapMetalGray
                }
                drawCircle(cargoColor, radius * 0.28f, Offset(center.x, center.y - radius * 0.80f))
                drawCircle(PureWhite, radius * 0.12f, Offset(center.x, center.y - radius * 0.80f))
            }

            // Chunky armored utility tug chassis
            val hull = Path().apply {
                moveTo(center.x - radius * 0.46f, center.y - radius * 0.42f)
                lineTo(center.x + radius * 0.46f, center.y - radius * 0.42f)
                lineTo(center.x + radius * 0.68f, center.y + radius * 0.18f)
                lineTo(center.x + radius * 0.52f, center.y + radius * 0.78f)
                lineTo(center.x - radius * 0.52f, center.y + radius * 0.78f)
                lineTo(center.x - radius * 0.68f, center.y + radius * 0.18f)
                close()
            }
            drawPath(hull, HullDeck)
            drawPath(hull, PhosphorWhite, style = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Miter))

            // Utility beacon light & viewport bar
            drawRect(
                color = ElectronicsYellow,
                topLeft = Offset(center.x - radius * 0.28f, center.y - radius * 0.22f),
                size = Size(radius * 0.56f, radius * 0.20f)
            )
            drawCircle(SilverBright, radius * 0.14f, Offset(center.x, center.y + radius * 0.30f))
        }

        if (grabFlash) {
            drawCircle(
                color = PureWhite.copy(alpha = 0.75f),
                radius = radius * 1.35f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }

    fun DrawScope.drawSalvageDrop(
        center: Offset,
        radius: Float,
        rotationDeg: Float,
        hasElectronics: Boolean,
        hasAlienTech: Boolean,
        pulse: Float
    ) {
        val beaconColor = when {
            hasAlienTech -> AlienTechBlue
            hasElectronics -> ElectronicsYellow
            else -> ScrapMetalGray
        }
        drawCircle(
            color = beaconColor.copy(alpha = 0.22f + 0.28f * pulse),
            radius = radius * (1.25f + 0.30f * pulse),
            center = center,
            style = Stroke(width = 1.0.dp.toPx())
        )
        rotate(degrees = rotationDeg, pivot = center) {
            val shard = Path().apply {
                moveTo(center.x - radius * 0.80f, center.y - radius * 0.25f)
                lineTo(center.x + radius * 0.15f, center.y - radius * 0.78f)
                lineTo(center.x + radius * 0.85f, center.y + radius * 0.05f)
                lineTo(center.x + radius * 0.25f, center.y + radius * 0.75f)
                lineTo(center.x - radius * 0.65f, center.y + radius * 0.45f)
                close()
            }
            drawPath(shard, HullDeck)
            drawPath(shard, ScrapMetalGray, style = Stroke(width = 1.1.dp.toPx()))
            if (hasElectronics) {
                drawRect(
                    color = ElectronicsYellow,
                    topLeft = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                    size = Size(radius * 0.44f, radius * 0.44f)
                )
            }
            if (hasAlienTech) {
                drawCircle(AlienTechBlue, radius * 0.34f, center)
                drawCircle(PureWhite, radius * 0.14f, center)
            }
        }
    }

    fun DrawScope.drawEnemyCraft(
        type: EnemyType,
        center: Offset,
        radius: Float,
        angleDeg: Float,
        hitFlash: Boolean = false,
        shielded: Boolean = false,
        empStunned: Boolean = false,
        pulse: Float = 0f,
        thrusterFlicker: Float = 0.5f
    ) {
        rotate(degrees = angleDeg, pivot = center) {
            when (type) {
                EnemyType.SWARM_DRONE -> {
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x, center.y + radius * 0.28f),
                        length = radius * 0.78f,
                        halfWidth = radius * 0.18f,
                        flicker = thrusterFlicker
                    )
                    val p = Path().apply {
                        moveTo(center.x, center.y - radius * 0.95f)
                        lineTo(center.x + radius * 0.78f, center.y + radius * 0.55f)
                        lineTo(center.x, center.y + radius * 0.25f)
                        lineTo(center.x - radius * 0.78f, center.y + radius * 0.55f)
                        close()
                    }
                    drawPath(p, HullBase)
                    drawPath(p, SilverBright, style = Stroke(width = 1.3.dp.toPx()))
                    drawCircle(PureWhite, radius * 0.18f, Offset(center.x, center.y - radius * 0.15f))
                }

                EnemyType.RAMMER -> {
                    // Fierce afterburner jet behind rammer stern
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x, center.y + radius * 0.70f),
                        length = radius * 1.12f,
                        halfWidth = radius * 0.28f,
                        flicker = thrusterFlicker
                    )
                    val p = Path().apply {
                        moveTo(center.x, center.y - radius * 1.1f)
                        lineTo(center.x + radius * 0.45f, center.y - radius * 0.15f)
                        lineTo(center.x + radius * 0.92f, center.y + radius * 0.35f)
                        lineTo(center.x + radius * 0.32f, center.y + radius * 0.72f)
                        lineTo(center.x - radius * 0.32f, center.y + radius * 0.72f)
                        lineTo(center.x - radius * 0.92f, center.y + radius * 0.35f)
                        lineTo(center.x - radius * 0.45f, center.y - radius * 0.15f)
                        close()
                    }
                    drawPath(p, HullShadow)
                    drawPath(p, PureWhite, style = Stroke(width = 1.5.dp.toPx()))
                    drawLine(PureWhite, Offset(center.x, center.y - radius * 1.1f), Offset(center.x, center.y - radius * 0.25f), 2.2.dp.toPx())
                }

                EnemyType.GUNSHIP -> {
                    // Twin wing-nacelle thruster flames
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x - radius * 0.48f, center.y + radius * 0.56f),
                        length = radius * 0.85f,
                        halfWidth = radius * 0.18f,
                        flicker = thrusterFlicker
                    )
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x + radius * 0.48f, center.y + radius * 0.56f),
                        length = radius * 0.85f,
                        halfWidth = radius * 0.18f,
                        flicker = 1f - thrusterFlicker * 0.6f
                    )
                    val wing = Path().apply {
                        moveTo(center.x, center.y - radius * 0.6f)
                        lineTo(center.x + radius * 0.95f, center.y + radius * 0.15f)
                        lineTo(center.x + radius * 0.72f, center.y + radius * 0.75f)
                        lineTo(center.x + radius * 0.25f, center.y + radius * 0.48f)
                        lineTo(center.x - radius * 0.25f, center.y + radius * 0.48f)
                        lineTo(center.x - radius * 0.72f, center.y + radius * 0.75f)
                        lineTo(center.x - radius * 0.95f, center.y + radius * 0.15f)
                        close()
                    }
                    drawPath(wing, HullDeck)
                    drawPath(wing, SilverBright, style = Stroke(width = 1.4.dp.toPx()))
                    drawLine(PureWhite, Offset(center.x - radius * 0.48f, center.y - radius * 0.2f), Offset(center.x - radius * 0.48f, center.y - radius * 0.92f), 1.8.dp.toPx())
                    drawLine(PureWhite, Offset(center.x + radius * 0.48f, center.y - radius * 0.2f), Offset(center.x + radius * 0.48f, center.y - radius * 0.92f), 1.8.dp.toPx())
                    drawCircle(VoidBlack, radius * 0.24f, center)
                    drawCircle(PhosphorWhite, radius * 0.24f, center, style = Stroke(width = 1.dp.toPx()))
                }

                EnemyType.SHIELD_CARRIER -> {
                    // Triple heavy barge thruster flames
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x - radius * 0.44f, center.y + radius * 0.88f),
                        length = radius * 0.68f,
                        halfWidth = radius * 0.16f,
                        flicker = thrusterFlicker
                    )
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x, center.y + radius * 0.92f),
                        length = radius * 0.82f,
                        halfWidth = radius * 0.20f,
                        flicker = 1f - thrusterFlicker * 0.5f
                    )
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x + radius * 0.44f, center.y + radius * 0.88f),
                        length = radius * 0.68f,
                        halfWidth = radius * 0.16f,
                        flicker = thrusterFlicker
                    )
                    val barge = Path().apply {
                        moveTo(center.x - radius * 0.45f, center.y - radius * 0.9f)
                        lineTo(center.x + radius * 0.45f, center.y - radius * 0.9f)
                        lineTo(center.x + radius * 0.92f, center.y - radius * 0.35f)
                        lineTo(center.x + radius * 0.92f, center.y + radius * 0.55f)
                        lineTo(center.x + radius * 0.45f, center.y + radius * 0.92f)
                        lineTo(center.x - radius * 0.45f, center.y + radius * 0.92f)
                        lineTo(center.x - radius * 0.92f, center.y + radius * 0.55f)
                        lineTo(center.x - radius * 0.92f, center.y - radius * 0.35f)
                        close()
                    }
                    drawPath(barge, HullBase)
                    drawPath(barge, PhosphorWhite, style = Stroke(width = 1.6.dp.toPx()))
                    drawCircle(HullDeck, radius * 0.48f, center)
                    drawCircle(PureWhite, radius * 0.48f, center, style = Stroke(width = 1.2.dp.toPx()))
                    drawCircle(PureWhite, radius * 0.18f, center)
                }

                EnemyType.ALIEN_VISITOR -> {
                    // Twin alien plasma flames behind crescent wing tips
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x - radius * 0.58f, center.y + radius * 0.72f),
                        length = radius * 0.82f,
                        halfWidth = radius * 0.16f,
                        flicker = thrusterFlicker,
                        isAlien = true
                    )
                    drawThrusterFlameDown(
                        nozzle = Offset(center.x + radius * 0.58f, center.y + radius * 0.72f),
                        length = radius * 0.82f,
                        halfWidth = radius * 0.16f,
                        flicker = 1f - thrusterFlicker * 0.5f,
                        isAlien = true
                    )
                    val crescent = Path().apply {
                        moveTo(center.x, center.y - radius * 0.95f)
                        quadraticTo(center.x + radius * 1.1f, center.y - radius * 0.1f, center.x + radius * 0.78f, center.y + radius * 0.9f)
                        quadraticTo(center.x, center.y + radius * 0.25f, center.x - radius * 0.78f, center.y + radius * 0.9f)
                        quadraticTo(center.x - radius * 1.1f, center.y - radius * 0.1f, center.x, center.y - radius * 0.95f)
                        close()
                    }
                    drawPath(crescent, VoidBlack)
                    drawPath(crescent, PureWhite, style = Stroke(width = 1.8.dp.toPx()))
                    drawCircle(PureWhite, radius * 0.32f, center)
                    drawCircle(VoidBlack, radius * 0.14f, center)
                }
            }
        }

        if (hitFlash) {
            drawCircle(PureWhite.copy(alpha = 0.50f), radius * 0.95f, center)
        }
        if (shielded) {
            drawCircle(
                color = PhosphorWhite.copy(alpha = 0.6f),
                radius = radius * 1.18f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
        if (empStunned) {
            // Crackling EMP weapons-jam arcs around the ship
            val r = radius * 1.16f
            val jitter = if (pulse > 0.5f) 0.22f else -0.22f
            val bolt = Path().apply {
                moveTo(center.x - r, center.y - r * 0.3f)
                lineTo(center.x - r * 0.35f, center.y - r * (0.85f + jitter))
                lineTo(center.x + r * 0.30f, center.y - r * (0.45f - jitter))
                lineTo(center.x + r, center.y - r * 0.25f)
            }
            val bolt2 = Path().apply {
                moveTo(center.x - r * 0.85f, center.y + r * 0.45f)
                lineTo(center.x, center.y + r * (0.95f - jitter))
                lineTo(center.x + r * 0.85f, center.y + r * 0.35f)
            }
            drawPath(bolt, PureWhite.copy(alpha = 0.9f), style = Stroke(width = 1.5.dp.toPx()))
            drawPath(bolt2, SilverBright.copy(alpha = 0.8f), style = Stroke(width = 1.3.dp.toPx()))
        }
    }

    fun DrawScope.drawWreckageDebris(
        center: Offset,
        radius: Float,
        large: Boolean,
        rotationDeg: Float
    ) {
        rotate(degrees = rotationDeg, pivot = center) {
            val p = Path().apply {
                moveTo(center.x - radius * 0.85f, center.y - radius * 0.35f)
                lineTo(center.x + radius * 0.25f, center.y - radius * 0.65f)
                lineTo(center.x + radius * 0.90f, center.y - radius * 0.15f)
                lineTo(center.x + radius * 0.45f, center.y + radius * 0.55f)
                lineTo(center.x - radius * 0.55f, center.y + radius * 0.45f)
                close()
            }
            drawPath(p, HullShadow.copy(alpha = 0.75f))
            drawPath(p, SteelDim.copy(alpha = 0.7f), style = Stroke(width = 1.2.dp.toPx()))
            if (large) {
                drawLine(SteelDim.copy(alpha = 0.6f), Offset(center.x - radius * 0.3f, center.y - radius * 0.4f), Offset(center.x + radius * 0.3f, center.y + radius * 0.35f), 1.dp.toPx())
            }
        }
    }
}

@Composable
fun WeaponPreviewIcon(
    type: WeaponType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        with(ShipRenderer) {
            drawWeaponModule(
                type = type,
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.minDimension * 0.38f,
                angleDeg = 0f,
                isSelected = false,
                pulse = 0f,
                showStatusBar = false
            )
        }
    }
}

@Composable
fun EnemyPreviewIcon(
    type: EnemyType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        with(ShipRenderer) {
            drawEnemyCraft(
                type = type,
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.minDimension * 0.38f,
                angleDeg = 0f
            )
        }
    }
}

@Composable
fun EscortPreviewIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = Modifier.then(modifier)) {
        with(ShipRenderer) {
            drawEscortShip(
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.minDimension * 0.38f,
                angleDeg = 0f,
                isSelected = false
            )
        }
    }
}
