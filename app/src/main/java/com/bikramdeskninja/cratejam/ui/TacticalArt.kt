package com.bikramdeskninja.cratejam.ui

import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bikramdeskninja.cratejam.CrateColor
import com.bikramdeskninja.cratejam.CrateType
import com.bikramdeskninja.cratejam.ExplosionEffect
import com.bikramdeskninja.cratejam.FloatingTextEffect
import com.bikramdeskninja.cratejam.MuzzleFlashEffect
import com.bikramdeskninja.cratejam.ParticleKind
import com.bikramdeskninja.cratejam.ProjectileEffect
import com.bikramdeskninja.cratejam.SteamPuffEffect
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified "Sunset Foundry" matte-enamel tactical turret cannon:
 * charcoal rubber treads, brushed steel & brass barrel with recoil & incandescent heat glow,
 * riveted enamel turret dome with warm cream specular highlight, and crisp stencil ammo badge.
 */
@Composable
fun CannonTurretCanvas(
    color: CrateColor,
    ammoCount: Int,
    barrelRecoilFraction: Float = 0f,
    barrelHeat: Float = 0f,
    isActive: Boolean = true,
    showBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.60f
        val minDim = minOf(w, h)
        val alpha = if (isActive) 1f else 0.72f
        val recoilY = barrelRecoilFraction * h * 0.16f
        val inkColor = Color(0xFF141016).copy(alpha = alpha)

        // Contact shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.48f * alpha),
            topLeft = Offset(cx - minDim * 0.40f, cy - minDim * 0.24f + 5.dp.toPx()),
            size = Size(minDim * 0.80f, minDim * 0.60f)
        )

        // Twin matte charcoal rubber tank treads
        val treadW = minDim * 0.17f
        val treadH = minDim * 0.60f
        val treadTop = cy - treadH * 0.46f
        listOf(cx - minDim * 0.39f, cx + minDim * 0.39f - treadW).forEach { tx ->
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF544B58), Color(0xFF2B252E), Color(0xFF17131A)),
                    startY = treadTop,
                    endY = treadTop + treadH
                ),
                topLeft = Offset(tx, treadTop),
                size = Size(treadW, treadH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                alpha = alpha
            )
            for (i in 1..3) {
                val ny = treadTop + (treadH / 4f) * i
                drawLine(
                    color = inkColor.copy(alpha = 0.7f * alpha),
                    start = Offset(tx + 1.5.dp.toPx(), ny),
                    end = Offset(tx + treadW - 1.5.dp.toPx(), ny),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawRoundRect(
                color = inkColor,
                topLeft = Offset(tx, treadTop),
                size = Size(treadW, treadH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        // Brushed steel & brass barrel pointing straight UP
        val barrelW = minDim * 0.31f
        val barrelTop = (h * 0.04f) + recoilY
        val barrelBottom = cy + recoilY * 0.35f
        val barrelLeft = cx - barrelW * 0.5f

        if (barrelHeat > 0.05f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFA000).copy(alpha = 0.68f * barrelHeat), Color.Transparent),
                    center = Offset(cx, barrelTop + 4.dp.toPx()),
                    radius = barrelW * 1.5f
                ),
                radius = barrelW * 1.5f,
                center = Offset(cx, barrelTop + 4.dp.toPx())
            )
        }

        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF4F4652), Color(0xFFD6CEC2), Color(0xFF7D727F), Color(0xFF332D36)),
                startX = barrelLeft,
                endX = barrelLeft + barrelW
            ),
            topLeft = Offset(barrelLeft, barrelTop),
            size = Size(barrelW, (barrelBottom - barrelTop).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            alpha = alpha
        )
        // Painted team-color enamel band on barrel
        val stripeTop = barrelTop + (barrelBottom - barrelTop) * 0.28f
        drawRect(
            color = color.primary.copy(alpha = alpha),
            topLeft = Offset(barrelLeft + 1.5.dp.toPx(), stripeTop),
            size = Size(barrelW - 3.dp.toPx(), (barrelBottom - barrelTop) * 0.24f)
        )
        drawRoundRect(
            color = inkColor,
            topLeft = Offset(barrelLeft, barrelTop),
            size = Size(barrelW, (barrelBottom - barrelTop).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Brass muzzle brake collar
        val collarW = barrelW * 1.30f
        val collarH = minDim * 0.13f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF8C6214), Color(0xFFFFD873), Color(0xFF7D560F)),
                startX = cx - collarW * 0.5f,
                endX = cx + collarW * 0.5f
            ),
            topLeft = Offset(cx - collarW * 0.5f, barrelTop - 1.dp.toPx()),
            size = Size(collarW, collarH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            alpha = alpha
        )
        if (barrelHeat > 0.05f) {
            drawRoundRect(
                color = Color(0xFFFF6D00).copy(alpha = 0.65f * barrelHeat),
                topLeft = Offset(cx - collarW * 0.5f, barrelTop - 1.dp.toPx()),
                size = Size(collarW, collarH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
        drawRoundRect(
            color = inkColor,
            topLeft = Offset(cx - collarW * 0.5f, barrelTop - 1.dp.toPx()),
            size = Size(collarW, collarH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawOval(
            color = if (barrelHeat > 0.45f) Color(0xFFFF8C00) else Color(0xFF141016).copy(alpha = alpha),
            topLeft = Offset(cx - barrelW * 0.34f, barrelTop + 1.dp.toPx()),
            size = Size(barrelW * 0.68f, collarH * 0.52f)
        )

        // Heavy riveted steel turret ring base
        val baseRadius = minDim * 0.36f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF7E7480), Color(0xFF423A45), Color(0xFF211C24)),
                center = Offset(cx - baseRadius * 0.25f, cy - baseRadius * 0.28f),
                radius = baseRadius * 1.35f
            ),
            radius = baseRadius,
            center = Offset(cx, cy),
            alpha = alpha
        )
        drawCircle(
            color = inkColor,
            radius = baseRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )

        // Brass rivets around turret collar
        for (i in 0 until 6) {
            val angle = (i * 60.0) * (Math.PI / 180.0)
            val rx = cx + cos(angle).toFloat() * (baseRadius * 0.86f)
            val ry = cy + sin(angle).toFloat() * (baseRadius * 0.86f)
            drawCircle(Color(0xFFFFD166).copy(alpha = 0.72f * alpha), 1.5.dp.toPx(), Offset(rx, ry))
        }

        // Bold matte-enamel painted turret dome with warm cream specular sheen
        val domeRadius = baseRadius * 0.76f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.glow, color.primary, color.darkShade),
                center = Offset(cx - domeRadius * 0.30f, cy - domeRadius * 0.34f),
                radius = domeRadius * 1.45f
            ),
            radius = domeRadius,
            center = Offset(cx, cy),
            alpha = alpha
        )
        drawOval(
            color = Color(0xFFFFF8EC).copy(alpha = 0.42f * alpha),
            topLeft = Offset(cx - domeRadius * 0.54f, cy - domeRadius * 0.66f),
            size = Size(domeRadius * 0.52f, domeRadius * 0.28f)
        )
        drawCircle(
            color = inkColor,
            radius = domeRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Stencil-framed circular Ammo Counter Badge
        if (showBadge) {
            val badgeRadius = domeRadius * 0.78f
            drawCircle(
                color = Color(0xFF1F1A22).copy(alpha = 0.94f * alpha),
                radius = badgeRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFFFD166).copy(alpha = 0.92f * alpha),
                radius = badgeRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    this.color = android.graphics.Color.rgb(255, 248, 236)
                    textSize = (badgeRadius * 1.32f).coerceAtLeast(19f)
                    this.alpha = (255 * alpha).toInt()
                }
                val fm = paint.fontMetrics
                val baseline = cy - (fm.ascent + fm.descent) * 0.5f
                drawText(ammoCount.toString(), cx, baseline, paint)
            }
        }
    }
}

