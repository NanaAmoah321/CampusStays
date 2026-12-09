package com.campusstays.app.ui.components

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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusstays.app.R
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
 * Custom photo renderer component.
 * Renders real drawable photo resources when available, or falls back to a Canvas-drawn vector illustration.
 */
@Composable
fun HouseImage(
    color: Long,
    modifier: Modifier = Modifier,
    imageRes: Int = 0,
    type: String = "Hostel",
    sceneIndex: Int = 1,
    houseScale: Float = 0.62f,
    photoData: String = "",
) {
    val uploaded = remember(photoData) {
        if (photoData.isBlank()) null else runCatching {
            val bytes = android.util.Base64.decode(photoData, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let {
                it.asImageBitmap()
            }
        }.getOrNull()
    }
    if (uploaded != null) {
        Image(bitmap = uploaded, contentDescription = "Accommodation photo", contentScale = ContentScale.Crop, modifier = modifier)
        return
    }
    // Room stores resource IDs as integers, which can change between APK builds.
    // Only accept the known hostel photo drawables; never send an arbitrary stale ID
    // (such as a Google Sign-In nine-patch) to painterResource.
    val knownHostelPhotos = setOf(
        R.drawable.pentagon_hostels, R.drawable.tf_hostel,
        R.drawable.evandy_hostels_legon, R.drawable.bani_hall_hostel,
        R.drawable.gaza_hostel, R.drawable.evandy_hostel_knust,
        R.drawable.standard_hostel_kotei, R.drawable.valco_hall_hostel,
        R.drawable.ashesi_residence, R.drawable.dufie_hostel,
        R.drawable.upsa_hostel, R.drawable.korle_bu_hostel,
        R.drawable.bb_hostel
    )
    if (imageRes in knownHostelPhotos) {
        // Render real drawable image photo
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        // Fallback to Canvas vector illustration
        val base = Color(color)
        val accent = lerp(base, Color.White, 0.35f)

        Box(
            modifier.background(
                Brush.verticalGradient(
                    listOf(
                        lerp(base, Color.White, 0.22f),
                        base,
                        lerp(base, Color.Black, 0.2f)
                    )
                )
            )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val houseW = minOf(w, h * 1.3f) * houseScale
                val cx = w / 2f
                val bottom = h * 0.95f

                when {
                    type.equals("Apartment", ignoreCase = true) -> {
                        val wallTop = bottom - houseW * 0.75f
                        val buildingPath = Path().apply {
                            moveTo(cx - houseW / 2f, bottom)
                            lineTo(cx - houseW / 2f, wallTop)
                            lineTo(cx + houseW / 2f, wallTop)
                            lineTo(cx + houseW / 2f, bottom)
                            close()
                        }
                        drawPath(buildingPath, Color.White.copy(alpha = 0.45f))

                        val winW = houseW * 0.25f
                        val winH = houseW * 0.18f
                        drawRect(accent, topLeft = Offset(cx - houseW * 0.38f, wallTop + houseW * 0.1f), size = Size(winW, winH))
                        drawRect(accent, topLeft = Offset(cx + houseW * 0.12f, wallTop + houseW * 0.1f), size = Size(winW, winH))
                        drawRect(Color.White.copy(alpha = 0.6f), topLeft = Offset(cx - houseW * 0.42f, wallTop + houseW * 0.4f), size = Size(houseW * 0.84f, houseW * 0.06f))
                    }

                    type.equals("Room", ignoreCase = true) -> {
                        val wallTop = bottom - houseW * 0.5f
                        val roofTop = bottom - houseW * 0.82f
                        val house = Path().apply {
                            moveTo(cx - houseW * 0.45f, bottom)
                            lineTo(cx - houseW * 0.45f, wallTop)
                            lineTo(cx + houseW * 0.1f, roofTop)
                            lineTo(cx + houseW * 0.45f, wallTop)
                            lineTo(cx + houseW * 0.45f, bottom)
                            close()
                        }
                        drawPath(house, Color.White.copy(alpha = 0.5f))
                        val doorW = houseW * 0.22f
                        val doorH = houseW * 0.35f
                        drawRect(base, topLeft = Offset(cx - doorW / 2f, bottom - doorH), size = Size(doorW, doorH))
                    }

                    type.equals("Studio", ignoreCase = true) -> {
                        val wallTop = bottom - houseW * 0.6f
                        drawRect(Color.White.copy(alpha = 0.5f), topLeft = Offset(cx - houseW / 2f, wallTop), size = Size(houseW, bottom - wallTop))
                        val winW = houseW * 0.55f
                        val winH = houseW * 0.3f
                        drawRect(accent, topLeft = Offset(cx - winW / 2f, wallTop + houseW * 0.12f), size = Size(winW, winH))
                    }

                    else -> {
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

                        val winSize = houseW * 0.16f
                        drawRect(accent, topLeft = Offset(cx - houseW * 0.32f, wallTop + houseW * 0.1f), size = Size(winSize, winSize))
                        drawRect(accent, topLeft = Offset(cx + houseW * 0.16f, wallTop + houseW * 0.1f), size = Size(winSize, winSize))

                        val doorW = houseW * 0.24f
                        val doorH = houseW * 0.32f
                        drawRect(base, topLeft = Offset(cx - doorW / 2f, bottom - doorH), size = Size(doorW, doorH))
                    }
                }
            }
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
 * Displays photo thumbnail, match badge, title, rating stars, location, price, save button, and optional Compare checkbox.
 */
@Composable
fun ListingRow(
    item: Accommodation,
    matchScore: Int? = null,
    isCompared: Boolean = false,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleCompare: (() -> Unit)? = null,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (isCompared) 2.dp else 1.dp,
            if (isCompared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                HouseImage(item.imageColor, Modifier.size(88.dp).clip(RoundedCornerShape(12.dp)), imageRes = item.imageRes, type = item.type, photoData = item.photoData)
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
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.align(Alignment.Top)
            ) {
                HeartButton(item.isSaved, onToggleSave)
                if (onToggleCompare != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleCompare() }
                            .padding(2.dp)
                    ) {
                        Checkbox(
                            checked = isCompared,
                            onCheckedChange = { onToggleCompare() },
                            modifier = Modifier.scale(0.85f).size(20.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            "Compare",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Featured Card Component.
 * Compact horizontal card representation for featured listings with optional Compare checkbox.
 */
@Composable
fun FeaturedCard(
    a: Accommodation,
    isCompared: Boolean = false,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleCompare: (() -> Unit)? = null,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (isCompared) 2.dp else 1.dp,
            if (isCompared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.width(220.dp),
    ) {
        Box {
            HouseImage(a.imageColor, Modifier.fillMaxWidth().height(125.dp), imageRes = a.imageRes, type = a.type, photoData = a.photoData)
            HeartButton(a.isSaved, onToggleSave, Modifier.align(Alignment.TopEnd).padding(10.dp), onImage = true)
            if (onToggleCompare != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clickable { onToggleCompare() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = isCompared,
                            onCheckedChange = { onToggleCompare() },
                            modifier = Modifier.scale(0.8f).size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            "Compare",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF3B3433)
                        )
                    }
                }
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    a.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                RatingBar(a.rating)
            }
            LocationLine(a.walkText())
            PriceLine(a.pricePerYear)
        }
    }
}

/**
 * Floating bottom bar displayed when 2 or 3 accommodations are selected for comparison.
 */
@Composable
fun CompareFloatingBar(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Compare ($count Selected)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Icon(
                Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "Navigate to Compare screen",
                modifier = Modifier.size(22.dp)
            )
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
