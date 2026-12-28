package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AnimatedBundledOrRemoteGif
import com.example.ui.theme.SmileTheme
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class SkyLanternEntry(
    val id: String,
    val text: String,
    val category: String, // let_go, gratitude, intention, dua
    val createdAtMs: Long,
    val peaceFound: Boolean = false,
)

private enum class LanternCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val accentHex: Long,
    val softHex: Long,
) {
    LET_GO("let_go", "Let Go of Worry", "Let Go", 0xFFD97706, 0xFFFEF3C7),
    GRATITUDE("gratitude", "Gratitude", "Gratitude", 0xFF0D9488, 0xFFCCFBF1),
    INTENTION("intention", "Tomorrow", "Tomorrow", 0xFF4F46E5, 0xFFE0E7FF),
    DUA("dua", "Night Dua", "Night Dua", 0xFFDB2777, 0xFFFCE7F3);

    companion object {
        fun byId(id: String?): LanternCategory = entries.firstOrNull { it.id == id } ?: LET_GO
    }
}

fun parseSkyLanternEntries(json: String): List<SkyLanternEntry> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val text = o.optString("text").trim()
                if (text.isEmpty()) continue
                add(
                    SkyLanternEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = text,
                        category = o.optString("category", o.optString("kind", "let_go")),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                        peaceFound = o.optBoolean("peaceFound", false),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun encodeSkyLanternEntries(items: List<SkyLanternEntry>): String {
    val arr = JSONArray()
    items.take(60).forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("category", item.category)
                put("createdAtMs", item.createdAtMs)
                put("peaceFound", item.peaceFound)
            },
        )
    }
    return arr.toString()
}

private val LANTERN_PROMPTS = mapOf(
    "let_go" to "Release a heavy thought so it doesn't follow you to sleep…",
    "gratitude" to "Write one quiet blessing you want to remember tonight…",
    "intention" to "Set one gentle intention for tomorrow morning…",
    "dua" to "Write a peaceful night prayer or wish for someone…",
)

