package com.example.smartcontrols

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * True stealth guard for Vault-hidden apps.
 * NEVER mentions "Smilesleep", "Vault", or "Hidden".
 * Supports Silent Home Exit, Fake System "App isn't available" popup, or direct blank Passcode prompt.
 */
class SmartVaultHiddenGuardActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Block screenshots & blank out Recents preview
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )

        val targetPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val vaultCfg = SmartVaultPrefs.load(this)

        when (vaultCfg.hiddenAppCoverMode) {
            HiddenAppCoverMode.SILENT_HOME -> {
                goHomeSilent()
                return
            }
            HiddenAppCoverMode.PASSCODE -> {
                val lockIntent = Intent(this, AppLockActivity::class.java).apply {
                    putExtra(AppLockActivity.EXTRA_TARGET_PACKAGE, targetPackage)
                    putExtra(AppLockActivity.EXTRA_VAULT_APP_LAUNCH, true)
                }
                startActivity(lockIntent)
                finishAndRemoveTask()
                return
            }
            HiddenAppCoverMode.FAKE_UNAVAILABLE -> {
                setContent {
                    BackHandler { goHomeSilent() }
                    MaterialTheme {
                        FakeAppUnavailableScreen(onDismiss = { goHomeSilent() })
                    }
                }
            }
        }
    }

    private fun goHomeSilent() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        runCatching { startActivity(home) }
        overridePendingTransition(0, 0)
        finishAndRemoveTask()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_hidden_target_package"
    }
}

@Composable
private fun FakeAppUnavailableScreen(
    onDismiss: () -> Unit,
) {
    Surface(
        color = Color.Black,
        modifier = Modifier
            .fillMaxSize()
            .testTag("vault_hidden_guard_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1F1F1F),
                modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "App isn't available",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = "This application is currently disabled or unavailable on this device.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color(0xFFBDBDBD),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0F0F0F),
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("vault_guard_home_button"),
                        ) {
                            Text("OK", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