/**
 * Chunky military supply crate supporting NORMAL, ARMORED (riveted steel corner plates, cracks & HP badge),
 * and TNT (crimson hazard-striped barrel with "TNT" label & pulsing fuse spark).
 */
@Composable
fun MilitaryCrateCanvas(
    color: CrateColor,
    isExposedFront: Boolean,
    isHitFlashing: Boolean = false,
    type: CrateType = CrateType.NORMAL,
    hp: Int = 1,
    maxHp: Int = 1,
    modifier: Modifier = Modifier
) {
    if (type == CrateType.TNT) {
        TntBarrelCanvas(
            trimColor = color.primary,
            isExposedFront = isExposedFront,
            isHitFlashing = isHitFlashing,
            modifier = modifier
        )
        return
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
        val lipH = 5.5.dp.toPx()
        val faceH = (h - lipH).coerceAtLeast(10f)
        val inkColor = Color(0xFF141016)

        run {
            // Ground shadow
            drawRoundRect(
                color = if (isExposedFront) color.primary.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(1.dp.toPx(), 3.dp.toPx()),
                size = Size(w - 2.dp.toPx(), h),
                cornerRadius = corner
            )

            // Extruded 3D bottom lip
            drawRoundRect(
                color = color.darkShade,
                topLeft = Offset(0f, lipH),
                size = Size(w, faceH),
                cornerRadius = corner
            )

            // Main enamel-painted timber crate face
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(color.glow, color.primary, color.darkShade)),
                topLeft = Offset(0f, 0f),
                size = Size(w, faceH),
                cornerRadius = corner
            )

            // Heavy beveled timber border frame & diagonal X slats
            val pad = 4.5.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.16f),
                topLeft = Offset(pad, pad),
                size = Size((w - pad * 2).coerceAtLeast(4f), (faceH - pad * 2).coerceAtLeast(4f)),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawLine(Color.Black.copy(alpha = 0.22f), Offset(pad + 2f, pad + 2f), Offset(w - pad - 2f, faceH - pad - 2f), 3.4.dp.toPx(), StrokeCap.Round)
            drawLine(Color.Black.copy(alpha = 0.22f), Offset(w - pad - 2f, pad + 2f), Offset(pad + 2f, faceH - pad - 2f), 3.4.dp.toPx(), StrokeCap.Round)
            drawLine(Color(0xFFFFF8EC).copy(alpha = 0.32f), Offset(pad + 2f, 2.5.dp.toPx()), Offset(w - pad - 2f, 2.5.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)

            // Center stenciled emblem band
            val bandH = (faceH - pad * 2) * 0.36f
            drawRect(
                color = Color(0xFF141016).copy(alpha = 0.20f),
                topLeft = Offset(pad, (faceH - bandH) * 0.5f),
                size = Size((w - pad * 2).coerceAtLeast(4f), bandH)
            )
            drawCrateEmblem(
                color = color,
                center = Offset(w * 0.5f, faceH * 0.50f),
                radius = minOf(w, faceH) * 0.25f
            )

            if (type == CrateType.ARMORED) {
                drawArmoredPlateOverlay(w = w, faceH = faceH, hp = hp, maxHp = maxHp)
            } else {
                // Standard brass corner bolts
                val rOff = 4.5.dp.toPx()
                listOf(
                    Offset(rOff, rOff),
                    Offset(w - rOff, rOff),
                    Offset(rOff, faceH - rOff),
                    Offset(w - rOff, faceH - rOff)
                ).forEach { pos ->
                    drawCircle(Color(0xFF1A141C), 2.1.dp.toPx(), pos)
                    drawCircle(Color(0xFFFFD166), 1.1.dp.toPx(), Offset(pos.x - 0.3f, pos.y - 0.3f))
                }
            }

            // Bold crisp ink outline (warm ivory rim on exposed target row!)
            drawRoundRect(
                color = if (isExposedFront) Color(0xFFFFF8EC) else inkColor,
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(w - 2.dp.toPx(), faceH - 2.dp.toPx()),
                cornerRadius = corner,
                style = Stroke(width = if (isExposedFront) 2.2.dp.toPx() else 1.8.dp.toPx())
            )
        }

        if (isHitFlashing) {
            drawRoundRect(
                color = Color(0xFFFFF6DB).copy(alpha = 0.96f),
                topLeft = Offset(0f, 0f),
                size = Size(w, faceH),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawArmoredPlateOverlay(
    w: Float,
    faceH: Float,
    hp: Int,
    maxHp: Int
) {
    val plateColor = Color(0xFF3A3640)
    val plateHighlight = Color(0xFF8C8794)
    val rivetColor = Color(0xFFD6CFC2)
    val pSize = minOf(w, faceH) * 0.28f

    // Riveted dark-steel corner plates
    val corners = listOf(
        Path().apply {
            moveTo(0f, 0f); lineTo(pSize, 0f); lineTo(0f, pSize); close()
        },
        Path().apply {
            moveTo(w, 0f); lineTo(w - pSize, 0f); lineTo(w, pSize); close()
        },
        Path().apply {
            moveTo(0f, faceH); lineTo(pSize, faceH); lineTo(0f, faceH - pSize); close()
        },
        Path().apply {
            moveTo(w, faceH); lineTo(w - pSize, faceH); lineTo(w, faceH - pSize); close()
        }
    )
    corners.forEach { p ->
        drawPath(p, plateColor)
        drawPath(p, plateHighlight.copy(alpha = 0.55f), style = Stroke(1.2.dp.toPx()))
    }

    // Steel rivets on each plate
    val rOff = 4.2.dp.toPx()
    listOf(
        Offset(rOff, rOff),
        Offset(w - rOff, rOff),
        Offset(rOff, faceH - rOff),
        Offset(w - rOff, faceH - rOff)
    ).forEach { pos ->
        drawCircle(Color(0xFF16131A), 2.3.dp.toPx(), pos)
        drawCircle(rivetColor, 1.2.dp.toPx(), Offset(pos.x - 0.3f, pos.y - 0.3f))
    }

    // Cracks appear after the first hit!
    if (hp < maxHp) {
        val crackDark = Color(0xFF141016)
        val crackLight = Color(0xFFFFF8EC).copy(alpha = 0.5f)
        val cPath = Path().apply {
            moveTo(w * 0.22f, faceH * 0.14f)
            lineTo(w * 0.40f, faceH * 0.42f)
            lineTo(w * 0.32f, faceH * 0.62f)
            lineTo(w * 0.52f, faceH * 0.86f)
        }
        drawPath(cPath, crackDark, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(cPath, crackLight, style = Stroke(1.0.dp.toPx(), cap = StrokeCap.Round))

        if (hp == 1) {
            val cPath2 = Path().apply {
                moveTo(w * 0.78f, faceH * 0.16f)
                lineTo(w * 0.58f, faceH * 0.44f)
                lineTo(w * 0.70f, faceH * 0.74f)
            }
            drawPath(cPath2, crackDark, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
        }
    }

    // Small crisp HP badge pill in bottom-right
    val badgeR = minOf(w, faceH) * 0.19f
    val bx = w - badgeR - 3.dp.toPx()
    val by = faceH - badgeR - 2.5.dp.toPx()
    drawCircle(Color(0xFF1E1A24), badgeR, Offset(bx, by))
    drawCircle(
        color = if (hp == 1) Color(0xFFFFB703) else Color(0xFFD6CFC2),
        radius = badgeR,
        center = Offset(bx, by),
        style = Stroke(1.4.dp.toPx())
    )
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.color = android.graphics.Color.rgb(255, 248, 236)
            textSize = (badgeR * 1.45f).coerceAtLeast(14f)
        }
        val fm = paint.fontMetrics
        drawText(hp.toString(), bx, by - (fm.ascent + fm.descent) * 0.5f, paint)
    }
}

@Composable
private fun TntBarrelCanvas(
    trimColor: Color,
    isExposedFront: Boolean,
    isHitFlashing: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tnt_fuse")
    val sparkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fuse_spark"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        val lipH = 5.5.dp.toPx()
        val faceH = (h - lipH).coerceAtLeast(10f)
        drawTntBarrel(
            w = w,
            h = h,
            faceH = faceH,
            lipH = lipH,
            trimColor = trimColor,
            isExposedFront = isExposedFront,
            sparkPhase = sparkPhase
        )
        if (isHitFlashing) {
            drawRoundRect(
                color = Color(0xFFFFF6DB).copy(alpha = 0.96f),
                topLeft = Offset(0f, 0f),
                size = Size(w, faceH),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawTntBarrel(
    w: Float,
    h: Float,
    faceH: Float,
    lipH: Float,
    trimColor: Color,
    isExposedFront: Boolean,
    sparkPhase: Float
) {
    val barrelLeft = w * 0.08f
    val barrelW = w * 0.84f
    val topY = 3.dp.toPx()
    val bodyH = (faceH - topY).coerceAtLeast(10f)
    val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    val inkColor = Color(0xFF141016)

    // Shadow
    drawRoundRect(
        color = if (isExposedFront) TacticalColors.HazardGold.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(barrelLeft, topY + lipH),
        size = Size(barrelW, bodyH),
        cornerRadius = corner
    )

    // Crimson barrel body
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF8C141E), Color(0xFFE63946), Color(0xFFFF6B6B), Color(0xFFC1121F), Color(0xFF6B0C14)),
            startX = barrelLeft,
            endX = barrelLeft + barrelW
        ),
        topLeft = Offset(barrelLeft, topY),
        size = Size(barrelW, bodyH),
        cornerRadius = corner
    )

    // Top & bottom color-coded matching steel barrel hoops so players instantly know what cannon detonates it!
    val hoopH = 5.dp.toPx()
    drawRect(trimColor, Offset(barrelLeft, topY + 2.dp.toPx()), Size(barrelW, hoopH))
    drawRect(trimColor, Offset(barrelLeft, topY + bodyH - hoopH - 2.dp.toPx()), Size(barrelW, hoopH))

    // Bold black-and-amber hazard band across middle
    val bandTop = topY + bodyH * 0.27f
    val bandH = bodyH * 0.46f
    drawRect(Color(0xFF1E1719), Offset(barrelLeft, bandTop), Size(barrelW, bandH))
    // Diagonal caution edge strips
    drawRect(TacticalColors.HazardGold, Offset(barrelLeft, bandTop), Size(barrelW, 2.5.dp.toPx()))
    drawRect(TacticalColors.HazardGold, Offset(barrelLeft, bandTop + bandH - 2.5.dp.toPx()), Size(barrelW, 2.5.dp.toPx()))

    // Crisp stenciled "TNT" text
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.color = android.graphics.Color.rgb(255, 209, 92)
            textSize = (bandH * 0.78f).coerceAtLeast(16f)
        }
        val fm = paint.fontMetrics
        drawText("TNT", w * 0.5f, bandTop + bandH * 0.5f - (fm.ascent + fm.descent) * 0.5f, paint)
    }

    // Barrel outline
    drawRoundRect(
        color = if (isExposedFront) TacticalColors.HazardGold else inkColor,
        topLeft = Offset(barrelLeft, topY),
        size = Size(barrelW, bodyH),
        cornerRadius = corner,
        style = Stroke(width = if (isExposedFront) 2.2.dp.toPx() else 1.8.dp.toPx())
    )

    // Short fuse cord + pulsing spark star at top center
    val fuseBase = Offset(w * 0.5f, topY + 1.dp.toPx())
    val sparkCenter = Offset(w * 0.5f + 4.dp.toPx(), topY - 3.dp.toPx())
    drawLine(Color(0xFF3E2D24), fuseBase, sparkCenter, 2.2.dp.toPx(), StrokeCap.Round)

    val outerR = (3.8f + sparkPhase * 3.0f).dp.toPx()
    drawCircle(Color(0xFFFF6D00).copy(alpha = 0.75f + 0.25f * sparkPhase), outerR, sparkCenter)
    drawCircle(Color(0xFFFFE066), outerR * 0.55f, sparkCenter)
    drawCircle(Color.White, outerR * 0.28f, sparkCenter)
}

