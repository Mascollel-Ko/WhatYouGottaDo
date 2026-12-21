package com.training.trackplanner.analysis.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.training.trackplanner.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class AiServiceState(
    val choice: AiServiceChoice = AiServiceChoice(),
    val busy: Boolean = false,
    val signingIn: Boolean = false,
    val error: AiCoachError? = null,
    val signInStep: ChatGptLoginStep? = null,
    val status: Int? = null,
    val cause: AiCoachNetworkCause? = null
) {
    val ready get() = !busy && error != AiCoachError.Storage && (!choice.chat || choice.current?.allowed == true)
}

internal class AiServiceController(
    private val scope: CoroutineScope, private val client: ChatGptClient, private val changed: () -> Unit
) {
    private val mutable = MutableStateFlow(AiServiceState())
    val state = mutable.asStateFlow()
    private var job: Job? = null
    init { refresh() }
    fun refresh() = run(notify = false) {}

    fun select(chat: Boolean, slot: String? = null) = run { client.select(chat, slot) }
    fun login(korean: Boolean, slot: String?, lifecycle: StateFlow<Lifecycle.State>, open: (String) -> Unit) =
        run(signingIn = true) {
            client.login(slot, korean, lifecycle, { step -> mutable.update { it.copy(signInStep = step) } }, open)
        }
    fun dismissWelcome() = run(notify = false) { client.dismissWelcome() }
    fun signOut() = run {
        if (!client.signOut()) throw AiCoachFailure(AiCoachError.ChatGptRevoke)
    }
    fun cancel() {
        if (mutable.value.signingIn) job?.cancel()
    }
    private fun run(signingIn: Boolean = false, notify: Boolean = true, work: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.value = AiServiceState(mutable.value.choice, busy = true, signingIn = signingIn,
            signInStep = if (signingIn) ChatGptLoginStep.Browser else null)
        job = scope.launch {
            var error: AiCoachError? = null
            var status: Int? = null
            var cause: AiCoachNetworkCause? = null
            try {
                withContext(Dispatchers.IO) { work() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiCoachFailure) {
                status = e.httpStatus
                cause = e.networkCause
                error = if (signingIn && e.error == AiCoachError.AuthCallback) AiCoachError.ChatGptLogin else e.error
            } catch (_: Exception) {
                error = if (signingIn && mutable.value.signInStep != ChatGptLoginStep.Save)
                    AiCoachError.ChatGptLogin else AiCoachError.Storage
            } finally {
                // Cancellation can race the final atomic session write. Always show what was saved.
                withContext(NonCancellable) {
                    val choice = try {
                        withContext(Dispatchers.IO) { client.status() }
                    } catch (_: Exception) {
                        error = AiCoachError.Storage
                        mutable.value.choice
                    }
                    mutable.value = AiServiceState(choice, error = error,
                        signInStep = mutable.value.signInStep.takeIf { error != null }, status = status, cause = cause)
                    if (notify && scope.isActive) changed()
                }
            }
        }
    }
}

@Composable
internal fun AiServicePicker(
    services: AiServiceController, enabled: Boolean, requestError: AiCoachError?, withdraw: (() -> Unit)? = null
) {
    LaunchedEffect(services, requestError) {
        if (requestError == AiCoachError.ChatGptLogin || requestError == AiCoachError.ChatGptPermission) {
            services.refresh()
        }
    }
    val state by services.state.collectAsState()
    val choice = state.choice
    val account = choice.current
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateFlow
    val korean = LocalConfiguration.current.locales[0].language != "en"
    val canChange = enabled && !state.busy
    var manage by remember { mutableStateOf(false) }
    fun login(slot: String?) {
        manage = false
        services.login(korean, slot, lifecycle) { openWeb(context, it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !choice.chat, enabled = canChange, onClick = { services.select(false) },
                modifier = Modifier.testTag("aiUseFree"), label = { Text(stringResource(R.string.ai_service_free)) })
            FilterChip(selected = choice.chat, enabled = canChange, onClick = { services.select(true) },
                modifier = Modifier.testTag("aiUseChatGPT"), label = { Text(stringResource(R.string.ai_service_chat)) })
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.signingIn) {
            Text(stringResource(when (state.signInStep) {
                ChatGptLoginStep.Token, ChatGptLoginStep.SigningKeys, ChatGptLoginStep.Verify,
                ChatGptLoginStep.Save -> R.string.ai_gpt_finishing
                else -> R.string.ai_gpt_wait
            }))
            TextButton(onClick = services::cancel) { Text(stringResource(R.string.ai_coach_cancel)) }
        }
        state.error?.let { error ->
            val step = state.signInStep
            if (step == null) AiRequestFailureText(error)
            else ChatGptLoginFailure(step, error, state.status, state.cause)
        }
        if (choice.chat) {
            if (account?.allowed == true) {
                Text(stringResource(R.string.ai_gpt_active, account.label), style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(if (account?.signedIn == true) R.string.ai_gpt_permission else R.string.ai_gpt_intro),
                    style = MaterialTheme.typography.bodySmall)
                Button(onClick = { login(account?.slot) }, enabled = canChange, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ai_gpt_continue))
                }
            }
            Text(stringResource(R.string.ai_gpt_cost), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { openWeb(context, CHATGPT_USAGE) }) { Text(stringResource(R.string.ai_gpt_usage)) }
            if (choice.accounts.isNotEmpty()) TextButton(onClick = { manage = true }, enabled = canChange) {
                Text(stringResource(R.string.ai_gpt_manage))
            }
        }
    }
    if (manage && choice.chat) AlertDialog(
        onDismissRequest = { manage = false },
        title = { Text(stringResource(R.string.ai_gpt_manage)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (profile in choice.accounts) {
                    TextButton(enabled = canChange, onClick = {
                        manage = false
                        if (profile.allowed) services.select(true, profile.slot) else login(profile.slot)
                    }) { Text(if (account == profile) "✓ " + profile.label else profile.label) }
                }
                TextButton(onClick = { login(null) }, enabled = canChange) { Text(stringResource(R.string.ai_gpt_add)) }
                if (account != null) TextButton(onClick = { login(account.slot) }, enabled = canChange) {
                    Text(stringResource(R.string.ai_gpt_reconnect))
                }
                if (withdraw != null) TextButton(onClick = { manage = false; withdraw() }, enabled = canChange) {
                    Text(stringResource(R.string.ai_coach_withdraw))
                }
                if (account?.signedIn == true) TextButton(onClick = { manage = false; services.signOut() }, enabled = canChange) {
                    Text(stringResource(R.string.ai_gpt_sign_out))
                }
            }
        },
        confirmButton = { TextButton(onClick = { manage = false }) { Text(stringResource(R.string.ai_coach_close)) } }
    )
    if (choice.chat && choice.welcome && account?.allowed == true) AlertDialog(
        onDismissRequest = services::dismissWelcome,
        title = { Text(stringResource(R.string.ai_service_chat)) },
        text = { Text(stringResource(R.string.ai_gpt_welcome)) },
        confirmButton = { TextButton(onClick = services::dismissWelcome) { Text(stringResource(R.string.ai_gpt_ok)) } }
    )
}

