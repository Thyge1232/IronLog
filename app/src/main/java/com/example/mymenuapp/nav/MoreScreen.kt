package com.example.mymenuapp.nav

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.mymenuapp.domain.ImportResult

@Composable
fun MoreScreen(
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAiExport: () -> Unit,
    onInject6Weeks: (() -> Unit)? = null,
    onInject6Months: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: MoreViewModel = hiltViewModel()
) {
    val preferences by viewModel.userPreferences.collectAsState()
    val importResult by viewModel.importResult.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "MORE",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        ListItem(
            headlineContent = { Text("Exercise Library") },
            leadingContent = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.clickable { onNavigateToLibrary() }
        )
        ListItem(
            headlineContent = { Text("Settings") },
            leadingContent = { Icon(Icons.Default.Settings, null) },
            modifier = Modifier.clickable { onNavigateToSettings() }
        )
        ListItem(
            headlineContent = { Text("AI Export") },
            leadingContent = {
                Icon(
                    Icons.Default.Build,
                    null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.clickable { onNavigateToAiExport() }
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Timer sound toggle
        SettingsSection(
            isTimerSoundEnabled = preferences.isTimerSoundEnabled,
            onToggleTimerSound = { viewModel.setTimerSoundEnabled(it) }
        )

        if (onInject6Weeks != null || onInject6Months != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        }

        onInject6Weeks?.let { callback ->
            Button(
                onClick = callback,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text("INJECT MOCK DATA (6 WEEKS)")
            }
        }

        onInject6Months?.let { callback ->
            Button(
                onClick = callback,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("INJECT MOCK DATA (6 MONTHS)")
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        Button(
            onClick = { viewModel.runFitNotesImport() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text("Import FitNotes historik")
        }
        Button(onClick = { viewModel.runNormalization() }) {
            Text("Normaliser øvelser")
        }

        importResult?.let { result ->
            val msg = when (result) {
                is ImportResult.Success -> "✅ ${result.statementsExecuted} statements importeret"
                is ImportResult.AlreadyImported -> "⚠️ Allerede importeret (${result.setCount} sæt)"
                is ImportResult.Error -> "❌ Fejl: ${result.message}"
                else -> ""
            }
            Text(
                text = msg,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun SettingsSection(
    isTimerSoundEnabled: Boolean,
    onToggleTimerSound: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleTimerSound(!isTimerSoundEnabled) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Timer sound", style = MaterialTheme.typography.bodyLarge)
            Text("Play beep when rest timer expires", style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = isTimerSoundEnabled,
            onCheckedChange = onToggleTimerSound
        )
    }
}