/**
 * Heavy Armored Boss Mega-Crate spanning 2-3 grid columns at the back/center of the conveyor
 * with riveted steel armor plates, hazard stripes, damage cracks, exposed glow, and large HP bar.
 */
@Composable
fun BossMegaCrateCanvas(
    hp: Int,
    maxHp: Int,
    isExposed: Boolean,
    isHitFlashing: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFraction = if (maxHp > 0) (hp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f) else 0f
    val pulse = rememberInfiniteTransition(label = "boss_pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "boss_glow"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        val lipH = 6.dp.toPx()
        val faceH = (h - lipH).coerceAtLeast(18f)

        // Outer menacing amber/crimson glow when exposed for free fire!
        if (isExposed) {
            drawRoundRect(
                color = TacticalColors.HazardGold.copy(alpha = 0.34f * glowAlpha),
                topLeft = Offset(-3.dp.toPx(), -3.dp.toPx()),
                size = Size(w + 6.dp.toPx(), h + 6.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
        }

        // Bottom 3D armor lip
        drawRoundRect(
            color = Color(0xFF1A141C),
            topLeft = Offset(0f, lipH),
            size = Size(w, faceH),
            cornerRadius = corner
        )

        // Heavy gunmetal armored hull
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF5A4E5E), Color(0xFF362E3B), Color(0xFF211B24))
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, faceH),
            cornerRadius = corner
        )

        // Industrial crimson & gold hazard header bar
        val stripeH = 8.dp.toPx()
        drawRect(Color(0xFF241418), Offset(4.dp.toPx(), 4.dp.toPx()), Size(w - 8.dp.toPx(), stripeH))
        var sx = 4.dp.toPx()
        while (sx < w - 10.dp.toPx()) {
            drawLine(
                color = TacticalColors.HazardGold,
                start = Offset(sx, 4.dp.toPx() + stripeH),
                end = Offset(sx + 6.dp.toPx(), 4.dp.toPx()),
                strokeWidth = 4.dp.toPx()
            )
            sx += 13.dp.toPx()
        }

        // Rivets across armor perimeter
        val rOff = 7.dp.toPx()
        listOf(
            Offset(rOff, faceH - rOff),
            Offset(w * 0.25f, faceH - rOff),
            Offset(w * 0.75f, faceH - rOff),
            Offset(w - rOff, faceH - rOff),
            Offset(rOff, faceH * 0.5f),
            Offset(w - rOff, faceH * 0.5f)
        ).forEach { pos ->
            drawCircle(Color(0xFF141016), 3.dp.toPx(), pos)
            drawCircle(Color(0xFFD6CFC2), 1.5.dp.toPx(), Offset(pos.x - 0.4f, pos.y - 0.4f))
        }

        // Progressive glowing magma cracks as HP drops
        if (hpFraction < 0.75f) {
            val c1 = Path().apply {
                moveTo(w * 0.18f, faceH * 0.35f)
                lineTo(w * 0.30f, faceH * 0.62f)
                lineTo(w * 0.24f, faceH * 0.85f)
            }
            drawPath(c1, Color(0xFFFF8F00).copy(alpha = 0.75f), style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round))
        }
        if (hpFraction < 0.45f) {
            val c2 = Path().apply {
                moveTo(w * 0.82f, faceH * 0.32f)
                lineTo(w * 0.68f, faceH * 0.58f)
                lineTo(w * 0.76f, faceH * 0.88f)
            }
            drawPath(c2, Color(0xFFF03A47).copy(alpha = 0.85f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }

        // Center BOSS label & large bold HP bar
        val labelY = faceH * 0.42f
        drawContext.canvas.nativeCanvas.apply {
            val paint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                this.color = if (isExposed) {
                    android.graphics.Color.rgb(255, 209, 92)
                } else {
                    android.graphics.Color.rgb(255, 248, 236)
                }
                textSize = 13.dp.toPx()
            }
            val title = if (isExposed) "BOSS — FIRE!" else "MEGA BOSS"
            drawText(title, w * 0.5f, labelY, paint)
        }

        val barW = w * 0.82f
        val barH = 12.dp.toPx()
        val barLeft = (w - barW) * 0.5f
        val barTop = faceH * 0.54f
        val barCorner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

        drawRoundRect(Color(0xFF141016), Offset(barLeft, barTop), Size(barW, barH), barCorner)
        if (hpFraction > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFF03A47), Color(0xFFFB8500), Color(0xFFFFB703))
                ),
                topLeft = Offset(barLeft + 1.5.dp.toPx(), barTop + 1.5.dp.toPx()),
                size = Size(((barW - 3.dp.toPx()) * hpFraction).coerceAtLeast(4f), barH - 3.dp.toPx()),
                cornerRadius = barCorner
            )
        }
        drawRoundRect(
            color = TacticalColors.BrassBorder,
            topLeft = Offset(barLeft, barTop),
            size = Size(barW, barH),
            cornerRadius = barCorner,
            style = Stroke(1.4.dp.toPx())
        )

        drawContext.canvas.nativeCanvas.apply {
            val hpPaint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                this.color = android.graphics.Color.rgb(255, 248, 236)
                textSize = 9.5.dp.toPx()
            }
            val fm = hpPaint.fontMetrics
            drawText("$hp / $maxHp HP", w * 0.5f, barTop + barH * 0.5f - (fm.ascent + fm.descent) * 0.5f, hpPaint)
        }

        // Bold border
        drawRoundRect(
            color = if (isExposed) TacticalColors.HazardGold else TacticalColors.BrassBorder,
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(w - 2.dp.toPx(), faceH - 2.dp.toPx()),
            cornerRadius = corner,
            style = Stroke(width = if (isExposed) 2.6.dp.toPx() else 2.dp.toPx())
        )

        if (isHitFlashing) {
            drawRoundRect(
                color = Color(0xFFFFF6DB).copy(alpha = 0.88f),
                topLeft = Offset(0f, 0f),
                size = Size(w, faceH),
                cornerRadius = corner
            )
        }
    }
}

