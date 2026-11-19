package com.campusstays.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusstays.app.data.Accommodation
import com.campusstays.app.ui.theme.Tan
import java.text.NumberFormat
import java.util.Locale

/** Formats an integer price into Ghana Cedi currency string (e.g. "GH₵ 4,800"). */
fun formatCedi(amount: Int): String =
    "GH₵ " + NumberFormat.getIntegerInstance(Locale.US).format(amount)

/** Helper to extract name initials (e.g. "Abena Darko" -> "AD"). */
fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() && it.first().isLetter() && !it.endsWith(".") }
        .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

/**
 * Custom Canvas-drawn vector house illustration component.
 * Renders a stylized gradient background with house, roof, and door paths.
 */
@Composable
fun HouseImage(color: Long, modifier: Modifier = Modifier, houseScale: Float = 0.62f) {
    val base = Color(color)
    Box(
        modifier.background(Brush.verticalGradient(listOf(lerp(base, Color.White, 0.18f), base)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val houseW = minOf(w, h * 1.3f) * houseScale
            val cx = w / 2f
            val bottom = h
            val wallTop = bottom - houseW * 0.55f
            val roofTop = bottom - houseW * 0.92f
            val house = Path().apply {
                moveTo(cx - houseW / 2f, bottom)
                lineTo(cx - houseW / 2f, wallTop)
                lineTo(cx, roofTop)
                lineTo(cx + houseW / 2f, wallTop)
                lineTo(cx + houseW / 2f, bottom)
                close()
            }
            drawPath(house, Color.White.copy(alpha = 0.5f))
            val doorW = houseW * 0.26f
            val doorH = houseW * 0.33f
            drawRect(base, topLeft = Offset(cx - doorW / 2f, bottom - doorH), size = Size(doorW, doorH))
        }
    }
}

/** Reusable tag pill component. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Reusable match score badge displaying AI match percentage (e.g., "96% Match"). */
@Composable
fun MatchBadge(score: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF2E7D32))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            "$score% Match",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
    }
}

/** Reusable rating star bar displaying numeric rating and review count. */
@Composable
fun RatingBar(rating: Double, modifier: Modifier = Modifier, reviewCount: Int = 0) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Star, "Rating", tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            String.format(Locale.US, "%.1f", rating),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
        if (reviewCount > 0) {
            Spacer(Modifier.width(2.dp))
            Text(
                "($reviewCount)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Reusable heart bookmark toggle button component. */
@Composable
fun HeartButton(saved: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 32.dp, onImage: Boolean = false) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .then(if (onImage) Modifier.background(Color.White.copy(alpha = 0.9f)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (saved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (saved) "Remove from saved" else "Save",
            tint = if (saved) Tan else if (onImage) Color(0xFF3B3433) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.6f),
        )
    }
}

/** Reusable location line with location icon. */
@Composable
fun LocationLine(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(
            text, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Reusable price display line with annual frequency label. */
@Composable
fun PriceLine(price: Int, big: Boolean = false) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            formatCedi(price),
            style = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            if (big) "  / academic year" else " / year",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = if (big) 4.dp else 2.dp),
        )
    }
}

fun Accommodation.walkText() = "$location, $walkMinutes min walk"
fun Accommodation.tagText() = if (type == "Room") occupancy else "$type · $occupancy"

/**
 * Standard Accommodation Row Item Component.
 * Displays photo thumbnail, match badge, title, rating stars, location, price, and save button.
 */
@Composable
fun ListingRow(
    item: Accommodation,
    matchScore: Int? = null,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                HouseImage(item.imageColor, Modifier.size(88.dp).clip(RoundedCornerShape(12.dp)))
                if (matchScore != null && matchScore >= 80) {
                    MatchBadge(matchScore, Modifier.align(Alignment.TopStart).padding(4.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    RatingBar(item.rating, reviewCount = item.reviewCount)
                }

                LocationLine(item.walkText())
                PriceLine(item.pricePerYear)
                Pill(item.tagText())
            }
            Spacer(Modifier.width(4.dp))
            HeartButton(item.isSaved, onToggleSave, Modifier.align(Alignment.Top))
        }
    }
}

/** Reusable selection chip component. */
@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) scheme.onPrimary else scheme.onSurface,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) scheme.primary else scheme.surface)
            .border(1.dp, if (selected) scheme.primary else scheme.outline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Reusable section heading label. */
@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Reusable empty state note component. */
@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        textAlign = TextAlign.Center,
    )
}

/** Reusable Dropdown Picker Field component. */
@Composable
fun <T> DropdownField(
    value: String,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .clickable { open = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.Outlined.KeyboardArrowDown, null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(label(option)) }, onClick = { onSelect(option); open = false })
            }
        }
    }
}
