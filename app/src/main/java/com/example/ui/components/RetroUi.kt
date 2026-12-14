package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelMid
import com.example.ui.theme.PhosphorWhite
import com.example.ui.theme.SilverBright
import com.example.ui.theme.SteelDim
import com.example.ui.theme.SteelMid
import com.example.ui.theme.VoidBlack
import kotlin.random.Random

@Composable
fun RetroFrame(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PanelDark,
    borderColor: Color = SteelMid,
    accentCorners: Boolean = true,
    cornerColor: Color = PhosphorWhite,
    contentPadding: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(backgroundColor)
            .border(1.dp, borderColor)
            .drawBehind {
                if (accentCorners) {
                    val bracketLen = 6.dp.toPx().coerceAtMost(size.minDimension * 0.25f)
                    val stroke = 2.dp.toPx()
                    drawLine(cornerColor, Offset(0f, 0f), Offset(bracketLen, 0f), stroke)
                    drawLine(cornerColor, Offset(0f, 0f), Offset(0f, bracketLen), stroke)
                    drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width - bracketLen, 0f), stroke)
                    drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width, bracketLen), stroke)
                    drawLine(cornerColor, Offset(0f, size.height), Offset(bracketLen, size.height), stroke)
                    drawLine(cornerColor, Offset(0f, size.height), Offset(0f, size.height - bracketLen), stroke)
                    drawLine(cornerColor, Offset(size.width, size.height), Offset(size.width - bracketLen, size.height), stroke)
                    drawLine(cornerColor, Offset(size.width, size.height), Offset(size.width, size.height - bracketLen), stroke)
                }
            }
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun RetroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    contentPaddingHorizontal: Dp = 10.dp,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val bgColor = when {
        !enabled -> PanelDark
        primary -> PhosphorWhite
        else -> PanelMid
    }
    val fgColor = when {
        !enabled -> SteelDim
        primary -> VoidBlack
        else -> PhosphorWhite
    }
    val borderColor = when {
        !enabled -> SteelDim
        primary -> PhosphorWhite
        else -> SilverBright
    }

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .background(bgColor)
            .border(1.5.dp, borderColor)
            .drawBehind {
                if (enabled && !primary) {
                    drawRect(
                        color = VoidBlack.copy(alpha = 0.55f),
                        topLeft = Offset(0f, size.height - 2.dp.toPx()),
                        size = Size(size.width, 2.dp.toPx())
                    )
                    drawRect(
                        color = PanelElevated,
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, 1.dp.toPx())
                    )
                }
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = contentPaddingHorizontal, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingContent != null) {
            leadingContent()
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SegmentedPixelBar(
    value: Int,
    maxValue: Int,
    modifier: Modifier = Modifier,
    segmentHeight: Dp = 8.dp,
    filledColor: Color = PhosphorWhite,
    emptyColor: Color = PanelElevated
) {
    val safeMax = maxValue.coerceAtLeast(1)
    val clamped = value.coerceIn(0, safeMax)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until safeMax) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(segmentHeight)
                    .background(if (i < clamped) filledColor else emptyColor)
            )
        }
    }
}

@Composable
fun PixelSprite(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(modifier = modifier.size(size)) {
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
            filterQuality = FilterQuality.None
        )
    }
}

@Composable
fun ScanlineOverlay(modifier: Modifier = Modifier, alpha: Float = 0.06f) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = 3.dp.toPx().coerceAtLeast(3f)
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = VoidBlack.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }
    }
}

@Composable
fun CrtStaticOverlay(modifier: Modifier = Modifier, intensity: Float = 0.25f) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val px = 3.dp.toPx()
        val count = (48 * intensity).toInt().coerceAtLeast(8)
        for (i in 0 until count) {
            val rx = Random.nextFloat() * size.width
            val ry = Random.nextFloat() * size.height
            val w = px * (1 + Random.nextInt(5))
            drawRect(
                color = if (i % 2 == 0) PhosphorWhite.copy(alpha = 0.22f) else SteelDim.copy(alpha = 0.35f),
                topLeft = Offset(rx, ry),
                size = Size(w, px)
            )
        }
    }
}

