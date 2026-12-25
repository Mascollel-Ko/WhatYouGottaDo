package com.training.trackplanner

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.training.trackplanner.localization.localizedUiText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate


@Composable
internal fun RecordDateSwitcher(
    date: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 280.dp && LocalDensity.current.fontScale <= 1.2f) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, localizedUiText("이전날"))
                    }
                    TextButton(
                        modifier = Modifier.weight(1f).testTag("recordOpenCalendar"),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        onClick = onOpenCalendar
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, localizedUiText("달력"))
                        Text(date.toString(), Modifier.padding(start = 6.dp),
                            style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, localizedUiText("다음날"))
                    }
                }
            } else {
                ExpandedDateNavigation(date, onPrevious, onNext, onOpenCalendar)
            }
        }
    }
}

@Composable
private fun ExpandedDateNavigation(
    date: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val dateButtonModifier = Modifier.defaultMinSize(minWidth = 0.dp)
    val dateButtonPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    Column(
        modifier = Modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = date.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onPrevious,
                modifier = dateButtonModifier.weight(1f),
                contentPadding = dateButtonPadding
            ) {
                Text("이전날", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onNext,
                modifier = dateButtonModifier.weight(1f),
                contentPadding = dateButtonPadding
            ) {
                Text("다음날", maxLines = 1, softWrap = false)
            }
        }
        OutlinedButton(
            onClick = onOpenCalendar,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = dateButtonPadding
        ) {
            Text("달력", maxLines = 1, softWrap = false)
        }
    }
}

@Composable
internal fun EmptyRecordState(
    onAddExercise: () -> Unit,
    onOpenPlan: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "이 날짜에는 아직 운동이 없습니다.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onAddExercise
            ) {
                Text("운동 추가")
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenPlan
            ) {
                Text("프로그램에서 가져오기")
            }
        }
    }
}
