package com.gravity.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gravity.browser.ui.theme.BrandAmazonDark
import com.gravity.browser.ui.theme.BrandAmazonOrange
import com.gravity.browser.ui.theme.BrandFacebookBlue
import com.gravity.browser.ui.theme.BrandInstaBlue
import com.gravity.browser.ui.theme.BrandInstaOrange
import com.gravity.browser.ui.theme.BrandInstaPink
import com.gravity.browser.ui.theme.BrandInstaPurple
import com.gravity.browser.ui.theme.BrandInstaYellow
import com.gravity.browser.ui.theme.BrandLinkedInBlue
import com.gravity.browser.ui.theme.BrandRedditOrange
import com.gravity.browser.ui.theme.BrandWikiSphereDark
import com.gravity.browser.ui.theme.BrandWikiSphereLight
import com.gravity.browser.ui.theme.BrandWikiSphereMid
import com.gravity.browser.ui.theme.BrandYouTubeRed
import com.gravity.browser.ui.theme.BrowserIconDefault
import com.gravity.browser.ui.theme.BrowserPureWhite
import com.gravity.browser.ui.theme.GoogleBlue
import com.gravity.browser.ui.theme.GoogleGreen
import com.gravity.browser.ui.theme.GoogleRed
import com.gravity.browser.ui.theme.GoogleYellow
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PublisherAutocarRed
import com.gravity.browser.ui.theme.PublisherHansBlue

private const val GOOGLE_REAL_ICON_URL =
    "https://www.google.com/s2/favicons?domain=google.com&sz=128"

/**
 * Real Google 'G' emblem fetched from the internet via Coil, with crisp vector fallback while loading or offline.
 */
@Composable
fun GoogleGIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(GOOGLE_REAL_ICON_URL)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
        loading = { GoogleGVectorFallback(size = size) },
        error = { GoogleGVectorFallback(size = size) }
    )
}

@Composable
private fun GoogleGVectorFallback(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.21f
        val inset = strokeWidth / 2f + this.size.minDimension * 0.04f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Red top-left to top-right
        drawArc(
            color = GoogleRed,
            startAngle = -145f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow left arc
        drawArc(
            color = GoogleYellow,
            startAngle = 150f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green bottom arc
        drawArc(
            color = GoogleGreen,
            startAngle = 42f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue right-bottom arc
        drawArc(
            color = GoogleBlue,
            startAngle = -8f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue horizontal crossbar of 'G'
        val centerY = this.size.height / 2f
        val barTop = centerY - strokeWidth * 0.46f
        val barLeft = this.size.width * 0.50f
        val barRight = this.size.width - inset + strokeWidth * 0.48f
        drawRect(
            color = GoogleBlue,
            topLeft = Offset(barLeft, barTop),
            size = Size(barRight - barLeft, strokeWidth * 0.92f)
        )
    }
}

/**
 * Exact Google Lens camera icon from the zoomed screenshot:
 * top-center camera shutter cap, rounded viewfinder brackets with bottom-right gap,
 * solid filled center lens dot, and solid filled bottom-right dot.
 */
@Composable
fun GoogleLensIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.115f
        val r = w * 0.22f
        val padX = sw * 0.90f
        val topY = h * 0.18f
        val bottomY = h - sw * 0.90f

        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Small rounded camera shutter cap centered on top edge
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.06f),
            size = Size(w * 0.32f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )

        // Continuous upper + left + right rounded camera body outline
        val upperFrame = Path().apply {
            moveTo(padX, h * 0.48f)
            lineTo(padX, topY + r)
            quadraticTo(padX, topY, padX + r, topY)
            lineTo(w - padX - r, topY)
            quadraticTo(w - padX, topY, w - padX, topY + r)
            lineTo(w - padX, h * 0.48f)
        }
        drawPath(upperFrame, color = tint, style = stroke)

        // Bottom-left rounded corner bracket
        val bottomLeft = Path().apply {
            moveTo(padX, h * 0.64f)
            lineTo(padX, bottomY - r)
            quadraticTo(padX, bottomY, padX + r, bottomY)
            lineTo(w * 0.46f, bottomY)
        }
        drawPath(bottomLeft, color = tint, style = stroke)

        // Solid filled center lens dot (exact match to zoomed screenshot)
        drawCircle(
            color = tint,
            radius = w * 0.145f,
            center = Offset(w * 0.50f, h * 0.54f)
        )

        // Solid filled bottom-right dot
        drawCircle(
            color = tint,
            radius = w * 0.095f,
            center = Offset(w * 0.78f, h * 0.79f)
        )
    }
}