private fun DrawScope.drawCrateEmblem(color: CrateColor, center: Offset, radius: Float) {
    val tint = Color(0xFFFFF8EC).copy(alpha = 0.96f)
    when (color) {
        CrateColor.CRIMSON -> {
            drawCircle(tint, radius * 0.80f, center, style = Stroke(2.4.dp.toPx()))
            drawLine(tint, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 2.2.dp.toPx(), StrokeCap.Round)
            drawLine(tint, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 2.2.dp.toPx(), StrokeCap.Round)
        }
        CrateColor.ELECTRIC -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius * 0.85f, center.y)
                lineTo(center.x, center.y + radius)
                lineTo(center.x - radius * 0.85f, center.y)
                close()
            }
            drawPath(path, tint)
        }
        CrateColor.TACTICAL -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius * 0.88f, center.y - radius * 0.35f)
                lineTo(center.x + radius * 0.65f, center.y + radius * 0.55f)
                lineTo(center.x, center.y + radius)
                lineTo(center.x - radius * 0.65f, center.y + radius * 0.55f)
                lineTo(center.x - radius * 0.88f, center.y - radius * 0.35f)
                close()
            }
            drawPath(path, tint, style = Stroke(2.5.dp.toPx()))
        }
        CrateColor.HAZARD -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius)
                lineTo(center.x + radius, center.y + radius * 0.78f)
                lineTo(center.x - radius, center.y + radius * 0.78f)
                close()
            }
            drawPath(path, tint)
        }
        CrateColor.PLASMA -> {
            drawCircle(tint, radius * 0.80f, center, style = Stroke(2.5.dp.toPx()))
            drawCircle(tint, radius * 0.38f, center)
        }
    }
}

