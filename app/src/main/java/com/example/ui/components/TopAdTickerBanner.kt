package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ads.AppAdvertisement
import com.example.ads.adContentColorFor
import com.example.ads.parseAdColor
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

/**
 * Slim animated news-ticker style advertisement bar that slides smoothly down from the top.
 * Supports multiple ads one-by-one via horizontal swipe, auto-marquee title scrolling,
 * custom admin colors, dismiss button, and a full detail bottom sheet on tap.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TopAdTickerBanner(
    ads: List<AppAdvertisement>,
    onDismissAd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by remember { mutableStateOf(false) }
    var selectedAd by remember { mutableStateOf<AppAdvertisement?>(null) }

    LaunchedEffect(ads.isNotEmpty()) {
        if (ads.isNotEmpty()) {
            delay(180L)
            revealed = true
        } else {
            revealed = false
        }
    }

    AnimatedVisibility(
        visible = revealed && ads.isNotEmpty(),
        enter = slideInVertically(initialOffsetY = { -it }) + expandVertically() + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + shrinkVertically() + fadeOut(),
        modifier = modifier.fillMaxWidth(),
    ) {
        val pagerState = rememberPagerState(pageCount = { ads.size.coerceAtLeast(1) })
        val safePage = pagerState.currentPage.coerceIn(0, (ads.size - 1).coerceAtLeast(0))
        val currentAd = ads.getOrNull(safePage) ?: return@AnimatedVisibility
        val bgColor = remember(currentAd.colorHex) { parseAdColor(currentAd.colorHex) }
        val fgColor = remember(bgColor) { adContentColorFor(bgColor) }
        val isLightBg = fgColor != Color.White

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .testTag("top_ad_ticker_banner"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp),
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
                            .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp)
                            .testTag("top_ad_ticker_item_${ad.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = pageFg.copy(alpha = 0.18f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = "Announcement",
                                    tint = pageFg,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "AD",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = pageFg,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (ad.imageUrl.startsWith("https://")) {
                            AsyncImage(
                                model = ad.imageUrl,
                                contentDescription = ad.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                            )
                        }

                        Text(
                            text = ad.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            ),
                            color = pageFg,
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 900,
                                ),
                        )
                    }
                }

                if (ads.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 2.dp),
                    ) {
                        repeat(ads.size.coerceAtMost(6)) { idx ->
                            val active = idx == safePage
                            Box(
                                modifier = Modifier
                                    .size(if (active) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(fgColor.copy(alpha = if (active) 0.95f else 0.4f)),
                            )
                        }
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
                        contentDescription = "Dismiss advertisement",
                        tint = fgColor.copy(alpha = 0.92f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (isLightBg) {
                HorizontalDivider(
                    color = Color(0xFF0F172A).copy(alpha = 0.12f),
                    thickness = 0.5.dp,
                )
            }
        }
    }

    selectedAd?.let { ad ->
        val smile = SmileTheme.colors
        val accent = remember(ad.colorHex) { parseAdColor(ad.colorHex) }
        val accentFg = remember(accent) { adContentColorFor(accent) }

        ModalBottomSheet(
            onDismissRequest = { selectedAd = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = smile.cardSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("ad_detail_bottom_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = accentFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Advertisement",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accentFg,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { selectedAd = null },
                        modifier = Modifier.testTag("ad_detail_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            .background(smile.mutedPill),
                    )
                }

                Text(
                    text = ad.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 28.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = ad.description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 22.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (ad.sourceLabel.isNotBlank()) {
                    HorizontalDivider(color = smile.divider)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.mutedPill,
                        border = BorderStroke(0.5.dp, smile.divider),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "From: ${ad.sourceLabel}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
