package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ads.AppAdvertisement
import com.example.ads.adContentColorFor
import com.example.ads.adRouteDisplayLabel
import com.example.ads.parseAdColor
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

private val URL_REGEX = Regex("https?://[^\\s]+")

/**
 * Clean, standard announcement card strip placed inside the Home scrollable feed
 * so it scrolls away naturally instead of sticking over content.
 * Tapping opens a refined detail bottom sheet with clickable links and optional in-app page navigation.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TopAdTickerBanner(
    ads: List<AppAdvertisement>,
    onDismissAd: (String) -> Unit,
    onOpenRoute: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isNight = SmileTheme.colors.isNight
    val cardBorder = if (isNight) Color(0xFF28282D) else Color(0xFFE6E6EA)
    var revealed by remember { mutableStateOf(false) }
    var selectedAd by remember { mutableStateOf<AppAdvertisement?>(null) }

    LaunchedEffect(ads.isNotEmpty()) {
        if (ads.isNotEmpty()) {
            delay(120L)
            revealed = true
        } else {
            revealed = false
        }
    }

    AnimatedVisibility(
        visible = revealed && ads.isNotEmpty(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier.fillMaxWidth(),
    ) {
        val pagerState = rememberPagerState(pageCount = { ads.size.coerceAtLeast(1) })
        val safePage = pagerState.currentPage.coerceIn(0, (ads.size - 1).coerceAtLeast(0))
        val currentAd = ads.getOrNull(safePage) ?: return@AnimatedVisibility
        val bgColor = remember(currentAd.colorHex) { parseAdColor(currentAd.colorHex) }
        val fgColor = remember(bgColor) { adContentColorFor(bgColor) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                border = BorderStroke(1.dp, cardBorder.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top_ad_ticker_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f),
                    ) { pageIndex ->
                        val ad = ads.getOrNull(pageIndex) ?: return@HorizontalPager
                        val pageBg = remember(ad.colorHex) { parseAdColor(ad.colorHex) }
                        val pageFg = remember(pageBg) { adContentColorFor(pageBg) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pageBg)
                                .clickable { selectedAd = ad }
                                .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp)
                                .testTag("top_ad_ticker_item_${ad.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            if (ad.imageUrl.startsWith("https://")) {
                                AsyncImage(
                                    model = ad.imageUrl,
                                    contentDescription = ad.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(pageFg.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = "Announcement",
                                        tint = pageFg,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "AD",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = pageFg.copy(alpha = 0.72f),
                                        maxLines = 1,
                                    )
                                    if (ad.sourceLabel.isNotBlank()) {
                                        Text(
                                            text = "• ${ad.sourceLabel}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = pageFg.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Text(
                                    text = ad.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    ),
                                    color = pageFg,
                                    maxLines = 1,
                                    modifier = Modifier.basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        initialDelayMillis = 1200,
                                    ),
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = pageFg.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { onDismissAd(currentAd.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_ad_ticker_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss announcement",
                            tint = fgColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            if (ads.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(ads.size.coerceAtMost(6)) { idx ->
                        val active = idx == safePage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (active) 16.dp else 5.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isNight) {
                                        Color.White.copy(alpha = if (active) 0.9f else 0.25f)
                                    } else {
                                        Color(0xFF0F0F12).copy(alpha = if (active) 0.85f else 0.2f)
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }

    selectedAd?.let { ad ->
        val sheetBg = if (isNight) Color(0xFF141417) else Color.White
        val pill = if (isNight) Color(0xFF222226) else Color(0xFFF3F3F5)
        val ink = if (isNight) Color.White else Color(0xFF0F0F12)
        val muted = if (isNight) Color(0xFF9E9EA6) else Color(0xFF6B6B73)
        val divider = if (isNight) Color(0xFF2A2A2F) else Color(0xFFE6E6EA)
        val accentBg = if (isNight) Color.White else Color(0xFF0F0F12)
        val accentFg = if (isNight) Color(0xFF0F0F12) else Color.White

        val handleLink: (String) -> Unit = { target ->
            val clean = target.trim()
            if (clean.startsWith("https://") || clean.startsWith("http://")) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
                }
            } else if (clean.isNotBlank()) {
                selectedAd = null
                onOpenRoute(clean)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { selectedAd = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sheetBg,
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .testTag("ad_detail_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pill,
                        border = BorderStroke(1.dp, divider),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = ink,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "AD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = ink,
                            )
                        }
                    }
                    if (ad.sourceLabel.isNotBlank()) {
                        Text(
                            text = ad.sourceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { selectedAd = null },
                        modifier = Modifier.testTag("ad_detail_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = ink,
                        )
                    }
                }

                if (ad.imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = ad.imageUrl,
                        contentDescription = ad.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(pill),
                    )
                }

                Text(
                    text = ad.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 29.sp,
                    ),
                    color = ink,
                )

                // Description with auto-detected clickable URLs
                val annotated = remember(ad.description, ink) {
                    buildAnnotatedString {
                        append(ad.description)
                        URL_REGEX.findAll(ad.description).forEach { m ->
                            addStyle(
                                style = SpanStyle(
                                    color = ink,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline,
                                ),
                                start = m.range.first,
                                end = m.range.last + 1,
                            )
                            addStringAnnotation(
                                tag = "URL",
                                annotation = m.value,
                                start = m.range.first,
                                end = m.range.last + 1,
                            )
                        }
                    }
                }
                ClickableText(
                    text = annotated,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = muted,
                        lineHeight = 23.sp,
                    ),
                    onClick = { offset ->
                        annotated.getStringAnnotations(tag = "URL", start = offset, end = offset)
                            .firstOrNull()?.let { ann ->
                                handleLink(ann.item)
                            }
                    },
                )

                if (ad.actionRoute.isNotBlank()) {
                    HorizontalDivider(color = divider)
                    val isExternal = ad.actionRoute.startsWith("https://") || ad.actionRoute.startsWith("http://")
                    val buttonText = ad.actionLabel.ifBlank { adRouteDisplayLabel(ad.actionRoute) }.ifBlank { "Open" }
                    Button(
                        onClick = { handleLink(ad.actionRoute) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBg,
                            contentColor = accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ad_detail_action_button"),
                    ) {
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isExternal) Icons.AutoMirrored.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