@Composable
fun DsHingeDivider(
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(VoidBlack)
            .border(1.dp, SteelDim)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        DitherStrip(modifier = Modifier.weight(1f))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SteelMid,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        DitherStrip(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DitherStrip(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(6.dp)) {
        val px = 2.dp.toPx()
        var x = 0f
        var toggle = false
        while (x < size.width - px) {
            val y = if (toggle) 0f else px
            drawRect(
                color = SteelDim,
                topLeft = Offset(x, y),
                size = Size(px, px)
            )
            x += px * 2f
            toggle = !toggle
        }
    }
}

@Composable
fun RetroBadge(
    text: String,
    inverted: Boolean = false,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val bg = when {
        inverted && accentColor != null -> accentColor
        inverted -> PhosphorWhite
        else -> PanelElevated
    }
    val border = when {
        accentColor != null -> accentColor
        inverted -> PhosphorWhite
        else -> SteelMid
    }
    val fg = when {
        inverted -> VoidBlack
        accentColor != null -> accentColor
        else -> SilverBright
    }
    Box(
        modifier = modifier
            .background(bg)
            .border(1.dp, border)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun SalvageCurrencyStrip(
    metal: Int,
    electronics: Int,
    alienTech: Int,
    modifier: Modifier = Modifier,
    title: String = "YOUR INVENTORY"
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PanelDark)
            .border(1.dp, SteelMid)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = SteelMid
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyCell(
                label = "SCRAP METAL",
                value = metal.toString(),
                accentColor = com.example.ui.theme.ScrapMetalGray,
                inverted = false
            )
            CurrencyCell(
                label = "ELECTRONICS",
                value = electronics.toString(),
                accentColor = com.example.ui.theme.ElectronicsYellow,
                inverted = false
            )
            CurrencyCell(
                label = "ALIEN TECH",
                value = alienTech.toString(),
                accentColor = com.example.ui.theme.AlienTechBlue,
                inverted = alienTech > 0
            )
        }
    }
}

@Composable
private fun CurrencyCell(
    label: String,
    value: String,
    accentColor: Color,
    inverted: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor
        )
        RetroBadge(
            text = value,
            inverted = inverted,
            accentColor = accentColor
        )
    }
}

fun buildMaterialCostText(
    prefix: String = "",
    metalAmount: Int? = null,
    metalOwned: Int? = null,
    elecAmount: Int? = null,
    elecOwned: Int? = null,
    alienAmount: Int? = null,
    alienOwned: Int? = null,
    metalLabel: String = "Scrap Metal",
    elecLabel: String = "Electronics",
    alienLabel: String = "Alien Tech",
    separator: String = "  +  ",
    showPlusSign: Boolean = false
): androidx.compose.ui.text.AnnotatedString {
    val plus = if (showPlusSign) "+" else ""
    return androidx.compose.ui.text.buildAnnotatedString {
        if (prefix.isNotEmpty()) {
            append(prefix)
        }
        var addedAny = false
        if (metalAmount != null) {
            val ok = metalOwned == null || metalOwned >= metalAmount
            val tint = if (ok) com.example.ui.theme.ScrapMetalGray else com.example.ui.theme.ScrapMetalGray.copy(alpha = 0.62f)
            pushStyle(androidx.compose.ui.text.SpanStyle(color = tint))
            append("$plus$metalAmount $metalLabel")
            if (!ok && metalOwned != null) append(" (have $metalOwned)")
            pop()
            addedAny = true
        }
        if (elecAmount != null) {
            if (addedAny) append(separator)
            val ok = elecOwned == null || elecOwned >= elecAmount
            val tint = if (ok) com.example.ui.theme.ElectronicsYellow else com.example.ui.theme.ElectronicsYellow.copy(alpha = 0.62f)
            pushStyle(androidx.compose.ui.text.SpanStyle(color = tint))
            append("$plus$elecAmount $elecLabel")
            if (!ok && elecOwned != null) append(" (have $elecOwned)")
            pop()
            addedAny = true
        }
        if (alienAmount != null) {
            if (addedAny) append(separator)
            val ok = alienOwned == null || alienOwned >= alienAmount
            val tint = if (ok) com.example.ui.theme.AlienTechBlue else com.example.ui.theme.AlienTechBlue.copy(alpha = 0.62f)
            pushStyle(androidx.compose.ui.text.SpanStyle(color = tint))
            append("$plus$alienAmount $alienLabel")
            if (!ok && alienOwned != null) append(" (have $alienOwned)")
            pop()
        }
    }
}
