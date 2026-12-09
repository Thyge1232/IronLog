package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.screens.backup.backupAgeLabel
import com.example.mymenuapp.ui.screens.backup.backupStatusLabel
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.WarningIndicator

enum class AdjustType { WEIGHT, REPS, RPE }

/** Første kort med et sæt, brugeren endnu ikke har logget; null når passet er færdigt (R3:UX-004a). */
internal fun firstUnfinishedClientId(exercises: List<ExerciseWithSets>): String? =
    exercises.firstOrNull { exercise ->
        exercise.sets.any { !it.isCompleted }
    }?.clientId

/** Alle sæt der stadig mangler; auto-genererede back-offs er også arbejde (R7:LOGIC-006). */
internal fun unfinishedSetCount(exercises: List<ExerciseWithSets>): Int =
    exercises.sumOf { exercise -> exercise.sets.count { !it.isCompleted } }

/** Trækket holder de objekter, det startede med; siden kan have nyere sæt for samme clientId. */
internal fun freshExerciseOrder(
    order: List<ExerciseWithSets>,
    page: List<ExerciseWithSets>
): List<ExerciseWithSets> {
    if (page.isEmpty()) return order
    val freshByClientId = page.associateBy { it.clientId }
    return order.map { freshByClientId[it.clientId] ?: it }
}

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

/** Alderslinjens tekst; ordene kommer fra `backupAgeLabel`/`backupStatusLabel`, som Settings og Backup også bruger. */
internal fun backupAgeMessage(lastBackupAt: Long?, nowMillis: Long): String {
    if (lastBackupAt == null) return backupAgeLabel(null, nowMillis)
    if (backupAgeDays(lastBackupAt, nowMillis) == 0L) return "Last backup today"
    val ago = backupAgeLabel(lastBackupAt, nowMillis)
    val status = backupStatusLabel(lastBackupAt, nowMillis).lowercase(java.util.Locale.ENGLISH)
    return "Last backup $ago · $status"
}

/** 3-trins backup-statusfarve: grøn for OK/Today, neutral for Due 14d, amber for Overdue 30d+. */
@Composable
internal fun backupStatusColor(age: BackupAge): Color = when (age) {
    BackupAge.RECENT -> MaterialTheme.colorScheme.tertiary
    BackupAge.DUE -> MaterialTheme.colorScheme.onSurfaceVariant
    BackupAge.OVERDUE, BackupAge.CRITICAL, BackupAge.NEVER -> WarningIndicator
}

/** Post-session backup statuslinje under eksportknapperne. */
@Composable
internal fun BackupAgeLine(
    lastBackupAt: Long?,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
    // Pinned by goldens: reading the clock inside drifts the image and can straddle midnight.
    nowMillis: Long = remember { System.currentTimeMillis() }
) {
    val age = remember(lastBackupAt, nowMillis) { backupAge(lastBackupAt, nowMillis) }
    val days = lastBackupAt?.let { backupAgeDays(it, nowMillis) }
    // Kun dagen selv er en bekræftelse; 1-13 dage gamle backups tier stille som før.
    if (age == BackupAge.RECENT && days != 0L) return
    val justBackedUp = age == BackupAge.RECENT
    val color = backupStatusColor(age)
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
            text = backupAgeMessage(lastBackupAt, nowMillis),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        // TextBlue, not `primary`: primary measures ~4.4:1 at 11sp, which has no large-text exemption.
        TextButton(onClick = onBackup) {
            Text(
                "Back up",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight(650),
                color = TextBlue
            )
        }
    }
}