@Composable
private fun ChatGptLoginFailure(
    step: ChatGptLoginStep, error: AiCoachError, status: Int?, cause: AiCoachNetworkCause?
) {
    val label = stringResource(when (step) {
        ChatGptLoginStep.Browser -> R.string.ai_gpt_stage_browser
        ChatGptLoginStep.Return -> R.string.ai_gpt_stage_return
        ChatGptLoginStep.Token -> R.string.ai_gpt_stage_token
        ChatGptLoginStep.SigningKeys -> R.string.ai_gpt_stage_keys
        ChatGptLoginStep.Verify -> R.string.ai_gpt_stage_verify
        ChatGptLoginStep.Save -> R.string.ai_gpt_stage_save
    })
    val message = when {
        error == AiCoachError.Storage -> R.string.ai_gpt_storage
        cause == AiCoachNetworkCause.Tls -> R.string.ai_gpt_tls
        cause == AiCoachNetworkCause.Dns -> R.string.ai_gpt_dns
        cause == AiCoachNetworkCause.Timeout -> R.string.ai_gpt_timeout
        error == AiCoachError.Network -> R.string.ai_gpt_interrupted
        step == ChatGptLoginStep.Return -> R.string.ai_gpt_expired
        status == 429 -> R.string.ai_gpt_busy
        step == ChatGptLoginStep.SigningKeys || step == ChatGptLoginStep.Verify -> R.string.ai_gpt_verify_failed
        error == AiCoachError.ChatGptPermission -> R.string.ai_gpt_permission
        status == 400 || status == 401 -> R.string.ai_gpt_code_failed
        status != null -> R.string.ai_gpt_auth_unavailable
        else -> R.string.ai_gpt_login_error
    }
    // Only static, localized labels and the numeric HTTP status reach the UI.
    val detail = listOfNotNull(label, status?.let { "HTTP $it" }, cause?.name).joinToString(" · ")
    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
    Text(detail, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("chatGptLoginStage"))
}
