package app.mailsy.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mailsy.shared.vm.InboxViewModel
import org.koin.compose.koinInject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Phase1PlainInboxScreen()
            }
        }
    }
}

@Composable
private fun Phase1PlainInboxScreen(
    viewModel: InboxViewModel = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Mailsy · ${state.activeAccount?.address.orEmpty()}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(state.messages, key = { it.id }) { msg ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${msg.from.name} (${msg.receivedAtLabel})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(text = msg.subject, style = MaterialTheme.typography.bodyMedium)
                    Text(text = msg.preview, style = MaterialTheme.typography.bodySmall)
                    msg.detectedCode?.let { code ->
                        Text(text = "Code: ${code.formatted}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