/**
 * Exact top-left 3-bar hamburger menu icon matching the reference screenshot.
 */
@Composable
fun BrowserMenuIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = h * 0.105f
        val xStart = w * 0.10f
        val xEnd = w * 0.90f
        listOf(0.26f, 0.50f, 0.74f).forEach { yFrac ->
            drawLine(
                color = tint,
                start = Offset(xStart, h * yFrac),
                end = Offset(xEnd, h * yFrac),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Outlined Puzzle Piece icon matching the exact top-right Extensions silhouette in the screenshot:
 * top knob protruding out, right knob protruding out, left & bottom notches curving inward.
 */
@Composable
fun ExtensionsPuzzleIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.082f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val path = Path().apply {
            // Start bottom-left corner
            moveTo(w * 0.20f, h * 0.84f)
            // Left wall going up with inward semicircular notch
            lineTo(w * 0.20f, h * 0.66f)
            cubicTo(w * 0.34f, h * 0.67f, w * 0.34f, h * 0.45f, w * 0.20f, h * 0.46f)
            lineTo(w * 0.20f, h * 0.30f)
            // Top edge to top outward knob
            lineTo(w * 0.39f, h * 0.30f)
            cubicTo(w * 0.37f, h * 0.12f, w * 0.59f, h * 0.12f, w * 0.57f, h * 0.30f)
            // Top-right corner
            lineTo(w * 0.74f, h * 0.30f)
            // Right edge down to right outward knob
            lineTo(w * 0.74f, h * 0.47f)
            cubicTo(w * 0.92f, h * 0.45f, w * 0.92f, h * 0.67f, w * 0.74f, h * 0.65f)
            // Bottom-right corner
            lineTo(w * 0.74f, h * 0.84f)
            // Bottom edge with inward semicircular notch
            lineTo(w * 0.57f, h * 0.84f)
            cubicTo(w * 0.58f, h * 0.70f, w * 0.36f, h * 0.70f, w * 0.37f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.84f)
            close()
        }
        drawPath(path, color = tint, style = stroke)
    }
}

/**
 * Exact Home icon from the screenshot: clean rounded pentagon house outline
 * with a short horizontal bar centered near the bottom inside.
 */
