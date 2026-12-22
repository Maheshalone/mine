package com.gravity.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.R
import com.gravity.browser.ui.theme.InterFontFamily

/* ==================== Shared Exact Palette from Images 1–9 ==================== */

object ToolsColors {
    val PageBg = Color(0xFFE1E1E1)
    val CardBg = Color(0xFFFFFFFF)
    val InnerStripBg = Color(0xFFEBECEF)
    val InnerStripBorder = Color(0xFFD2D6DC)
    val InkPrimary = Color(0xFF111111)
    val InkSecondary = Color(0xFF767676)
    val InkMuted = Color(0xFF838383)
    val Divider = Color(0xFFE4E4E4)
    val PillBorder = Color(0xFF111111)
    val Emerald = Color(0xFF05A660)
    val CoralRed = Color(0xFFFF5A4A)
    val CoralOrange = Color(0xFFFF5A4A)
    val OrangeClean = Color(0xFFF57532)
    val CleanBlue = Color(0xFF2B44F7)
    val SizeLinkBlue = Color(0xFF2F63F5)
}

@Composable
fun CategorySquareBadge(
    bgColor: Color,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun VectorCategoryIcon(resId: Int, contentDescription: String, size: Dp) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size)
    )
}

@Composable
fun ToolsDownloadsIcon(size: Dp = 44.dp) {
    VectorCategoryIcon(R.drawable.img_fm_downloads, "Downloads", size)
}

@Composable
fun ToolsMusicIcon(size: Dp = 44.dp) {
    VectorCategoryIcon(R.drawable.img_fm_music, "Music", size)
}

@Composable
fun ToolsVideosIcon(size: Dp = 44.dp) {
    VectorCategoryIcon(R.drawable.img_fm_videos, "Videos", size)
}

@Composable
fun ToolsDocumentsIcon(size: Dp = 44.dp) {
    VectorCategoryIcon(R.drawable.img_fm_documents, "Documents", size)
}

@Composable
fun ToolsImagesIcon(size: Dp = 44.dp, cyanVariant: Boolean = false) {
    VectorCategoryIcon(R.drawable.img_fm_images, "Images", size)
}

@Composable
fun ToolsStickersIcon(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFCD34D), Color(0xFFF59E0B)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            drawCircle(Color.White, w * 0.44f, Offset(w * 0.50f, h * 0.50f))
            val faceColor = Color(0xFFF59E0B)
            drawCircle(faceColor, w * 0.07f, Offset(w * 0.35f, h * 0.42f))
            drawCircle(faceColor, w * 0.07f, Offset(w * 0.65f, h * 0.42f))
            drawArc(
                color = faceColor,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.28f, h * 0.40f),
                size = Size(w * 0.44f, h * 0.34f),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun ToolsDatabaseIcon(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF818CF8), Color(0xFF4F46E5)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            val card = Path().apply {
                moveTo(w * 0.28f, h * 0.12f)
                lineTo(w * 0.80f, h * 0.12f)
                lineTo(w * 0.80f, h * 0.88f)
                lineTo(w * 0.20f, h * 0.88f)
                lineTo(w * 0.20f, h * 0.30f)
                close()
            }
            drawPath(card, Color.White)
            val notch = Color(0xFF6366F1)
            drawRect(notch, Offset(w * 0.36f, h * 0.24f), Size(w * 0.08f, h * 0.18f))
            drawRect(notch, Offset(w * 0.50f, h * 0.24f), Size(w * 0.08f, h * 0.18f))
            drawRect(notch, Offset(w * 0.64f, h * 0.24f), Size(w * 0.08f, h * 0.18f))
        }
    }
}

@Composable
fun ToolsVoiceNotesIcon(size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.11f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.34f, h * 0.10f),
                size = Size(w * 0.32f, h * 0.46f),
                cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
            )
            drawArc(
                color = Color.White,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.22f, h * 0.30f),
                size = Size(w * 0.56f, h * 0.38f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            drawLine(Color.White, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.50f, h * 0.86f), sw, StrokeCap.Round)
            drawLine(Color.White, Offset(w * 0.34f, h * 0.86f), Offset(w * 0.66f, h * 0.86f), sw, StrokeCap.Round)
        }
    }
}

@Composable
fun ToolsWebCachePlanetIcon(size: Dp = 24.dp, tint: Color = ToolsColors.InkPrimary) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.082f
        drawCircle(tint, w * 0.30f, Offset(w * 0.50f, h * 0.50f), style = Stroke(width = sw))
        val ring = Path().apply {
            moveTo(w * 0.24f, h * 0.37f)
            cubicTo(w * 0.08f, h * 0.52f, w * 0.06f, h * 0.68f, w * 0.19f, h * 0.68f)
            cubicTo(w * 0.36f, h * 0.68f, w * 0.72f, h * 0.44f, w * 0.87f, h * 0.32f)
            cubicTo(w * 0.94f, h * 0.26f, w * 0.88f, h * 0.20f, w * 0.75f, h * 0.25f)
        }
        drawPath(ring, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ToolsWhatsAppOutlineIcon(size: Dp = 24.dp, tint: Color = ToolsColors.InkPrimary) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.082f
        // Authentic WhatsApp rounded speech-bubble outline with bottom-left tail
        drawArc(
            color = tint,
            startAngle = -212f,
            sweepAngle = 324f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.11f),
            size = Size(w * 0.76f, h * 0.76f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        val tail = Path().apply {
            moveTo(w * 0.21f, h * 0.70f)
            lineTo(w * 0.12f, h * 0.90f)
            lineTo(w * 0.34f, h * 0.83f)
        }
        drawPath(tail, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Authentic WhatsApp curved handset silhouette
        val handset = Path().apply {
            moveTo(w * 0.38f, h * 0.31f)
            cubicTo(w * 0.35f, h * 0.31f, w * 0.32f, h * 0.36f, w * 0.33f, h * 0.41f)
            cubicTo(w * 0.35f, h * 0.51f, w * 0.49f, h * 0.65f, w * 0.59f, h * 0.66f)
            cubicTo(w * 0.64f, h * 0.67f, w * 0.69f, h * 0.63f, w * 0.69f, h * 0.60f)
            lineTo(w * 0.62f, h * 0.54f)
            lineTo(w * 0.56f, h * 0.57f)
            cubicTo(w * 0.50f, h * 0.54f, w * 0.45f, h * 0.49f, w * 0.43f, h * 0.44f)
            lineTo(w * 0.46f, h * 0.38f)
            close()
        }
        drawPath(handset, tint)
    }
}

@Composable
fun ToolsWhatsAppSquareIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_whatsapp, "WhatsApp", size)
}