@Composable
fun SteelFiringPadCanvas(
    accentColor: Color,
    isTargetLocked: Boolean,
    pulseAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padCorner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3E3745), Color(0xFF231F28))),
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = padCorner
        )

        if (isTargetLocked) {
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB703).copy(alpha = 0.32f * pulseAlpha), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h),
                cornerRadius = padCorner
            )
        }

        val ringRadius = minOf(w, h) * 0.33f
        drawCircle(
            color = if (isTargetLocked) accentColor.copy(alpha = 0.88f * pulseAlpha) else Color(0xFF8C8091).copy(alpha = 0.42f),
            radius = ringRadius,
            center = Offset(w * 0.5f, h * 0.55f),
            style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
        )

        val bLen = 9.dp.toPx()
        val inset = 4.dp.toPx()
        val bColor = if (isTargetLocked) Color(0xFFFFB703) else Color(0xFF7D7082)
        val bStroke = if (isTargetLocked) 2.4.dp.toPx() else 1.5.dp.toPx()
        drawLine(bColor, Offset(inset, inset), Offset(inset + bLen, inset), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(inset, inset), Offset(inset, inset + bLen), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(w - inset, inset), Offset(w - inset - bLen, inset), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(w - inset, inset), Offset(w - inset, inset + bLen), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(inset, h - inset), Offset(inset + bLen, h - inset), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(inset, h - inset), Offset(inset, h - inset - bLen), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(w - inset, h - inset), Offset(w - inset - bLen, h - inset), bStroke, StrokeCap.Round)
        drawLine(bColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - bLen), bStroke, StrokeCap.Round)
    }
}

