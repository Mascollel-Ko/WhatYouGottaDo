package com.training.trackplanner.analysis.coach

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.training.trackplanner.R

@Composable
internal fun AiRequestFailureText(error: AiCoachError) {
    Text(stringResource(errorLabel(error)), color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
internal fun AiRequestFailureAction(error: AiCoachError, reconnect: (() -> Unit)? = null) {
    val context = LocalContext.current
    when (error) {
        AiCoachError.ChatGptLimit -> TextButton(onClick = { openWeb(context, CHATGPT_USAGE) }) {
            Text(stringResource(R.string.ai_gpt_usage))
        }
        AiCoachError.Account -> if (reconnect != null) TextButton(onClick = reconnect) {
            Text(stringResource(R.string.ai_coach_connect))
        }
        AiCoachError.PrivacyUnavailable -> TextButton(onClick = {
            openWeb(context, AiCoachPrivacyPolicy.OPENROUTER_SETTINGS)
        }) {
            Text(stringResource(R.string.ai_coach_privacy_settings))
        }
        else -> Unit
    }
}