@Composable
fun ToolsAppsAndroidIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_apps, "Apps", size)
}

@Composable
fun ToolsZipsIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_zips, "Zips", size)
}

@Composable
fun ToolsPagesIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_pages, "Pages", size)
}

@Composable
fun ToolsInstagramIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_instagram, "Instagram", size)
}

@Composable
fun ToolsOthersDocIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_others, "Others", size)
}

@Composable
fun ToolsStoragePhoneIcon(size: Dp = 46.dp) {
    VectorCategoryIcon(R.drawable.img_fm_storage, "Storage", size)
}

@Composable
fun ToolsLargeFilesFolderOutlineIcon(size: Dp = 24.dp, tint: Color = ToolsColors.InkPrimary) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.26f)
            quadraticTo(w * 0.12f, h * 0.20f, w * 0.20f, h * 0.20f)
            lineTo(w * 0.40f, h * 0.20f)
            lineTo(w * 0.48f, h * 0.30f)
            lineTo(w * 0.82f, h * 0.30f)
            quadraticTo(w * 0.88f, h * 0.30f, w * 0.88f, h * 0.38f)
            lineTo(w * 0.88f, h * 0.76f)
            quadraticTo(w * 0.88f, h * 0.82f, w * 0.80f, h * 0.82f)
            lineTo(w * 0.20f, h * 0.82f)
            quadraticTo(w * 0.12f, h * 0.82f, w * 0.12f, h * 0.76f)
            close()
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ToolsVideosOutlineIcon(size: Dp = 24.dp, tint: Color = ToolsColors.InkPrimary) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.72f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = sw)
        )
        val play = Path().apply {
            moveTo(w * 0.42f, h * 0.35f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.42f, h * 0.65f)
            close()
        }
        drawPath(play, tint, style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ToolsActiveFolderWrenchIcon(size: Dp = 24.dp, tint: Color = ToolsColors.InkPrimary) {
    // Exact Image 1 active "Tools" bottom-bar icon: solid black rounded folder with white wrench inside
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val folder = Path().apply {
            moveTo(w * 0.08f, h * 0.24f)
            quadraticTo(w * 0.08f, h * 0.16f, w * 0.16f, h * 0.16f)
            lineTo(w * 0.39f, h * 0.16f)
            lineTo(w * 0.48f, h * 0.27f)
            lineTo(w * 0.84f, h * 0.27f)
            quadraticTo(w * 0.92f, h * 0.27f, w * 0.92f, h * 0.35f)
            lineTo(w * 0.92f, h * 0.78f)
            quadraticTo(w * 0.92f, h * 0.86f, w * 0.84f, h * 0.86f)
            lineTo(w * 0.16f, h * 0.86f)
            quadraticTo(w * 0.08f, h * 0.86f, w * 0.08f, h * 0.78f)
            close()
        }
        drawPath(folder, tint)
        // Diagonal crisp white wrench silhouette
        drawLine(
            color = Color.White,
            start = Offset(w * 0.38f, h * 0.69f),
            end = Offset(w * 0.57f, h * 0.50f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.115f,
            center = Offset(w * 0.60f, h * 0.47f)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.60f, h * 0.47f),
            end = Offset(w * 0.70f, h * 0.37f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun MusicDiscArtTile(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Exact cropped Music card tile (103dp, rounded 9dp) backed by bundled 3D glassmorphic disc artwork
    Box(
        modifier = modifier
            .size(103.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (isPlaying) "Pause music" else "Play music" }
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_music_disc_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = if (isPlaying) "Playing" else "Tap to play",
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = Color.White,
                shadow = Shadow(
                    color = Color(0x405B4BB7),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f
                )
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 7.dp)
        )
        // Small circular translucent play overlay at bottom-right matching reference card
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0xA6333333)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                val w = size.width
                val h = size.height
                if (isPlaying) {
                    drawRect(Color.White, Offset(w * 0.14f, h * 0.12f), Size(w * 0.25f, h * 0.76f))
                    drawRect(Color.White, Offset(w * 0.61f, h * 0.12f), Size(w * 0.25f, h * 0.76f))
                } else {
                    val p = Path().apply {
                        moveTo(w * 0.22f, h * 0.08f)
                        lineTo(w * 0.90f, h * 0.50f)
                        lineTo(w * 0.22f, h * 0.92f)
                        close()
                    }
                    drawPath(p, Color.White)
                }
            }
        }
    }
}