@Composable
fun PadlockedGrateCanvas(pulseAlpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF42300A), Color(0xFF211705))),
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = corner
        )

        val barSpacing = 12.dp.toPx()
        val barColor = TacticalColors.HazardGold.copy(alpha = 0.24f)
        var x = -h
        while (x < w + h) {
            drawLine(barColor, Offset(x, 0f), Offset(x + h * 0.6f, h), strokeWidth = 3.5.dp.toPx())
            x += barSpacing
        }

        drawRoundRect(
            color = TacticalColors.HazardGold.copy(alpha = pulseAlpha),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
            cornerRadius = corner,
            style = Stroke(width = 2.2.dp.toPx())
        )
    }
}

/**
 * Cohesive Sunset Foundry VFX Canvas with support for mega TNT shockwaves,
 * Boss row explosions, gold coin shower particles, and bold combat callouts.
 */
@Composable
fun CombatVfxCanvas(
    muzzleFlashes: List<MuzzleFlashEffect>,
    projectiles: List<ProjectileEffect>,
    explosions: List<ExplosionEffect>,
    steamPuffs: List<SteamPuffEffect>,
    floatingTexts: List<FloatingTextEffect>,
    dockSlotCount: Int,
    fieldWidth: Dp,
    conveyorHeight: Dp,
    dockStartY: Dp,
    dockHeight: Dp,
    modifier: Modifier = Modifier
) {
    val hasAnyEffect = muzzleFlashes.isNotEmpty() ||
        projectiles.isNotEmpty() ||
        explosions.isNotEmpty() ||
        steamPuffs.isNotEmpty() ||
        floatingTexts.isNotEmpty()

    var frameTimeMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    LaunchedEffect(hasAnyEffect) {
        while (hasAnyEffect) {
            withFrameNanos { frameTimeMs = SystemClock.uptimeMillis() }
        }
    }

    if (!hasAnyEffect) return

    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val strokePaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = 9f
            color = android.graphics.Color.rgb(20, 16, 22)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = fieldWidth.toPx()
        val convH = conveyorHeight.toPx()
        val dockY = dockStartY.toPx()
        val dockH = dockHeight.toPx()
        val barrelTipY = dockY + dockH * 0.14f
        val targetCrateY = convH - 30.dp.toPx()
        val bossCrateY = convH * 0.24f

        // 1. Incandescent powder muzzle blasts + curling smoke ring
        muzzleFlashes.forEach { flash ->
            val p = ((frameTimeMs - flash.createdAtMs).toFloat() / flash.durationMs).coerceIn(0f, 1f)
            val alpha = 1f - p
            val cx = (flash.slotIndex + 0.5f) / dockSlotCount.toFloat() * w
            val outerR = (11f + p * 23f).dp.toPx()

            drawCircle(Color(0xFFFF6F00).copy(alpha = 0.78f * alpha), radius = outerR, center = Offset(cx, barrelTipY))
            for (i in 0 until 8) {
                val angle = (i * 45.0) * (Math.PI / 180.0)
                val len = if (i % 2 == 0) outerR * 1.5f else outerR * 0.9f
                drawLine(
                    color = Color(0xFFFFE082).copy(alpha = alpha),
                    start = Offset(cx, barrelTipY),
                    end = Offset(cx + cos(angle).toFloat() * len, barrelTipY + sin(angle).toFloat() * len),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(Color(0xFFFFF8EC).copy(alpha = alpha), radius = outerR * 0.45f, center = Offset(cx, barrelTipY))
            drawCircle(
                color = Color(0xFFDCD3C8).copy(alpha = 0.50f * alpha),
                radius = (5f + p * 20f).dp.toPx(),
                center = Offset(cx, barrelTipY - p * 18.dp.toPx()),
                style = Stroke(width = (3.2f * alpha + 0.8f).dp.toPx())
            )
        }

        // 2. Physical brass-gold armor-piercing tracer shells with ember tails
        projectiles.forEach { proj ->
            val t = ((frameTimeMs - proj.createdAtMs).toFloat() / proj.durationMs).coerceIn(0f, 1f)
            val startX = (proj.fromSlotIndex + 0.5f) / dockSlotCount.toFloat() * w
            val endX = (proj.toColumnIndex + 0.5f) / proj.totalColumns.coerceAtLeast(1).toFloat() * w

            val headX = startX + (endX - startX) * t
            val headY = barrelTipY + (targetCrateY - barrelTipY) * t
            val tailT = (t - 0.40f).coerceAtLeast(0f)
            val tailX = startX + (endX - startX) * tailT
            val tailY = barrelTipY + (targetCrateY - barrelTipY) * tailT

            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFF8F00).copy(alpha = 0.85f)),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY)
                ),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY),
                strokeWidth = 9.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFFF8E1)),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY)
                ),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY),
                strokeWidth = 3.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            for (s in 1..3) {
                val st = (t - s * 0.1f).coerceAtLeast(0f)
                val sx = startX + (endX - startX) * st + ((s % 2) * 2 - 1) * 3.dp.toPx() * (1f - t)
                val sy = barrelTipY + (targetCrateY - barrelTipY) * st
                drawCircle(Color(0xFFFFCA28).copy(alpha = 1f - s * 0.25f), (2.4f - s * 0.35f).dp.toPx(), Offset(sx, sy))
            }
            drawCircle(Color(0xFFFFD54F), 5.dp.toPx(), Offset(headX, headY))
            drawCircle(Color(0xFFFFF8EC), 2.8.dp.toPx(), Offset(headX, headY))
        }

        // 3. Crate shatter bursts, huge TNT shockwaves, and gold coin showers
        explosions.forEach { exp ->
            val p = ((frameTimeMs - exp.createdAtMs).toFloat() / exp.durationMs).coerceIn(0f, 1f)
            val alpha = (1f - p).coerceIn(0f, 1f)
            val cx = (exp.columnIndex + 0.5f) / exp.totalColumns.coerceAtLeast(1).toFloat() * w
            val cy = if (exp.isBossRow) bossCrateY else targetCrateY

            val glowBase = if (exp.isMegaBlast) 115f else 58f
            val glowGrow = if (exp.isMegaBlast) 95f else 34f
            if (p < 0.62f) {
                val gAlpha = 1f - (p / 0.62f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFB703).copy(alpha = 0.72f * gAlpha), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = (glowBase + p * glowGrow).dp.toPx()
                    ),
                    radius = (glowBase + p * glowGrow).dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            if (exp.isMegaBlast) {
                drawCircle(
                    color = Color(0xFFFFB703).copy(alpha = 0.85f * alpha),
                    radius = (18f + p * 145f).dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = (10f * alpha + 1.5f).dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFFFF8EC).copy(alpha = 0.70f * alpha),
                    radius = (10f + p * 110f).dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = (4.5f * alpha + 1f).dp.toPx())
                )
            } else {
                drawCircle(
                    color = Color(0xFFFFF3D6).copy(alpha = 0.52f * alpha),
                    radius = (11f + p * 50f).dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = (5.5f * alpha + 1f).dp.toPx())
                )
            }

            val gravityPx = 290f * density
            exp.particles.forEach { part ->
                val dist = part.speedPx * p * density * 0.90f
                val px = cx + cos(part.angleRad) * dist
                val py = cy + sin(part.angleRad) * dist +
                    if (part.kind == ParticleKind.SMOKE) -p * 24.dp.toPx() else 0.5f * gravityPx * p * p
                val sz = part.sizeDp.dp.toPx()

                when (part.kind) {
                    ParticleKind.SPARK -> drawCircle(part.color.copy(alpha = alpha), sz * (0.4f + 0.6f * alpha), Offset(px, py))
                    ParticleKind.SPLINTER -> rotate(degrees = part.rotationSpeed * p, pivot = Offset(px, py)) {
                        drawRect(part.color.copy(alpha = alpha), Offset(px - sz * 0.65f, py - sz * 0.35f), Size(sz * 1.3f, sz * 0.7f))
                    }
                    ParticleKind.SMOKE -> drawCircle(part.color.copy(alpha = 0.44f * alpha), sz * (0.7f + p * 1.2f), Offset(px, py))
                    ParticleKind.COIN -> {
                        val spinW = (0.35f + 0.65f * kotlin.math.abs(cos(part.rotationSpeed * p * 0.03f))) * sz
                        drawOval(
                            color = part.color.copy(alpha = alpha),
                            topLeft = Offset(px - spinW, py - sz),
                            size = Size(spinW * 2f, sz * 2f)
                        )
                        drawOval(
                            color = Color(0xFFFFF8EC).copy(alpha = 0.75f * alpha),
                            topLeft = Offset(px - spinW * 0.5f, py - sz * 0.55f),
                            size = Size(spinW, sz * 0.6f)
                        )
                    }
                }
            }
        }

        // 4. Pneumatic steam puffs when cannon empties
        steamPuffs.forEach { puff ->
            val p = ((frameTimeMs - puff.createdAtMs).toFloat() / puff.durationMs).coerceIn(0f, 1f)
            val alpha = (1f - p).coerceIn(0f, 1f)
            val cx = (puff.slotIndex + 0.5f) / dockSlotCount.toFloat() * w
            val cy = dockY + dockH * 0.5f
            for (i in -1..1) {
                drawCircle(
                    color = Color(0xFFEAE2D6).copy(alpha = 0.52f * alpha),
                    radius = (8f + p * 21f).dp.toPx(),
                    center = Offset(cx + i * (10f + p * 12f).dp.toPx(), cy - p * 24.dp.toPx())
                )
            }
        }

        // 5. Stenciled scale-pop combat callouts
        floatingTexts.forEach { ft ->
            val p = ((frameTimeMs - ft.createdAtMs).toFloat() / ft.durationMs).coerceIn(0f, 1f)
            val alpha = if (p < 0.68f) 1f else (1f - (p - 0.68f) / 0.32f).coerceIn(0f, 1f)
            val cx = ((ft.columnIndex + 0.5f) / ft.totalColumns.coerceAtLeast(1).toFloat() * w)
                .coerceIn(76.dp.toPx(), w - 76.dp.toPx())
            val cy = targetCrateY - (if (ft.isBig) 42.dp.toPx() else 12.dp.toPx()) - p * 64.dp.toPx()
            val scale = when {
                p < 0.14f -> 0.55f + (p / 0.14f) * 0.85f
                p < 0.28f -> 1.40f - ((p - 0.14f) / 0.14f) * 0.28f
                else -> 1.12f - p * 0.08f
            }

            drawContext.canvas.nativeCanvas.apply {
                val baseSize = if (ft.isBig) 26.dp.toPx() else 18.dp.toPx()
                val sizePx = baseSize * scale
                strokePaint.textSize = sizePx
                strokePaint.alpha = (alpha * 255).toInt()
                textPaint.textSize = sizePx
                textPaint.color = ft.color.toArgb()
                textPaint.alpha = (alpha * 255).toInt()
                drawText(ft.text, cx, cy, strokePaint)
                drawText(ft.text, cx, cy, textPaint)
            }
        }
    }
}