@Composable
fun BrowserHomeIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val housePath = Path().apply {
            // Peak of roof
            moveTo(w * 0.50f, h * 0.16f)
            // Right roof slope to eave
            lineTo(w * 0.84f, h * 0.43f)
            // Right vertical wall down to rounded bottom-right corner
            lineTo(w * 0.84f, h * 0.77f)
            quadraticTo(w * 0.84f, h * 0.86f, w * 0.75f, h * 0.86f)
            // Flat bottom wall to rounded bottom-left corner
            lineTo(w * 0.25f, h * 0.86f)
            quadraticTo(w * 0.16f, h * 0.86f, w * 0.16f, h * 0.77f)
            // Left vertical wall up to eave
            lineTo(w * 0.16f, h * 0.43f)
            close()
        }
        drawPath(housePath, color = tint, style = stroke)

        // Short centered horizontal dash inside near the bottom (exact match to screenshot)
        drawLine(
            color = tint,
            start = Offset(w * 0.39f, h * 0.70f),
            end = Offset(w * 0.61f, h * 0.70f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Exact Folder icon from the screenshot: clean rounded folder outline with top-left tab
 * and subtle inner horizontal folder-flap crease.
 */
@Composable
fun BrowserFolderIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val r = w * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val folderPath = Path().apply {
            moveTo(w * 0.14f, h * 0.29f)
            quadraticTo(w * 0.14f, h * 0.20f, w * 0.23f, h * 0.20f)
            lineTo(w * 0.40f, h * 0.20f)
            lineTo(w * 0.49f, h * 0.29f)
            lineTo(w * 0.77f, h * 0.29f)
            quadraticTo(w * 0.86f, h * 0.29f, w * 0.86f, h * 0.38f)
            lineTo(w * 0.86f, h * 0.74f)
            quadraticTo(w * 0.86f, h * 0.83f, w * 0.77f, h * 0.83f)
            lineTo(w * 0.23f, h * 0.83f)
            quadraticTo(w * 0.14f, h * 0.83f, w * 0.14f, h * 0.74f)
            close()
        }
        drawPath(folderPath, color = tint, style = stroke)

        // Subtle inner horizontal flap line
        drawLine(
            color = tint,
            start = Offset(w * 0.14f + r * 0.2f, h * 0.39f),
            end = Offset(w * 0.86f - r * 0.2f, h * 0.39f),
            strokeWidth = sw * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Exact Cloud Upload icon from the screenshot: smooth completely closed cloud outline
 * with a clean upward arrow centered inside the cloud.
 */
@Composable
fun BrowserCloudUploadIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 26.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.078f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val cloudPath = Path().apply {
            // Start bottom-left of flat base
            moveTo(w * 0.27f, h * 0.79f)
            // Left rounded lobe curving up
            cubicTo(w * 0.08f, h * 0.79f, w * 0.07f, h * 0.49f, w * 0.26f, h * 0.46f)
            // Top main dome curving up and over
            cubicTo(w * 0.30f, h * 0.20f, w * 0.67f, h * 0.18f, w * 0.72f, h * 0.44f)
            // Right lobe curving down to base
            cubicTo(w * 0.92f, h * 0.45f, w * 0.93f, h * 0.79f, w * 0.73f, h * 0.79f)
            // Continuous closed flat bottom line
            lineTo(w * 0.27f, h * 0.79f)
            close()
        }
        drawPath(cloudPath, color = tint, style = stroke)

        // Compact upward arrow cleanly inside the cloud
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.68f),
            end = Offset(w * 0.50f, h * 0.45f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        val chevron = Path().apply {
            moveTo(w * 0.39f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.43f)
            lineTo(w * 0.61f, h * 0.54f)
        }
        drawPath(chevron, color = tint, style = stroke)
    }
}

/**
 * Exact crisp '+' icon for New Tab matching the bottom bar stroke weight in the screenshot.
 */
@Composable
fun BrowserPlusIcon(
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault,
    size: Dp = 23.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.18f),
            end = Offset(w * 0.50f, h * 0.82f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.50f),
            end = Offset(w * 0.82f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Rounded-square tab counter badge matching the bottom-right [35] icon in the reference screenshot.
 */
@Composable
fun TabCounterIcon(
    tabCount: Int,
    modifier: Modifier = Modifier,
    tint: Color = BrowserIconDefault
) {
    val label = if (tabCount > 99) ":D" else tabCount.toString()
    val fontSize = if (tabCount >= 10) 10.5.sp else 12.sp
    Box(
        modifier = modifier
            .size(22.dp)
            .border(
                width = 1.8.dp,
                color = tint,
                shape = RoundedCornerShape(5.5.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize,
            color = tint,
            maxLines = 1
        )
    }
}

enum class ShortcutBrand {
    YOUTUBE,
    FACEBOOK,
    AMAZON,
    WIKIPEDIA,
    INSTAGRAM,
    REDDIT,
    LINKEDIN,
    ADD_ACTION,
    CUSTOM
}

@Composable
fun ShortcutBrandGraphic(
    brand: ShortcutBrand,
    iconUrl: String? = null,
    customLabel: String = "",
    customColor: Color = GoogleBlue,
    modifier: Modifier = Modifier
) {
    if (brand == ShortcutBrand.ADD_ACTION) {
        BrowserPlusIcon(
            tint = BrowserIconDefault,
            size = 22.dp,
            modifier = modifier
        )
        return
    }

    if (!iconUrl.isNullOrBlank()) {
        val context = LocalContext.current
        val clipShape = when (brand) {
            ShortcutBrand.FACEBOOK, ShortcutBrand.REDDIT -> CircleShape
            ShortcutBrand.LINKEDIN -> RoundedCornerShape(5.dp)
            ShortcutBrand.WIKIPEDIA -> RoundedCornerShape(6.dp)
            else -> RoundedCornerShape(7.dp)
        }
        val innerModifier = if (brand == ShortcutBrand.WIKIPEDIA) {
            modifier
                .size(26.dp)
                .clip(clipShape)
                .background(BrowserPureWhite)
        } else {
            modifier
                .size(26.dp)
                .clip(clipShape)
        }
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(iconUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = innerModifier,
            loading = {
                ShortcutBrandVectorFallback(
                    brand = brand,
                    customLabel = customLabel,
                    customColor = customColor
                )
            },
            error = {
                ShortcutBrandVectorFallback(
                    brand = brand,
                    customLabel = customLabel,
                    customColor = customColor
                )
            }
        )
    } else {
        ShortcutBrandVectorFallback(
            brand = brand,
            customLabel = customLabel,
            customColor = customColor,
            modifier = modifier
        )
    }
}

@Composable
private fun ShortcutBrandVectorFallback(
    brand: ShortcutBrand,
    customLabel: String = "",
    customColor: Color = GoogleBlue,
    modifier: Modifier = Modifier
) {
    when (brand) {
        ShortcutBrand.YOUTUBE -> YouTubeGlyph(modifier)
        ShortcutBrand.FACEBOOK -> FacebookGlyph(modifier)
        ShortcutBrand.AMAZON -> AmazonGlyph(modifier)
        ShortcutBrand.WIKIPEDIA -> WikipediaGlyph(modifier)
        ShortcutBrand.INSTAGRAM -> InstagramGlyph(modifier)
        ShortcutBrand.REDDIT -> RedditGlyph(modifier)
        ShortcutBrand.LINKEDIN -> LinkedInGlyph(modifier)
        ShortcutBrand.ADD_ACTION -> {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = BrowserIconDefault,
                modifier = modifier.size(26.dp)
            )
        }
        ShortcutBrand.CUSTOM -> {
            val initial = customLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W"
            Box(
                modifier = modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(customColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = BrowserPureWhite,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun YouTubeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 30.dp, height = 21.dp)) {
        drawRoundRect(
            color = BrandYouTubeRed,
            cornerRadius = CornerRadius(size.height * 0.28f, size.height * 0.28f)
        )
        val playPath = Path().apply {
            moveTo(size.width * 0.41f, size.height * 0.27f)
            lineTo(size.width * 0.67f, size.height * 0.50f)
            lineTo(size.width * 0.41f, size.height * 0.73f)
            close()
        }
        drawPath(playPath, color = BrowserPureWhite)
    }
}

@Composable
private fun FacebookGlyph(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(BrandFacebookBlue),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            text = "f",
            color = BrowserPureWhite,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            lineHeight = 24.sp
        )
    }
}

@Composable
private fun AmazonGlyph(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(29.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(BrandAmazonDark),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "a",
            color = BrowserPureWhite,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 18.sp,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        Canvas(modifier = Modifier.size(29.dp)) {
            val w = size.width
            val h = size.height
            val smile = Path().apply {
                moveTo(w * 0.20f, h * 0.73f)
                quadraticTo(w * 0.50f, h * 0.89f, w * 0.78f, h * 0.72f)
            }
            drawPath(
                path = smile,
                color = BrandAmazonOrange,
                style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
            )
            // Small arrow tip on the right side of the smile
            val tip = Path().apply {
                moveTo(w * 0.72f, h * 0.69f)
                lineTo(w * 0.81f, h * 0.71f)
                lineTo(w * 0.77f, h * 0.80f)
            }
            drawPath(
                path = tip,
                color = BrandAmazonOrange,
                style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun WikipediaGlyph(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(BrowserPureWhite),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val r = size.minDimension * 0.45f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BrandWikiSphereLight, BrandWikiSphereMid, BrandWikiSphereDark),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                    radius = r * 1.45f
                ),
                radius = r,
                center = center
            )
            // Subtle latitude / longitude puzzle lines
            val lineStroke = Stroke(width = size.width * 0.03f)
            drawArc(
                color = Color(0x555F6368),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.55f, center.y - r),
                size = Size(r * 1.1f, r * 2f),
                style = lineStroke
            )
            drawLine(
                color = Color(0x555F6368),
                start = Offset(center.x - r, center.y),
                end = Offset(center.x + r, center.y),
                strokeWidth = size.width * 0.03f
            )
            // Top puzzle notch
            drawCircle(
                color = BrowserPureWhite,
                radius = r * 0.30f,
                center = Offset(center.x, center.y - r * 0.82f)
            )
        }
        Text(
            text = "W",
            color = BrowserIconDefault,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun InstagramGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(29.dp)) {
        val corner = size.width * 0.26f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    BrandInstaYellow,
                    BrandInstaOrange,
                    BrandInstaPink,
                    BrandInstaPurple,
                    BrandInstaBlue
                ),
                start = Offset(0f, size.height),
                end = Offset(size.width, 0f)
            ),
            cornerRadius = CornerRadius(corner, corner)
        )
        val inset = size.width * 0.19f
        val innerCorner = size.width * 0.17f
        val sw = size.width * 0.082f
        drawRoundRect(
            color = BrowserPureWhite,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            cornerRadius = CornerRadius(innerCorner, innerCorner),
            style = Stroke(width = sw)
        )
        drawCircle(
            color = BrowserPureWhite,
            radius = size.width * 0.16f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = sw)
        )
        drawCircle(
            color = BrowserPureWhite,
            radius = size.width * 0.048f,
            center = Offset(size.width * 0.69f, size.height * 0.31f)
        )
    }
}

