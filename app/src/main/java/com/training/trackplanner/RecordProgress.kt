package com.training.trackplanner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.localization.localizedExerciseName

internal data class PendingLogSet(val entry: WorkoutEntry, val set: WorkoutSet?)
internal data class RecordDayProgress(val total: Int, val confirmed: Int, val next: PendingLogSet?)

// The caller owns exercise order. Room does not guarantee order within a set list.
internal fun recordDayProgress(ordered: List<WorkoutEntryWithSets>): RecordDayProgress {
    var total = 0
    var confirmed = 0
    var next: PendingLogSet? = null
    for (row in ordered) {
        total += row.sets.size
        confirmed += row.sets.count { it.confirmed }
        if (next == null) {
            val pending = row.sets.asSequence().filterNot { it.confirmed }.minByOrNull { it.setIndex }
            if (pending != null || row.sets.isEmpty()) next = PendingLogSet(row.entry, pending)
        }
    }
    return RecordDayProgress(total, confirmed, next)
}

@Composable
internal fun RecordDayProgressCard(progress: RecordDayProgress, onJump: () -> Unit) {
    val next = progress.next
    val mint = Color(0xFF6DE3CA)
    val action = stringResource(R.string.log_next)
    Surface(
        color = Color(0xFF142E54), shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.testTag("log-progress")
                .then(if (next == null) Modifier else Modifier.clickable(onClickLabel = action, onClick = onJump))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (progress.total > 0) {
                        Text(stringResource(R.string.home_today_done, progress.confirmed, progress.total),
                            style = MaterialTheme.typography.labelLarge, color = mint)
                    }
                    val title = if (next == null) {
                        stringResource(R.string.log_complete)
                    } else {
                        val name = localizedExerciseName(next.entry.exerciseStableKey, next.entry.exerciseName)
                        val target = if (next.set != null) stringResource(R.string.set_ordinal, next.set.setIndex)
                            else stringResource(R.string.log_add_set)
                        stringResource(R.string.log_target, name, target)
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White,
                        fontWeight = FontWeight.Bold)
                }
                Icon(if (next == null) Icons.Outlined.CheckCircle else Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null, tint = mint)
            }
            if (progress.total > 0) {
                LinearProgressIndicator(
                    progress = { progress.confirmed.toFloat() / progress.total },
                    modifier = Modifier.fillMaxWidth(), color = mint, trackColor = Color(0xFF385789)
                )
            }
        }
    }
}
