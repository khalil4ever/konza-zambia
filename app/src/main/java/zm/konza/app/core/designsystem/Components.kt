package zm.konza.app.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import zm.konza.app.domain.model.JobStatus
import zm.konza.app.domain.model.ServiceCategory
import zm.konza.app.domain.model.WorkerVerificationStatus

@Composable
fun KonzaGuaranteeStrip(
    modifier: Modifier = Modifier,
    subtitle: String? = "Pay with Airtel Money or MTN MoMo only after the work is done."
) {
    val ext = KonzaTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ext.guaranteeBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ext.verifiedGreen.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ext.verifiedGreen.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Konza Protection Guarantee",
                    tint = ext.guaranteeText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Not fixed? You don't pay.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ext.guaranteeText
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val ext = KonzaTheme.extendedColors
    Surface(
        modifier = modifier.semantics { contentDescription = "Verified Konza Worker" },
        color = ext.verifiedContainer,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, ext.verifiedGreen.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = ext.verifiedGreen,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            Text(
                text = "Verified",
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ext.verifiedGreen
            )
        }
    }
}

@Composable
fun WorkerStatusBadge(status: WorkerVerificationStatus, modifier: Modifier = Modifier) {
    val ext = KonzaTheme.extendedColors
    val (bg, fg, text) = when (status) {
        WorkerVerificationStatus.VERIFIED -> Triple(ext.verifiedContainer, ext.verifiedGreen, "Verified")
        WorkerVerificationStatus.PENDING -> Triple(ext.warningContainer, ext.warningAmber, "Pending Review")
        WorkerVerificationStatus.REJECTED -> Triple(ext.dangerContainer, MaterialTheme.colorScheme.error, "Rejected")
        WorkerVerificationStatus.SUSPENDED -> Triple(ext.warningContainer, ext.copper, "Suspended")
        WorkerVerificationStatus.BANNED -> Triple(ext.dangerContainer, MaterialTheme.colorScheme.error, "Banned")
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(99.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun JobStatusPill(status: JobStatus, modifier: Modifier = Modifier) {
    val ext = KonzaTheme.extendedColors
    val (bg, fg) = when (status) {
        JobStatus.REQUESTED -> ext.warningContainer to ext.warningAmber
        JobStatus.ACCEPTED -> ext.verifiedContainer to ext.verifiedGreen
        JobStatus.ON_THE_WAY -> Color(0xFFCCFBF1) to StatusOnTheWayTeal
        JobStatus.IN_PROGRESS -> ext.copperContainer to ext.onCopperContainer
        JobStatus.DONE -> ext.copperContainer to ext.copper
        JobStatus.PAID -> ext.verifiedContainer to ext.verifiedGreen
        JobStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        JobStatus.DISPUTED -> ext.dangerContainer to MaterialTheme.colorScheme.error
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(99.dp)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun ServiceCategory.icon(): ImageVector = when (this) {
    ServiceCategory.PLUMBER -> Icons.Rounded.Plumbing
    ServiceCategory.ELECTRICIAN -> Icons.Rounded.ElectricalServices
    ServiceCategory.MECHANIC -> Icons.Rounded.Build
    ServiceCategory.WELDER -> Icons.Rounded.Hardware
    ServiceCategory.CLEANER -> Icons.Rounded.CleaningServices
}

@Composable
fun ServiceCategory.accentColor(): Color {
    val ext = KonzaTheme.extendedColors
    return when (this) {
        ServiceCategory.PLUMBER -> MaterialTheme.colorScheme.primary
        ServiceCategory.ELECTRICIAN -> ext.copper
        ServiceCategory.MECHANIC -> StatusOnTheWayTeal
        ServiceCategory.WELDER -> Color(0xFF9A3412)
        ServiceCategory.CLEANER -> Color(0xFF15803D)
    }
}

@Composable
fun WorkerAvatar(
    name: String,
    photoUrl: String?,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "K" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = if (size >= 64.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$name profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun KonzaLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = KonzaForest
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.HomeRepairService,
                contentDescription = "Konza logo",
                tint = KonzaCopperBright,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

@Composable
fun StarRatingBar(
    rating: Int,
    onRatingSelected: ((Int) -> Unit)? = null,
    starSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val ext = KonzaTheme.extendedColors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            val selected = i <= rating
            Icon(
                imageVector = if (selected) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = "$i star",
                tint = if (selected) ext.copper else MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .size(starSize)
                    .let { base ->
                        if (onRatingSelected != null) {
                            base.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRatingSelected(i)
                            }
                        } else {
                            base
                        }
                    }
            )
        }
    }
}

@Composable
fun KonzaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    useCopperAccent: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val ext = KonzaTheme.extendedColors
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled && !loading,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (useCopperAccent) ext.copper else MaterialTheme.colorScheme.primary,
            contentColor = if (useCopperAccent) ext.onCopper else MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
                color = if (useCopperAccent) ext.onCopper else MaterialTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OfflineBanner(isOffline: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = isOffline,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = KonzaCopper,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = "Offline",
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Offline mode — showing saved Lusaka pros & jobs. Changes sync when connected.",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
) {
    val ext = KonzaTheme.extendedColors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )
    val brush = Brush.linearGradient(
        colors = listOf(ext.shimmerBase, ext.shimmerHighlight, ext.shimmerBase),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 160f)
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun SkeletonWorkerCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KonzaTheme.extendedColors.cardBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShimmerBox(modifier = Modifier.size(60.dp), shape = RoundedCornerShape(30.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(16.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.8f).height(12.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp))
            }
        }
    }
}

@Composable
fun KonzaEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