@Composable
private fun RedditGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        // Orange-red circle backdrop
        drawCircle(color = BrandRedditOrange, radius = w * 0.5f)
        // Left & right Snoo ears
        drawCircle(color = BrowserPureWhite, radius = w * 0.085f, center = Offset(w * 0.25f, h * 0.50f))
        drawCircle(color = BrowserPureWhite, radius = w * 0.085f, center = Offset(w * 0.75f, h * 0.50f))
        // Snoo oval head
        drawOval(
            color = BrowserPureWhite,
            topLeft = Offset(w * 0.23f, h * 0.38f),
            size = Size(w * 0.54f, h * 0.38f)
        )
        // Bent antenna + tip ball
        val antenna = Path().apply {
            moveTo(w * 0.50f, h * 0.38f)
            lineTo(w * 0.55f, h * 0.22f)
            lineTo(w * 0.69f, h * 0.25f)
        }
        drawPath(
            path = antenna,
            color = BrowserPureWhite,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = BrowserPureWhite, radius = w * 0.065f, center = Offset(w * 0.72f, h * 0.26f))
        // Orange-red eyes
        drawCircle(color = BrandRedditOrange, radius = w * 0.055f, center = Offset(w * 0.40f, h * 0.54f))
        drawCircle(color = BrandRedditOrange, radius = w * 0.055f, center = Offset(w * 0.60f, h * 0.54f))
        // Smile
        val smile = Path().apply {
            moveTo(w * 0.40f, h * 0.65f)
            quadraticTo(w * 0.50f, h * 0.72f, w * 0.60f, h * 0.65f)
        }
        drawPath(
            path = smile,
            color = BrandRedditOrange,
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun LinkedInGlyph(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(BrandLinkedInBlue),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "in",
            color = BrowserPureWhite,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            letterSpacing = (-0.5).sp
        )
    }
}

