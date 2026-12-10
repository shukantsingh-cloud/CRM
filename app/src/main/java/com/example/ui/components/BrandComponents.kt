package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.*
import com.example.util.AudioPlayerController
import com.example.util.Formatters
import java.io.File

@Composable
fun ThermalAccentBar(
    modifier: Modifier = Modifier,
    height: Dp = 4.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.horizontalGradient(ThermalAccentColors))
    )
}

@Composable
fun InfinityEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Image(
        painter = painterResource(id = R.drawable.img_infinity_emblem_1796905618659),
        contentDescription = stringResource(R.string.emblem_content_description),
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
    )
}

@Composable
fun InfinityWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    centered: Boolean = false
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    Column(
        modifier = modifier,
        horizontalAlignment = alignment
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(if (compact) 3.dp else 4.dp)
                    .height(if (compact) 15.dp else 24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(SolarRed)
            )
            Spacer(modifier = Modifier.width(if (compact) 5.dp else 7.dp))
            Text(
                text = "INFINITY",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 15.sp else 26.sp,
                letterSpacing = if (compact) 1.4.sp else 2.6.sp,
                color = Obsidian900,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(if (compact) 5.dp else 7.dp))
            Box(
                modifier = Modifier
                    .width(if (compact) 3.dp else 4.dp)
                    .height(if (compact) 15.dp else 24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Azure600)
            )
        }
        Spacer(modifier = Modifier.height(if (compact) 1.dp else 3.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = SolarRed, fontWeight = FontWeight.Bold)) {
                    append("HVAC")
                }
                append("  ")
                withStyle(SpanStyle(color = Obsidian900, fontWeight = FontWeight.Bold)) {
                    append("DESIGN")
                }
                append("  ")
                withStyle(SpanStyle(color = Azure700, fontWeight = FontWeight.Bold)) {
                    append("SOLUTION")
                }
            },
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = if (compact) 8.5.sp else 12.sp,
            letterSpacing = if (compact) 1.0.sp else 1.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Progressive Scroll & Data-Depth Dual-Color Background (.infinity-bg-wash):
 * Starts light pastel coral-red (top-left) and sky-azure (top-right), smoothly deepening
 * as scrollRatio or dataDepth increases.
 */
@Composable
fun InfinityWashBackground(
    scrollProgress: Float = 0f,
    dataDepth: Float = 0f,
    showDraftingGrid: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val targetDepth = (scrollProgress.coerceIn(0f, 1f) * 0.78f + dataDepth.coerceIn(0f, 1f) * 0.22f)
        .coerceIn(0f, 1f)
    val animatedDepth by animateFloatAsState(
        targetValue = targetDepth,
        animationSpec = tween(durationMillis = 240),
        label = "infinityDepth"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Base vertical progressive gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        WashTopCoral,
                        WashTopAzure,
                        WashMidBlend,
                        WashDeepRose.copy(alpha = 0.55f + animatedDepth * 0.45f),
                        WashDeepAzure.copy(alpha = 0.60f + animatedDepth * 0.40f)
                    )
                )
            )

            // Top-left soft solar coral wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SolarRedGlow.copy(alpha = 0.07f + animatedDepth * 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.08f, size.height * 0.05f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.08f, size.height * 0.05f)
            )

            // Top-right soft sky-azure wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Azure500.copy(alpha = 0.08f + animatedDepth * 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.06f),
                    radius = size.maxDimension * 0.58f
                ),
                radius = size.maxDimension * 0.58f,
                center = Offset(size.width * 0.92f, size.height * 0.06f)
            )

            // Bottom-left deepening solar coral wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SolarRedGlow.copy(alpha = 0.08f + animatedDepth * 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.94f),
                    radius = size.maxDimension * 0.62f
                ),
                radius = size.maxDimension * 0.62f,
                center = Offset(size.width * 0.12f, size.height * 0.94f)
            )

            // Bottom-right deepening infinity azure wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Azure500.copy(alpha = 0.10f + animatedDepth * 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.92f),
                    radius = size.maxDimension * 0.65f
                ),
                radius = size.maxDimension * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.92f)
            )

            if (showDraftingGrid) {
                val step = 36.dp.toPx()
                val lineColor = Azure700.copy(alpha = 0.055f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }
        content()
    }
}

@Composable
fun CrispWhiteCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = Slate200,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status.lowercase()) {
        "completed", "closed_won", "resolved", "ok" -> StatusEmeraldBg to StatusEmerald
        "in_progress", "in_review", "proposal", "surveyed" -> Azure50 to Azure700
        "critical", "not_ok", "high" -> StatusDangerBg to SolarRed
        "pending", "lead", "open", "medium" -> StatusAmberBg to StatusAmber
        else -> Slate100 to Slate700
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = Formatters.formatStatusLabel(status),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun RoleBadge(role: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (role) {
        "owner" -> Obsidian900 to Color.White
        "technician" -> Azure700 to Color.White
        "sales" -> SolarRed to Color.White
        else -> Slate600 to Color.White
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = Formatters.formatRoleLabel(role),
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = Azure700,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Obsidian900
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    CrispWhiteCard(borderColor = Slate200) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Azure50),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Azure700,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Obsidian900
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Slate500
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = Azure700)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun OfflineBanner(visible: Boolean) {
    if (!visible) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Obsidian900)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = "Offline status",
            tint = FlameOrange,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.offline_banner_text),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White
        )
    }
}

@Composable
fun PhotoLightboxDialog(
    photoPath: String?,
    caption: String = "",
    onDismiss: () -> Unit
) {
    if (photoPath.isNullOrBlank()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Obsidian950.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close photo preview",
                            tint = Color.White
                        )
                    }
                }
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = caption.ifBlank { "Site photo" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                )
                if (caption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun InlineVideoPlayerDialog(
    videoPath: String?,
    title: String = "Video Playback",
    onDismiss: () -> Unit
) {
    if (videoPath.isNullOrBlank()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(18.dp)),
            color = Obsidian950
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close video player",
                            tint = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.fromFile(File(videoPath)))
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
fun VoiceNotePlayerChip(
    audioPath: String,
    audioController: AudioPlayerController,
    playingPath: String?,
    onPlayingChanged: (String?) -> Unit
) {
    val isPlaying = playingPath == audioPath
    Surface(
        onClick = {
            val started = audioController.togglePlay(audioPath) {
                onPlayingChanged(null)
            }
            onPlayingChanged(if (started) audioPath else null)
        },
        shape = RoundedCornerShape(10.dp),
        color = if (isPlaying) SolarRedSoft else Azure50,
        border = BorderStroke(1.dp, if (isPlaying) SolarRed else Azure200)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                contentDescription = if (isPlaying) "Stop voice note" else "Play voice note",
                tint = if (isPlaying) SolarRed else Azure700,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isPlaying) "Playing Voice Note..." else "Play Voice Note",
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlaying) SolarRed else Azure800
            )
        }
    }
}

@Composable
fun SuccessPopupDialog(
    title: String?,
    message: String?,
    onDismiss: () -> Unit
) {
    if (title == null) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(StatusEmeraldBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = StatusEmerald,
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = Obsidian900
            )
        },
        text = {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = Slate600
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Azure700)
            ) {
                Text("OK")
            }
        }
    )
}
