package com.training.trackplanner.analysis.coach

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.training.trackplanner.R

@Composable
internal fun AiWorkoutConsentDetails(selection: AiModelSelection, purpose: Int, open: (String) -> Unit) {
    if (selection.isChatGpt) {
        Text(stringResource(R.string.ai_model_current, selection.model.removePrefix("openai/"), "ChatGPT"))
        Text(stringResource(when (purpose) {
            R.string.ai_program_consent -> R.string.ai_gpt_program
            R.string.ai_model_plan_consent -> R.string.ai_gpt_plan
            R.string.home_today_consent -> R.string.home_today_gpt_consent
            else -> R.string.ai_gpt_coach
        }))
        Text(stringResource(R.string.ai_workout_transfer_contents))
        Text(stringResource(R.string.ai_workout_transfer_excludes))
        Text(stringResource(R.string.ai_workout_transfer_consideration))
        Text(stringResource(R.string.ai_gpt_privacy))
        Text(stringResource(R.string.ai_gpt_cost))
        Text(stringResource(R.string.ai_workout_transfer_decline))
        TextButton(onClick = { open("https://openai.com/policies/privacy-policy/") }) {
            Text(stringResource(R.string.ai_coach_provider_policy))
        }
        TextButton(onClick = { open(CHATGPT_USAGE) }) { Text(stringResource(R.string.ai_gpt_usage)) }
        return
    }
    val policy = AiCoachPrivacyPolicy.forRoute(selection)
    val recipient = policy.legalName ?: selection.providerName
    Text(stringResource(R.string.ai_model_current, selection.model, selection.providerName))
    Text(stringResource(purpose, recipient))
    Text(stringResource(R.string.ai_workout_transfer_contents))
    Text(stringResource(R.string.ai_workout_transfer_excludes))
    Text(stringResource(R.string.ai_workout_transfer_consideration))
    Text(stringResource(R.string.ai_workout_transfer_method))
    ModelPrivacyInfo(selection)
    Text(stringResource(R.string.ai_workout_transfer_router))
    if (selection.providerTag == AiCoachPrivacyPolicy.decartRoute.providerTag) {
        Text(stringResource(R.string.ai_workout_transfer_decart_terms))
    }
    Text(stringResource(R.string.ai_workout_transfer_decline))
    TextButton(onClick = { open(AiCoachPrivacyPolicy.OPENROUTER_PRIVACY) }) {
        Text(stringResource(R.string.ai_coach_privacy))
    }
    TextButton(onClick = { open(AiCoachPrivacyPolicy.OPENROUTER_SETTINGS) }) {
        Text(stringResource(R.string.ai_workout_transfer_router_settings))
    }
    TextButton(onClick = { open(policy.privacyUrl ?: policy.providerUrl) }) {
        Text(stringResource(R.string.ai_coach_provider_policy))
    }
    policy.privacyContact?.let {
        Text(stringResource(R.string.ai_workout_transfer_contact, it))
    }
    policy.terms?.let { terms ->
        TextButton(onClick = { open(terms) }) { Text(stringResource(R.string.ai_model_terms)) }
    }
}

internal class WorkoutConsentChecks(selection: AiModelSelection?) {
    val chat = selection?.isChatGpt == true
    val requiresTraining = chat || (selection != null && AiCoachPrivacyPolicy.requiresTrainingConsent(selection))
    var adult by mutableStateOf(false)
    var training by mutableStateOf(false)
    val ready get() = adult && (!requiresTraining || training)
}

@Composable
internal fun rememberWorkoutConsent(selection: AiModelSelection?) =
    remember(selection) { WorkoutConsentChecks(selection) }

@Composable
internal fun AiWorkoutConsentChecks(checks: WorkoutConsentChecks) {
    ConsentCheck("aiWorkoutAdultCheck", R.string.ai_workout_transfer_adult, checks.adult) { checks.adult = it }
    if (checks.requiresTraining) {
        ConsentCheck("aiWorkoutTrainingCheck", if (checks.chat) R.string.ai_gpt_consent else R.string.ai_workout_training_opt_in, checks.training) { checks.training = it }
    }
}

@Composable
private fun ConsentCheck(tag: String, label: Int, confirmed: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).toggleable(
            value = confirmed, role = Role.Checkbox, onValueChange = onChange
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = confirmed, onCheckedChange = null, modifier = Modifier.padding(end = 10.dp))
        Text(stringResource(label))
    }
}
