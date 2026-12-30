package com.example.screentime

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.ui.theme.SmilesleepTheme

class ScreenTimeLimitActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val appName = intent?.getStringExtra(EXTRA_APP_NAME).orEmpty().ifBlank { "this app" }
        val limitMin = intent?.getIntExtra(EXTRA_LIMIT_MINUTES, 0) ?: 0
        val usedMs = intent?.getLongExtra(EXTRA_USED_MILLIS, 0L) ?: 0L

        val graceEnabled = ScreenTimeRepository.isGraceExtendEnabled(this)
        val graceMinutes = ScreenTimeRepository.getGraceExtendMinutes(this)

        setContent {
            SmilesleepTheme {
                BackHandler {
                    goHome()
                }
                ScreenTimeLimitContent(
                    packageName = pkg,
                    appName = appName,
                    limitMinutes = limitMin,
                    usedMillis = usedMs,
                    graceEnabled = graceEnabled,
                    graceMinutes = graceMinutes,
                    onGoHome = { goHome() },
                    onExtendGrace = {
                        if (pkg.isNotBlank() && graceEnabled) {
                            ScreenTimeRepository.grantGraceMinutes(this, pkg, graceMinutes)
                        }
                        finish()
                    },
                )
            }
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(home) }
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_pkg_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_LIMIT_MINUTES = "extra_limit_minutes"
        const val EXTRA_USED_MILLIS = "extra_used_millis"

        fun launch(
            context: Context,
            packageName: String,
            appName: String,
            limitMinutes: Int,
            usedMillis: Long,
        ) {
            val intent = Intent(context, ScreenTimeLimitActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_APP_NAME, appName)
                putExtra(EXTRA_LIMIT_MINUTES, limitMinutes)
                putExtra(EXTRA_USED_MILLIS, usedMillis)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}

@Composable
private fun ScreenTimeLimitContent(
    packageName: String,
    appName: String,
    limitMinutes: Int,
    usedMillis: Long,
    graceEnabled: Boolean,
    graceMinutes: Int,
    onGoHome: () -> Unit,
    onExtendGrace: () -> Unit,
) {
    val context = LocalContext.current
    val appBitmap = remember(packageName) {
        if (packageName.isBlank()) null
        else runCatching {
            ScreenTimeRepository.resolveAppIcon(context, packageName)?.toBitmap(128, 128)?.asImageBitmap()
        }.getOrNull()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp)
            .testTag("screen_time_limit_block_screen"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier.size(84.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (appBitmap != null) {
                        Image(
                            bitmap = appBitmap,
                            contentDescription = appName,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.HourglassBottom,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
                Text(
                    text = "DAILY LIMIT REACHED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Text(
                text = "You reached your screen time limit for $appName",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "Used ${ScreenTimeRepository.formatDurationCompact(usedMillis)} today of your ${ScreenTimeRepository.formatDurationCompact(limitMinutes * 60_000L)} daily limit.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.68f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onGoHome,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0A0A0C),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("screen_time_limit_go_home_btn"),
            ) {
                Text("Go Home", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }

            if (graceEnabled) {
                OutlinedButton(
                    onClick = onExtendGrace,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("screen_time_limit_extend_btn"),
                ) {
                    Text(
                        text = "Allow $graceMinutes More Minute${if (graceMinutes == 1) "" else "s"}",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
