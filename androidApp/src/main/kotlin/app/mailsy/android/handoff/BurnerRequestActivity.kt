package app.mailsy.android.handoff

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.android.theme.MailsyTideTheme
import app.mailsy.shared.vm.InboxViewModel
import org.koin.android.ext.android.inject

/**
 * Another app (Drift's "Burner Email") asking for a fresh address, the way a camera app is asked
 * for a photo: started for a result, it asks the person first, then hands back only the address.
 * The burner's password and token never leave Mailsy, and the mail lands in Mailsy's inbox.
 *
 * Request: action [ACTION_NEW_BURNER], optional [EXTRA_LABEL] (what it's for, e.g. the site).
 * Result: [Activity.RESULT_OK] with [EXTRA_ADDRESS], or [Activity.RESULT_CANCELED].
 * Only an app that started it for a result gets an answer; anything else is turned away.
 */
class BurnerRequestActivity : ComponentActivity() {
    private val viewModel: InboxViewModel by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val caller = callingActivity?.packageName
        if (caller == null || caller == packageName) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val appName = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(caller, 0)).toString()
        }.getOrDefault(caller)
        val label = intent.getStringExtra(EXTRA_LABEL)?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            MailsyTideTheme(themeMode = state.themeMode) {
                RequestSheet(
                    appName = appName,
                    label = label,
                    onCreate = { onDone ->
                        viewModel.createBurnerForApp(label) { address, error ->
                            if (address != null) {
                                setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_ADDRESS, address))
                                finish()
                            } else {
                                onDone(error)
                            }
                        }
                    },
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        const val ACTION_NEW_BURNER = "app.mailsy.action.NEW_BURNER"
        const val EXTRA_LABEL = "app.mailsy.extra.LABEL"
        const val EXTRA_ADDRESS = "app.mailsy.extra.ADDRESS"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestSheet(
    appName: String,
    label: String?,
    onCreate: (onDone: (error: String?) -> Unit) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalTidePalette.current
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(
        onDismissRequest = { if (!working) onCancel() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surfaceCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (label != null) "New burner for $label?" else "New burner?",
                color = palette.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$appName asked for a fresh address. It gets the address only; the mail arrives here in Mailsy, codes and all.",
                color = palette.textSecondary,
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
            )
            error?.let {
                Text(text = it, color = palette.destructiveText, fontSize = 14.sp, lineHeight = 20.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            SheetButton(
                text = if (error != null) "Try Again" else "Create Burner",
                background = palette.accent,
                content = palette.onAccent,
                working = working,
            ) {
                working = true
                error = null
                onCreate { failure ->
                    working = false
                    error = failure
                }
            }
            SheetButton(text = "Cancel", background = palette.surfaceRaised, content = palette.textPrimary, working = false) {
                if (!working) onCancel()
            }
        }
    }
}

@Composable
private fun SheetButton(text: String, background: ComposeColor, content: ComposeColor, working: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = !working, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (working) CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Text(text = text, color = content, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
