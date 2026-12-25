package com.training.trackplanner

import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.ScatterPlot
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.AnalysisStats

@Composable
internal fun AnalysisHubContent(
    stats: AnalysisStats,
    onFatigueClick: () -> Unit,
    onBadmintonClick: () -> Unit,
    onStrengthClick: () -> Unit,
    onConnectiveTissueClick: () -> Unit,
    onRelationshipLabClick: () -> Unit,
    onLaggedLabClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AnalysisHubSection {
            AnalysisHubRow(
                title = "오늘 컨디션 및 피로도 분석",
                icon = Icons.Outlined.MonitorHeart,
                body = "주의할 피로 축, 오늘 조절할 운동, 피로도 변화",
                onClick = onFatigueClick
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            AnalysisHubRow(
                title = "배드민턴 전이 분석",
                icon = Icons.Outlined.SportsTennis,
                body = "전이 점검, 배드민턴 연습 훈련량의 일별·주별 흐름",
                onClick = onBadmintonClick
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            AnalysisHubRow(
                title = "근력운동 추이 분석",
                icon = Icons.Outlined.FitnessCenter,
                body = "벤치·스쿼트·데드리프트 e1RM, 근육군과 반복수 비중",
                onClick = onStrengthClick
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            AnalysisHubRow(
                title = "연결조직 분석",
                icon = Icons.Outlined.AccessibilityNew,
                body = "관절 복합체별 회복 상태, 하위 조직, 주요 기여 운동",
                onClick = onConnectiveTissueClick
            )
        }
        TrainingDistributionSummary(stats)
        Text("실험실", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        AnalysisHubSection {
            AnalysisHubRow(
                title = "관계 탐색",
                icon = Icons.Outlined.ScatterPlot,
                body = "두 지표의 같은 기간 관계를 살펴봅니다.",
                onClick = onRelationshipLabClick
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            AnalysisHubRow(
                title = "시계열 분석",
                icon = Icons.Outlined.Timeline,
                body = "한 지표 변화 뒤 다른 지표가 몇 주 뒤 어떻게 움직였는지 봅니다.",
                onClick = onLaggedLabClick
            )
        }
    }
}

@Composable
private fun AnalysisHubSection(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            content()
        }
    }
}

@Composable
private fun AnalysisHubRow(title: String, icon: ImageVector, body: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (LocalDensity.current.fontScale <= 1.2f) {
            Box(
                Modifier.size(38.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun AnalysisBackButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text("← 분석 허브로")
    }
}
