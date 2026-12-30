package com.example.ui.screens.dreamguard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DreamQuizSet
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

@Composable
fun DreamQuizMode(
    onLoadQuizSet: (forceNew: Boolean, onResult: (Result<DreamQuizSet>) -> Unit) -> Unit,
    onMarkSetPlayed: (setId: String) -> Unit,
    onCompleteSession: (minutesSlept: Int, coinsEarned: Int, victory: Boolean) -> Unit,
    onExit: () -> Unit,
    hint5050Charges: Int = 2,
    shieldCharges: Int = 1,
    coinBoostCharges: Int = 0,
    onConsumePowerUp: (String) -> Boolean = { true },
    onOpenShop: () -> Unit = {},
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var quizSet by remember { mutableStateOf<DreamQuizSet?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var hp by remember { mutableIntStateOf(100) }
    var coinsEarned by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var shieldArmed by remember { mutableStateOf(false) }
    var shieldSavedLast by remember { mutableStateOf(false) }
    var coinBoostActive by remember { mutableStateOf(false) }
    var hiddenOptionIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var penaltyMinutes by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var rewardsSaved by remember { mutableStateOf(false) }

    fun loadBatch(forceNew: Boolean) {
        isLoading = true
        loadError = null
        currentIndex = 0
        selectedOption = null
        hp = 100
        coinsEarned = 0
        correctCount = 0
        streak = 0
        shieldArmed = false
        shieldSavedLast = false
        coinBoostActive = false
        hiddenOptionIndices = emptySet()
        elapsedSeconds = 0
        penaltyMinutes = 0
        finished = false
        rewardsSaved = false
        onLoadQuizSet(forceNew) { res ->
            isLoading = false
            res.onSuccess { set ->
                if (set.questions.isEmpty()) {
                    loadError = "The AI returned an empty batch. Tap Try Again to generate 20 fresh questions."
                    quizSet = null
                } else {
                    quizSet = set
                }
            }.onFailure { err ->
                loadError = err.message ?: "Unable to prepare questions right now."
            }
        }
    }

    LaunchedEffect(Unit) { loadBatch(forceNew = false) }

    LaunchedEffect(isLoading, finished) {
        if (isLoading || finished) return@LaunchedEffect
        while (!finished) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }

    val effectiveMinutes = remember(elapsedSeconds, correctCount, penaltyMinutes) {
        ((elapsedSeconds / 60) + (correctCount / 2) - penaltyMinutes).coerceAtLeast(0)
    }

    LaunchedEffect(finished, rewardsSaved) {
        if (finished && !rewardsSaved) {
            rewardsSaved = true
            quizSet?.let { onMarkSetPlayed(it.id) }
            onCompleteSession(
                effectiveMinutes.coerceAtLeast(if (hp > 0) 2 else 0),
                coinsEarned,
                hp > 0,
            )
        }
    }

    BackHandler {
        if (!rewardsSaved && (correctCount > 0 || coinsEarned > 0)) {
            onCompleteSession(effectiveMinutes, coinsEarned, false)
        }
        onExit()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (!rewardsSaved && (correctCount > 0 || coinsEarned > 0)) {
                            onCompleteSession(effectiveMinutes, coinsEarned, false)
                        }
                        onExit()
                    },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Games")
                }
                Column {
                    Text(
                        text = "Mind Quiz",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = quizSet?.title ?: "20 Unique Questions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = smile.amberSoft,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_dream_coin),
                        contentDescription = "Dream Coins",
                        modifier = Modifier.size(16.dp),
                    )
                    Text("+$coinsEarned", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        when {
            isLoading -> {
                // Uses bundled local loading_icon.gif
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AsyncImage(
                                model = R.drawable.loading_icon,
                                contentDescription = "Loading quiz questions",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            )
                            Text(
                                text = "Preparing 20 Fresh Questions…",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Fetching calm mind trivia shared for this round.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            loadError != null || quizSet == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = primary, modifier = Modifier.size(40.dp))
                            Text(
                                text = loadError ?: "Could not load quiz questions.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                            Button(onClick = { loadBatch(forceNew = true) }, shape = RoundedCornerShape(50)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Try Again")
                            }
                        }
                    }
                }
            }

            finished -> {
                val totalQ = quizSet!!.questions.size
                val isWin = hp > 0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, if (isWin) primary.copy(alpha = 0.4f) else Color(0xFFDC2626).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (isWin) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (isWin) Color(0xFF16A34A) else Color(0xFFDC2626),
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (isWin) "Quiz Cleared!" else "Monster Interrupted Sleep",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Score: $correctCount / $totalQ  •  +$coinsEarned Coins  •  +${effectiveMinutes}m Sleep",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onExit,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = { loadBatch(forceNew = true) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1.3f).height(48.dp),
                                ) {
                                    Text("New 20 Quiz")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val questions = quizSet!!.questions
                val q = questions[currentIndex.coerceIn(0, questions.lastIndex)]
                val answered = selectedOption != null
                val progress = (currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1).toFloat()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Progress & HP Bars + Streak / 50-50 Hint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Q ${currentIndex + 1}/${questions.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            if (streak >= 2) {
                                Surface(shape = RoundedCornerShape(50), color = smile.amberSoft) {
                                    Text(
                                        text = "${streak}x Streak",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = smile.amberIcon,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "HP $hp%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hp > 40) Color(0xFF16A34A) else Color(0xFFDC2626),
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = smile.mutedPill,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenShop() }
                                    .testTag("dream_quiz_open_shop"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.ShoppingBag, contentDescription = "Open Shop", tint = primary, modifier = Modifier.size(13.dp))
                                    Text("Shop", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = primary)
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = primary,
                        trackColor = smile.mutedPill,
                    )
                    LinearProgressIndicator(
                        progress = { (hp / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = if (hp > 40) Color(0xFF22C55E) else Color(0xFFDC2626),
                        trackColor = smile.mutedPill,
                    )

                    // Real Shop Power-Up Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val canUseHint = !answered && hint5050Charges > 0 && hiddenOptionIndices.isEmpty()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (canUseHint) Color(0xFF4F46E5).copy(alpha = 0.14f) else smile.mutedPill.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (canUseHint) Color(0xFF4F46E5).copy(alpha = 0.4f) else smile.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = canUseHint) {
                                    if (onConsumePowerUp("hint5050")) {
                                        val wrong = (0..3).filter { it != q.correctIndex }.shuffled().take(2)
                                        hiddenOptionIndices = wrong.toSet()
                                    }
                                }
                                .testTag("dream_quiz_hint_5050"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = "50/50 Hint", tint = Color(0xFF4F46E5), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("50/50 ($hint5050Charges)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                        }
                        val canArmShield = !shieldArmed && shieldCharges > 0
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (shieldArmed) Color(0xFF0EA5E9).copy(alpha = 0.24f) else smile.mutedPill.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (shieldArmed || canArmShield) Color(0xFF0EA5E9).copy(alpha = 0.45f) else smile.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = canArmShield) {
                                    if (onConsumePowerUp("shield")) {
                                        shieldArmed = true
                                    }
                                }
                                .testTag("dream_quiz_shield_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = "Sleep Shield", tint = Color(0xFF0EA5E9), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (shieldArmed) "Shield ON" else "Shield ($shieldCharges)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (shieldArmed) Color(0xFF0EA5E9) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                        val canBoostCoins = !coinBoostActive && coinBoostCharges > 0
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (coinBoostActive) Color(0xFFD97706).copy(alpha = 0.22f) else smile.mutedPill.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (coinBoostActive || canBoostCoins) Color(0xFFD97706).copy(alpha = 0.45f) else smile.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = canBoostCoins) {
                                    if (onConsumePowerUp("coinBoost")) {
                                        coinBoostActive = true
                                    }
                                }
                                .testTag("dream_quiz_coin_boost_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Coin Boost", tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (coinBoostActive) "+50% ON" else "x1.5 ($coinBoostCharges)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (coinBoostActive) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Question Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp,
                            ),
                            modifier = Modifier.padding(20.dp),
                        )
                    }

                    // 4 Answer Buttons
                    q.options.forEachIndexed { idx, option ->
                        if (idx in hiddenOptionIndices) return@forEachIndexed
                        val isCorrect = idx == q.correctIndex
                        val isSelected = selectedOption == idx
                        val bgColor = when {
                            !answered -> smile.cardSurface
                            isCorrect -> Color(0xFF16A34A).copy(alpha = 0.16f)
                            isSelected && !isCorrect -> Color(0xFFDC2626).copy(alpha = 0.16f)
                            else -> smile.cardSurface.copy(alpha = 0.65f)
                        }
                        val borderColor = when {
                            !answered -> smile.divider
                            isCorrect -> Color(0xFF16A34A)
                            isSelected && !isCorrect -> Color(0xFFDC2626)
                            else -> smile.divider
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(1.4.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !answered) {
                                    selectedOption = idx
                                    shieldSavedLast = false
                                    if (idx == q.correctIndex) {
                                        correctCount += 1
                                        streak += 1
                                        val base = 12 + (streak.coerceAtMost(4) - 1) * 3
                                        coinsEarned += if (coinBoostActive) (base * 3) / 2 else base
                                    } else if (shieldArmed) {
                                        shieldArmed = false
                                        shieldSavedLast = true
                                    } else {
                                        streak = 0
                                        hp = (hp - 20).coerceAtLeast(0)
                                        penaltyMinutes += 1
                                    }
                                }
                                .testTag("dream_quiz_option_$idx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = borderColor.copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = ('A' + idx).toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (answered && (isCorrect || isSelected)) borderColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    )
                                }
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = answered) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selectedOption == q.correctIndex) {
                                    Color(0xFF16A34A).copy(alpha = 0.12f)
                                } else {
                                    Color(0xFFDC2626).copy(alpha = 0.12f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = buildString {
                                        if (selectedOption == q.correctIndex) {
                                            val gained = 12 + (streak.coerceAtMost(4) - 1) * 3
                                            val totalGained = if (coinBoostActive) (gained * 3) / 2 else gained
                                            append("Correct! +$totalGained Coins. ")
                                        } else if (shieldSavedLast) {
                                            append("Sleep Shield blocked the hit! Streak kept. ")
                                        } else {
                                            append("Monster struck! -20% Sleep Shield. ")
                                        }
                                        if (q.explanation.isNotBlank()) append(q.explanation)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }

                            Button(
                                onClick = {
                                    if (hp <= 0 || currentIndex >= questions.lastIndex) {
                                        finished = true
                                    } else {
                                        currentIndex += 1
                                        selectedOption = null
                                        hiddenOptionIndices = emptySet()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(
                                    text = when {
                                        hp <= 0 -> "See Results"
                                        currentIndex >= questions.lastIndex -> "Finish Quiz"
                                        else -> "Next Question"
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