enum class PublisherBadgeStyle {
    HANS_INDIA,
    AUTOCAR,
    ANDROID_INSIDER,
    DECCAN_CHRONICLE
}

@Composable
fun PublisherMiniBadge(
    style: PublisherBadgeStyle,
    iconUrl: String? = null,
    modifier: Modifier = Modifier
) {
    if (!iconUrl.isNullOrBlank()) {
        val context = LocalContext.current
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(iconUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(16.dp)
                .clip(CircleShape)
                .border(0.5.dp, Color(0x18000000), CircleShape),
            loading = { PublisherMiniBadgeFallback(style = style) },
            error = { PublisherMiniBadgeFallback(style = style) }
        )
    } else {
        PublisherMiniBadgeFallback(style = style, modifier = modifier)
    }
}

@Composable
private fun PublisherMiniBadgeFallback(
    style: PublisherBadgeStyle,
    modifier: Modifier = Modifier
) {
    when (style) {
        PublisherBadgeStyle.HANS_INDIA -> {
            // Small blue circular badge with graceful white 'S' swan silhouette matching screenshot
            Box(
                modifier = modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(PublisherHansBlue),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(12.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.78f, size.height * 0.24f)
                        cubicTo(
                            size.width * 0.25f, size.height * 0.12f,
                            size.width * 0.20f, size.height * 0.52f,
                            size.width * 0.62f, size.height * 0.55f
                        )
                        cubicTo(
                            size.width * 0.88f, size.height * 0.58f,
                            size.width * 0.76f, size.height * 0.90f,
                            size.width * 0.22f, size.height * 0.82f
                        )
                    }
                    drawPath(
                        path = path,
                        color = BrowserPureWhite,
                        style = Stroke(width = size.width * 0.17f, cap = StrokeCap.Round)
                    )
                }
            }
        }
        PublisherBadgeStyle.AUTOCAR -> {
            Box(
                modifier = modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(PublisherAutocarRed),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    color = BrowserPureWhite,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                )
            }
        }
        PublisherBadgeStyle.ANDROID_INSIDER -> {
            Box(
                modifier = modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(GoogleGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "9",
                    color = BrowserPureWhite,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }
        PublisherBadgeStyle.DECCAN_CHRONICLE -> {
            Box(
                modifier = modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(BrandAmazonDark),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DC",
                    color = BrowserPureWhite,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp
                )
            }
        }
    }
}