@Composable
fun SkyLanternsScreen(
    savedLanternsJson: String,
    onSaveLanternsJson: (String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val smile = SmileTheme.colors
    val inkPrimary = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) Color(0xFFA3A3A3) else Color(0xFF606060)
    val surfaceSubtle = if (smile.isNight) Color(0xFF1F1F1F) else Color(0xFFF4F4F5)
    val accentBg = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White

    var lanterns by remember(savedLanternsJson) {
        mutableStateOf(parseSkyLanternEntries(savedLanternsJson))
    }
    var thought by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(LanternCategory.LET_GO) }
    var activeFilter by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLantern by remember { mutableStateOf<SkyLanternEntry?>(null) }
    var launchProgress by remember { mutableFloatStateOf(-1f) } // 0..1 when releasing hero lantern

    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    timeSec += dt
                    if (launchProgress >= 0f) {
                        launchProgress += dt / 3.8f
                        if (launchProgress >= 1f) launchProgress = -1f
                    }
                }
                lastNs = ns
            }
        }
    }

    val filteredLanterns = remember(lanterns, activeFilter, searchQuery) {
        lanterns.filter { item ->
            val matchFilter = when (activeFilter) {
                "all" -> true
                "peace" -> item.peaceFound
                else -> item.category == activeFilter
            }
            val matchSearch = searchQuery.isBlank() || item.text.contains(searchQuery, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    val peaceCount = remember(lanterns) { lanterns.count { it.peaceFound } }
    val gratitudeCount = remember(lanterns) { lanterns.count { it.category == "gratitude" } }
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    fun persist(next: List<SkyLanternEntry>) {
        lanterns = next
        onSaveLanternsJson(encodeSkyLanternEntries(next))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("sky_lanterns_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Crisp Top Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = smile.mutedPill,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("sky_lanterns_back_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sky Lanterns",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Release worries into your private night sky",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = surfaceSubtle,
                    border = BorderStroke(0.8.dp, smile.divider),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = inkPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${lanterns.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = inkPrimary,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Interactive Floating Lantern Sky (uses user's REAL animated lantern GIF!)
                item(key = "sky_hero") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF0B132B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(268.dp),
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val skyW = constraints.maxWidth.toFloat()
                            val skyH = constraints.maxHeight.toFloat()

                            Image(
                                painter = painterResource(id = R.drawable.img_wall_starlight),
                                contentDescription = "Twilight night sky",
                                contentScale = ContentScale.Crop,
                                alpha = 0.65f,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF070D21).copy(alpha = 0.62f),
                                                Color(0xFF0F1B3D).copy(alpha = 0.25f),
                                                Color(0xFF070D21).copy(alpha = 0.80f),
                                            ),
                                        ),
                                    ),
                            )

                            // Gentle twinkling stars
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                for (i in 0 until 26) {
                                    val sx = size.width * ((i * 0.137f + 0.03f) % 0.94f + 0.03f)
                                    val sy = size.height * ((i * 0.097f) % 0.72f + 0.04f)
                                    val tw = 0.3f + 0.7f * ((sin(timeSec * (1.1f + (i % 3) * 0.45f) + i * 2.1f) + 1f) * 0.5f)
                                    drawCircle(
                                        color = Color(0xFFFDE68A).copy(alpha = tw * 0.58f),
                                        radius = (1.2f + (i % 2) * 0.8f).dp.toPx(),
                                        center = Offset(sx, sy),
                                    )
                                }
                            }

                            // Interactive Floating User Lanterns (real GIF floating gently — tap any lantern to read!)
                            val skyItems = lanterns.take(6)
                            if (skyItems.isEmpty() && launchProgress < 0f) {
                                // Show one calm welcoming floating lantern in center when sky is empty
                                val bobY = sin(timeSec * 1.4f) * 10f
                                val swayRot = sin(timeSec * 1.0f) * 4.5f
                                AnimatedBundledOrRemoteGif(
                                    drawableName = "anim_sky_lantern",
                                    fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMB67r840p6d9ErxLCBP8JWK5f1GiwAeRYqT4",
                                    contentDescription = "Floating sky lantern",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(116.dp)
                                        .align(Alignment.Center)
                                        .offset { IntOffset(0, bobY.roundToInt() - 18) }
                                        .graphicsLayer { rotationZ = swayRot },
                                )
                            } else {
                                skyItems.forEachIndexed { idx, entry ->
                                    val xBase = 0.08f + (idx * 0.16f) % 0.72f
                                    val driftSpeed = 0.045f + (idx % 3) * 0.014f
                                    val cycle = (timeSec * driftSpeed + idx * 0.18f) % 1f
                                    val lx = skyW * xBase + sin(timeSec * 0.9f + idx * 1.9f) * 26f
                                    val ly = skyH * (0.82f - cycle * 0.86f)
                                    val sizeDp = (64 + (idx % 3) * 14).dp
                                    val sway = sin(timeSec * 1.2f + idx * 1.5f) * 5.5f
                                    val alpha = when {
                                        cycle < 0.12f -> cycle / 0.12f
                                        cycle > 0.86f -> (1f - cycle) / 0.14f
                                        else -> 1f
                                    }.coerceIn(0.2f, 1f)

                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                                            .size(sizeDp)
                                            .graphicsLayer {
                                                rotationZ = sway
                                                this.alpha = alpha
                                            }
                                            .clip(CircleShape)
                                            .clickable { selectedLantern = entry },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AnimatedBundledOrRemoteGif(
                                            drawableName = "anim_sky_lantern",
                                            fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMB67r840p6d9ErxLCBP8JWK5f1GiwAeRYqT4",
                                            contentDescription = "Tap to read lantern: ${entry.text}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }

                            // Freshly Released Hero Lantern Launch Animation
                            androidx.compose.animation.AnimatedVisibility(
                                visible = launchProgress >= 0f,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                val p = launchProgress.coerceIn(0f, 1f)
                                val heroHalfPx = with(LocalDensity.current) { 55.dp.toPx() }
                                val lx = skyW * 0.5f - heroHalfPx + sin(p * PI * 3.0).toFloat() * 34f
                                val ly = skyH * (0.78f - p * 0.96f)
                                val scale = 1.22f - p * 0.45f
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                                        .size(110.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            rotationZ = sin(p * PI * 4.0).toFloat() * 7f
                                            alpha = (1f - (p - 0.78f).coerceAtLeast(0f) / 0.22f).coerceIn(0f, 1f)
                                        },
                                ) {
                                    AnimatedBundledOrRemoteGif(
                                        drawableName = "anim_sky_lantern",
                                        fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMB67r840p6d9ErxLCBP8JWK5f1GiwAeRYqT4",
                                        contentDescription = "Newly released lantern",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            // Bottom clean overlay info bar (no cramped or clipped text!)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (lanterns.isEmpty()) "Your Sky Is Quiet Tonight" else "Tap Any Floating Lantern to Read",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                                Text(
                                    text = if (lanterns.isEmpty()) {
                                        "Write a worry or gratitude below to launch your first lantern."
                                    } else {
                                        "${lanterns.size} released · $peaceCount peace found · private to this account"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                            }
                        }
                    }
                }

                // Real Stats Strip
                item(key = "lantern_stats") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LanternStatPill(
                            label = "Released",
                            value = "${lanterns.size}",
                            tint = inkPrimary,
                            bg = surfaceSubtle,
                            modifier = Modifier.weight(1f),
                        )
                        LanternStatPill(
                            label = "Gratitudes",
                            value = "$gratitudeCount",
                            tint = inkPrimary,
                            bg = surfaceSubtle,
                            modifier = Modifier.weight(1f),
                        )
                        LanternStatPill(
                            label = "Peace Found",
                            value = "$peaceCount",
                            tint = inkPrimary,
                            bg = surfaceSubtle,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Clean Compose Card (White / Adaptive Card Surface)
                item(key = "lantern_composer") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(surfaceSubtle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = inkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Launch a New Lantern",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                    )
                                    Text(
                                        text = "Choose a mood, write a line, and let it float away",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = inkSecondary,
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(LanternCategory.entries) { cat ->
                                    val chosen = selectedCategory == cat
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (chosen) accentBg else surfaceSubtle,
                                        border = BorderStroke(1.dp, if (chosen) accentBg else smile.divider),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { selectedCategory = cat },
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = cat.shortLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (chosen) accentFg else inkSecondary,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = thought,
                                onValueChange = { if (it.length <= 200) thought = it },
                                placeholder = {
                                    Text(LANTERN_PROMPTS[selectedCategory.id] ?: "Write your thought…")
                                },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = inkPrimary,
                                    unfocusedBorderColor = smile.divider,
                                ),
                                supportingText = {
                                    Text(
                                        text = "${thought.length}/200",
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.End,
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lantern_thought_input"),
                            )

                            Button(
                                onClick = {
                                    val trimmed = thought.trim()
                                    if (trimmed.isNotEmpty()) {
                                        val entry = SkyLanternEntry(
                                            id = UUID.randomUUID().toString(),
                                            text = trimmed,
                                            category = selectedCategory.id,
                                            createdAtMs = System.currentTimeMillis(),
                                            peaceFound = false,
                                        )
                                        launchProgress = 0f
                                        thought = ""
                                        persist((listOf(entry) + lanterns).take(60))
                                        onStatusMessage("Lantern released gently into your sky.")
                                    }
                                },
                                enabled = thought.isNotBlank(),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentBg,
                                    contentColor = accentFg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("release_lantern_button"),
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Release Into the Sky", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Filter & Search Archive Section
                item(key = "archive_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Lantern Archive",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${filteredLanterns.size} shown",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (lanterns.size >= 3) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search your released thoughts…") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = inkPrimary,
                                    unfocusedBorderColor = smile.divider,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf("all" to "All", "peace" to "Peace Found") +
                                LanternCategory.entries.map { it.id to it.shortLabel }
                            items(filters) { (id, label) ->
                                val chosen = activeFilter == id
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (chosen) accentBg else smile.cardSurface,
                                    border = BorderStroke(1.dp, if (chosen) accentBg else smile.divider),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { activeFilter = id },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (chosen) accentFg else inkSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredLanterns.isEmpty()) {
                    item(key = "archive_empty") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (lanterns.isEmpty()) "No lanterns released yet" else "No matching lanterns",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (lanterns.isEmpty()) {
                                        "Each lantern stays private to your account and floats gently in the sky above."
                                    } else {
                                        "Try another filter or clear your search."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    items(filteredLanterns, key = { it.id }) { entry ->
                        val cat = LanternCategory.byId(entry.category)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = smile.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (entry.peaceFound) inkPrimary.copy(alpha = 0.45f) else smile.divider,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedLantern = entry },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF0F0F0F),
                                    modifier = Modifier.size(50.dp),
                                ) {
                                    AnimatedBundledOrRemoteGif(
                                        drawableName = "anim_sky_lantern",
                                        fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMB67r840p6d9ErxLCBP8JWK5f1GiwAeRYqT4",
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.padding(3.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = surfaceSubtle,
                                            border = BorderStroke(0.6.dp, smile.divider),
                                        ) {
                                            Text(
                                                text = cat.shortLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                ),
                                                color = inkPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                        if (entry.peaceFound) {
                                            Icon(
                                                Icons.Rounded.Verified,
                                                contentDescription = "Peace found",
                                                tint = inkPrimary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = dateFmt.format(Date(entry.createdAtMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val next = lanterns.map {
                                            if (it.id == entry.id) it.copy(peaceFound = !it.peaceFound) else it
                                        }
                                        persist(next)
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (entry.peaceFound) Icons.Rounded.CheckCircle else Icons.Rounded.Favorite,
                                        contentDescription = if (entry.peaceFound) "Mark pending" else "Mark peace found",
                                        tint = if (entry.peaceFound) inkPrimary else inkSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail dialog when user taps a floating lantern or archive card
    selectedLantern?.let { current ->
        val cat = LanternCategory.byId(current.category)
        AlertDialog(
            onDismissRequest = { selectedLantern = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0E1730),
                        modifier = Modifier.size(44.dp),
                    ) {
                        AnimatedBundledOrRemoteGif(
                            drawableName = "anim_sky_lantern",
                            fallbackUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMB67r840p6d9ErxLCBP8JWK5f1GiwAeRYqT4",
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(2.dp),
                        )
                    }
                    Column {
                        Text(cat.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            dateFmt.format(Date(current.createdAtMs)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = current.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (current.peaceFound) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = surfaceSubtle,
                            border = BorderStroke(0.6.dp, smile.divider),
                        ) {
                            Text(
                                text = "Marked as Peace Found",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = inkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentBg,
                        contentColor = accentFg,
                    ),
                    onClick = {
                        val toggled = !current.peaceFound
                        persist(lanterns.map { if (it.id == current.id) it.copy(peaceFound = toggled) else it })
                        selectedLantern = null
                        onStatusMessage(if (toggled) "Marked as Peace Found." else "Moved back to active sky.")
                    },
                ) {
                    Text(if (current.peaceFound) "Unmark" else "Peace Found")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            persist(lanterns.filterNot { it.id == current.id })
                            selectedLantern = null
                            onStatusMessage("Lantern removed.")
                        },
                    ) {
                        Text("Delete", color = smile.alertBadge)
                    }
                    TextButton(onClick = { selectedLantern = null }) {
                        Text("Close", color = inkPrimary)
                    }
                }
            },
        )
    }
}

@Composable
private fun LanternStatPill(
    label: String,
    value: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, smile.divider),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = tint,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