@Composable
fun TutorialIllustrationCard1(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3B303A), Color(0xFF1F1B22))),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawLine(
            color = TacticalColors.HazardGold.copy(alpha = 0.9f),
            start = Offset(w * 0.5f, h * 0.58f),
            end = Offset(w * 0.5f, h * 0.30f),
            strokeWidth = 3.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
        val arrow = Path().apply {
            moveTo(w * 0.5f, h * 0.24f)
            lineTo(w * 0.43f, h * 0.36f)
            lineTo(w * 0.57f, h * 0.36f)
            close()
        }
        drawPath(arrow, TacticalColors.HazardGold)
    }
}

@Composable
fun TutorialIllustrationCard2(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3B303A), Color(0xFF1F1B22))),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawLine(Color(0xFFFF8F00), Offset(w * 0.5f, h * 0.62f), Offset(w * 0.5f, h * 0.20f), 7.dp.toPx(), StrokeCap.Round)
        drawLine(Color(0xFFFFF8E1), Offset(w * 0.5f, h * 0.56f), Offset(w * 0.5f, h * 0.20f), 2.8.dp.toPx(), StrokeCap.Round)
        val cx = w * 0.5f
        val cy = h * 0.20f
        for (i in 0 until 8) {
            val a = i * 45.0 * Math.PI / 180.0
            drawLine(
                color = TacticalColors.HazardGold,
                start = Offset(cx, cy),
                end = Offset(cx + cos(a).toFloat() * 18.dp.toPx(), cy + sin(a).toFloat() * 18.dp.toPx()),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
