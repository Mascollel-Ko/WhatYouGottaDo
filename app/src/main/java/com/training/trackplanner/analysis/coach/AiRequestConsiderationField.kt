package com.training.trackplanner.analysis.coach

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.training.trackplanner.R

@Composable
internal fun AiRequestConsiderationField(
    text: String, onChange: (String) -> Unit, enabled: Boolean, modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.ai_request_consideration_label)) },
        supportingText = { Text(stringResource(R.string.ai_request_consideration_privacy, AiRequestConsideration.MAX_LENGTH)) },
        enabled = enabled,
        minLines = 2,
        maxLines = 4,
        modifier = modifier.fillMaxWidth()
    )
}
