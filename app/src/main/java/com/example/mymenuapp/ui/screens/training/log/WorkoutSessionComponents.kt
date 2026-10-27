package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.signalPalette

enum class AdjustType { WEIGHT, REPS, RPE }

/** Én fyldt CTA med resten som tekstlinks; rækkefølgen ejes af kalderen, stilen af layoutet. */
@Composable
internal fun EmptyStateLayout(
    title: String,
    subtitle: String?,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    links: List<EmptyStateLink>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(EmptyStatePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        IronLogPrimaryButton(
            text = primaryButtonText,
            onClick = onPrimaryClick,
            icon = Icons.Default.Add,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        links.forEach { link ->
            TextButton(
                onClick = link.onClick,
                modifier = Modifier.heightIn(min = SecondaryActionHeight),
                colors = ButtonDefaults.textButtonColors(contentColor = TextBlue)
            ) {
                Text(
                    text = link.text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

internal data class EmptyStateLink(val text: String, val onClick: () -> Unit)

/** PR-06: RECENT <14 dage, DUE 14-29, OVERDUE 30-89, CRITICAL ≥90. */
internal enum class BackupAge { RECENT, DUE, OVERDUE, CRITICAL, NEVER }

internal const val BACKUP_DUE_DAYS = 14L
internal const val BACKUP_OVERDUE_DAYS = 30L
internal const val BACKUP_CRITICAL_DAYS = 90L

/** Dage mellem backup og nu (mindst 0 mod uret-skævheder). */
internal fun backupAgeDays(lastBackupAt: Long, nowMillis: Long): Long =
    (nowMillis - lastBackupAt).coerceAtLeast(0L) / 86_400_000L

internal fun backupAge(lastBackupAt: Long?, nowMillis: Long): BackupAge {
    if (lastBackupAt == null) return BackupAge.NEVER
    return when (backupAgeDays(lastBackupAt, nowMillis)) {
        in 0L until BACKUP_DUE_DAYS -> BackupAge.RECENT
        in BACKUP_DUE_DAYS until BACKUP_OVERDUE_DAYS -> BackupAge.DUE
        in BACKUP_OVERDUE_DAYS until BACKUP_CRITICAL_DAYS -> BackupAge.OVERDUE
        else -> BackupAge.CRITICAL
    }
}

/** Post-session backup statuslinje under eksportknapperne. */
@Composable
internal fun BackupAgeLine(
    lastBackupAt: Long?,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
    // Pinned by goldens: reading the clock inside drifts the image and can straddle midnight.
    nowMillis: Long = System.currentTimeMillis()
) {
    val age = remember(lastBackupAt, nowMillis) { backupAge(lastBackupAt, nowMillis) }
    val days = lastBackupAt?.let { backupAgeDays(it, nowMillis) }
    // Kun dagen selv er en bekræftelse; 1-13 dage gamle backups tier stille som før.
    if (age == BackupAge.RECENT && days != 0L) return
    val justBackedUp = age == BackupAge.RECENT
    // B12-09: the word carries the state; colour alone is not a message.
    val color = when {
        justBackedUp -> MaterialTheme.colorScheme.onTertiaryContainer
        age == BackupAge.DUE -> MaterialTheme.colorScheme.onSurfaceVariant
        age == BackupAge.OVERDUE -> signalPalette(SignalRole.WARNING).base
        else -> signalPalette(SignalRole.DANGER).base
    }
    val text = when {
        lastBackupAt == null -> "No backup taken"
        justBackedUp -> "Last backup today"
        age == BackupAge.DUE -> "Last backup $days days ago · due soon"
        else -> "Last backup $days days ago · overdue"
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (justBackedUp) Icons.Default.Check else Icons.Default.Warning,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.weight(1f)
        )
        // TextBlue, not `primary`: primary measures ~4.4:1 at 11sp, which has no large-text exemption.
        TextButton(onClick = onBackup) {
            Text(
                "Back up",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TextBlue
            )
        }
    }
}




