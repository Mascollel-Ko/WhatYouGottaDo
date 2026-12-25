package com.training.trackplanner.analysis.coach

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.heightIn
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.view.View
import androidx.annotation.RequiresApi
import androidx.appcompat.widget.AppCompatImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.training.trackplanner.BuildConfig
import com.training.trackplanner.R
import com.training.trackplanner.analysis.insight.AiInsightDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun AiCoachEntry(
    controller: AiCoachController, models: AiModelController? = null, plan: AiPlanController? = null,
    compact: Boolean = false
) {
    var planning by rememberSaveable { mutableStateOf<AiCoachScope?>(null) }
    val state by controller.state.collectAsState()
    val service by controller.services.state.collectAsState()
    val consideration by controller.consideration.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val korean = locale.language != "en"
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, controller) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) controller.refresh() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    var expanded by rememberSaveable { mutableStateOf(!compact) }
    // Keep the lifecycle observer and consent dialogs mounted. Never fold an active request.
    val canFold = (state.stage == AiCoachStage.Idle || state.stage == AiCoachStage.Completed ||
        state.stage == AiCoachStage.Cancelled) && !state.busy && !service.busy && planning == null
    LaunchedEffect(state.stage) {
        if (state.stage != AiCoachStage.Idle) expanded = true
    }
    if (compact && canFold && !expanded) {
        Surface(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth().testTag("openAiCoach")
        ) {
            Row(
                Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Outlined.AutoAwesome, null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.ai_coach_title), style = MaterialTheme.typography.titleMedium)
                    val result = state.result
                    Text(
                        if (result == null) stringResource(R.string.ai_coach_body)
                        else stringResource(R.string.ai_coach_based_on, result.cutoff),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Icon(Icons.Outlined.ExpandMore, null)
            }
        }
    } else {
        AiCoachCard(state, { focusManager.clearFocus(); controller.request(korean) }, controller::select, controller::disconnect,
            controller::withdrawConsent, controller::deleteResult, { openWeb(context, "https://openrouter.ai/settings/keys") },
            controller::cancel, controller::resultDisplayed,
            usingChatGpt = service.choice.chat, serviceReady = service.ready,
            onCollapse = if (compact && canFold) ({ expanded = false }) else null,
            modelPicker = {
                if (planning == null) AiServicePicker(controller.services, !state.busy &&
                    state.stage != AiCoachStage.ConsentRequired, state.error, controller::withdrawConsent)
                if (!service.choice.chat && !service.busy && models != null) AiModelPicker(models, state.connected, !state.busy,
                    selectionRequired = state.stage == AiCoachStage.ModelSelectionRequired,
                    onDismissRequired = controller::cancel, onSelectRequired = { controller.request(korean) })
            },
            onReconnect = { controller.connect(korean) { openWeb(context, it) } },
            considerationField = {
                AiRequestConsiderationField(consideration, controller::editConsideration, !state.busy,
                    Modifier.testTag("aiCoachConsideration"))
            },
            onOpenPlan = plan?.let { planner -> { scope ->
                planner.open(scope)
                planning = scope
            } })
    }
    val focus = planning
    if (plan != null && focus != null) {
        LaunchedEffect(plan, focus) {
            if (plan.state.value.focus != focus) plan.open(focus)
        }
        AiPlanDialog(plan, controller, models) { plan.close(); planning = null }
    }

    when (state.stage) {
        AiCoachStage.AccountConnectionRequired -> if (!service.choice.chat) AlertDialog(
            onDismissRequest = controller::cancel,
            title = { Text(stringResource(R.string.ai_coach_connect)) },
            text = { Text(stringResource(R.string.ai_coach_connect_body)) },
            confirmButton = {
                TextButton(onClick = { controller.connect(korean) { openWeb(context, it) } }) {
                    Text(stringResource(R.string.ai_coach_connect))
                }
            },
            dismissButton = { TextButton(onClick = controller::cancel) { Text(stringResource(R.string.ai_coach_cancel)) } }
        )
        AiCoachStage.ConsentRequired -> AiCoachConsentDialog(
            onAgree = { controller.consent(korean) },
            onCancel = controller::cancel,
            onOpenPolicy = { openWeb(context, it) },
            selection = state.consentRoute
        )
        AiCoachStage.CheckingAvailability, AiCoachStage.CollectingData, AiCoachStage.RequestingAi, AiCoachStage.PreparingResult ->
            AiCoachLoading(state.stage, onCancel = controller::cancel)
        else -> Unit
    }
}

@Composable
private fun AiCoachPlanButton(focus: AiCoachScope, enabled: Boolean, onOpen: (AiCoachScope) -> Unit) {
    OutlinedButton(
        onClick = { onOpen(focus) }, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag("aiCoachPlan")
    ) {
        Text(stringResource(R.string.ai_plan_title), textAlign = TextAlign.Center)
    }
}

@Composable
internal fun AiCoachConsentDialog(
    onAgree: () -> Unit,
    onCancel: () -> Unit,
    onOpenPolicy: (String) -> Unit,
    selection: AiModelSelection? = null
) {
    val checks = rememberWorkoutConsent(selection)
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.ai_coach_consent_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selection == null) {
                    Text(stringResource(R.string.ai_coach_consent_transfer))
                    Text(stringResource(R.string.ai_coach_consent_retention))
                    Text(stringResource(R.string.ai_coach_consent_openrouter))
                    Text(stringResource(R.string.ai_coach_consent_choice))
                    TextButton(onClick = { onOpenPolicy(AiCoachPrivacyPolicy.PROVIDER_POLICY) }) {
                        Text(stringResource(R.string.ai_coach_provider_policy))
                    }
                } else {
                    AiWorkoutConsentDetails(selection, R.string.ai_model_coach_consent, open = onOpenPolicy)
                    AiWorkoutConsentChecks(checks)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = selection == null || checks.ready, onClick = onAgree) {
                Text(stringResource(R.string.ai_coach_agree))
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.ai_coach_cancel)) } }
    )
}

internal fun openWeb(context: Context, address: String) {
    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(address)))
}

@Composable
internal fun AiCoachCard(
    state: AiCoachState,
    onRequest: () -> Unit,
    onDomain: (AiCoachScope) -> Unit,
    onDisconnect: () -> Unit,
    onWithdraw: () -> Unit,
    onDelete: () -> Unit,
    onManageKeys: () -> Unit,
    onCancel: () -> Unit,
    onResultDisplayed: (AiCoachResult) -> Unit = {},
    modelPicker: (@Composable () -> Unit)? = null,
    onReconnect: (() -> Unit)? = null,
    considerationField: (@Composable () -> Unit)? = null,
    onOpenPlan: ((AiCoachScope) -> Unit)? = null,
    usingChatGpt: Boolean = false, serviceReady: Boolean = true,
    onCollapse: (() -> Unit)? = null
) {
    var chooseDomain by rememberSaveable { mutableStateOf(false) }
    var accountOptions by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf(false) }
    var authDetails by rememberSaveable { mutableStateOf(false) }
    var evaluationDetails by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    OutlinedCard(Modifier.fillMaxWidth().testTag("aiCoachCard")) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ai_coach_title), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge)
                if (onCollapse != null) {
                    androidx.compose.material3.IconButton(onClick = onCollapse) {
                        Icon(Icons.Outlined.ExpandLess, stringResource(R.string.ai_coach_close))
                    }
                }
            }
            if (state.result == null) Text(stringResource(R.string.ai_coach_body))
            state.result?.let { result ->
                LaunchedEffect(result, state.stage) {
                    if (state.stage == AiCoachStage.Completed) onResultDisplayed(result)
                }
                val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                    .withLocale(LocalConfiguration.current.locales[0])
                    .format(Instant.ofEpochMilli(result.timeMillis).atZone(ZoneId.systemDefault()))
                AiCoachAssessmentContent(result.assessment)
                Text("$date · " + domainLabel(result.domain), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.ai_coach_based_on, result.cutoff), style = MaterialTheme.typography.bodySmall)
                if (state.stale) Text(stringResource(R.string.ai_coach_stale), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { details = true }) { Text(stringResource(R.string.ai_coach_details)) }
            }
            if (state.result != null && onOpenPlan != null) {
                val focus = AiCoachScope.entries.firstOrNull { it.savedDomain == state.result.domain } ?: state.scope
                AiCoachPlanButton(focus, state.ready && !state.busy, onOpenPlan)
            }
            Text(stringResource(R.string.ai_coach_disclosure), style = MaterialTheme.typography.bodySmall)
            modelPicker?.invoke()
            if (!usingChatGpt) Text(stringResource(if (state.connected) R.string.ai_coach_connected else R.string.ai_coach_disconnected),
                style = MaterialTheme.typography.bodySmall)
            if (state.connected && !usingChatGpt) {
                val usage = state.freeUsage
                Text(
                    if (usage == null) stringResource(R.string.ai_coach_free_model)
                    else stringResource(R.string.ai_coach_free_usage, usage.limit, usage.used, usage.remaining),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("aiCoachFreeUsage")
                )
            }
            val status = when (state.stage) {
                AiCoachStage.ConnectingAccount -> R.string.ai_coach_connecting
                AiCoachStage.CompletingAccount, AiCoachStage.SavingAccount -> R.string.ai_coach_completing_account
                AiCoachStage.Cancelled -> R.string.ai_coach_cancelled
                AiCoachStage.ModelSelectionRequired -> R.string.ai_model_workout_required
                else -> null
            }
            status?.let { Text(stringResource(it), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            if (state.stage == AiCoachStage.Error) state.error?.let { error ->
                AiRequestFailureText(error)
                AiRequestFailureAction(error, onReconnect.takeUnless { usingChatGpt })
            }
            state.retryAt?.let { retryAt ->
                val localTime = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                    .withLocale(LocalConfiguration.current.locales[0])
                    .format(retryAt.atZone(ZoneId.systemDefault()))
                Text(stringResource(R.string.ai_coach_retry_at, localTime), style = MaterialTheme.typography.bodySmall)
            }
            if (state.stage in setOf(AiCoachStage.ConnectingAccount, AiCoachStage.CompletingAccount, AiCoachStage.CheckingAvailability)) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.ai_coach_cancel)) }
            }
            if (state.authEvents.isNotEmpty() && !state.busy) TextButton(onClick = { authDetails = true }) {
                Text(stringResource(R.string.ai_coach_auth_diagnostics))
            }
            if (state.evaluationEvents.isNotEmpty() && !state.busy) TextButton(onClick = { evaluationDetails = true }) {
                Text(stringResource(R.string.ai_coach_evaluation_diagnostics))
            }
            considerationField?.invoke()
            Button(
                onClick = onRequest, enabled = state.ready && !state.busy && serviceReady,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("aiCoachRequest")
            ) { Text(stringResource(R.string.ai_coach_request), textAlign = TextAlign.Center) }
            if (state.result == null && onOpenPlan != null) {
                AiCoachPlanButton(state.scope, state.ready && !state.busy, onOpenPlan)
            }
            TextButton(enabled = !state.busy, onClick = { chooseDomain = true }) {
                Text(stringResource(R.string.ai_coach_scope, domainLabel(state.scope.savedDomain)))
            }
            if (!usingChatGpt && (state.connected || BuildConfig.DEBUG) && !state.busy) TextButton(onClick = { accountOptions = true }) {
                Text(stringResource(R.string.ai_coach_account_options))
            }
        }
    }
    if (authDetails) AlertDialog(
        onDismissRequest = { authDetails = false },
        title = { Text(stringResource(R.string.ai_coach_auth_diagnostics)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.authEvents.forEach { event ->
                    Text(event.label(), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = { authDetails = false }) { Text(stringResource(R.string.ai_coach_close)) } }
    )
    if (evaluationDetails) AlertDialog(
        onDismissRequest = { evaluationDetails = false },
        title = { Text(stringResource(R.string.ai_coach_evaluation_diagnostics)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.evaluationEvents.forEach { event ->
                    Text(event.label(), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = { evaluationDetails = false }) { Text(stringResource(R.string.ai_coach_close)) } }
    )
    if (chooseDomain) AlertDialog(
        onDismissRequest = { chooseDomain = false },
        title = { Text(stringResource(R.string.ai_coach_scope_title)) },
        text = {
            Column {
                AiCoachScope.entries.forEach { scope ->
                    TextButton(onClick = { onDomain(scope); chooseDomain = false }) { Text(domainLabel(scope.savedDomain)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { chooseDomain = false }) { Text(stringResource(R.string.ai_coach_close)) } }
    )
    if (accountOptions) AlertDialog(
        onDismissRequest = { accountOptions = false },
        title = { Text(stringResource(R.string.ai_coach_account_options)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.ai_coach_disconnect_body))
                if (BuildConfig.DEBUG) {
                    TextButton(onClick = {
                        accountOptions = false
                        context.startActivity(Intent().setClassName(context,
                            "com.training.trackplanner.analysis.coach.AiCoachDiagnosticActivity"))
                    }) { Text(stringResource(R.string.ai_coach_developer_menu)) }
                }
                TextButton(onClick = onManageKeys) { Text(stringResource(R.string.ai_coach_manage_keys)) }
                TextButton(onClick = { openWeb(context, AiCoachPrivacyPolicy.OPENROUTER_SETTINGS) }) {
                    Text(stringResource(R.string.ai_coach_privacy_settings))
                }
                TextButton(onClick = { onWithdraw(); accountOptions = false }) {
                    Text(stringResource(R.string.ai_coach_withdraw))
                }
                TextButton(onClick = { onDisconnect(); accountOptions = false }) {
                    Text(stringResource(R.string.ai_coach_disconnect))
                }
            }
        },
        confirmButton = { TextButton(onClick = { accountOptions = false }) { Text(stringResource(R.string.ai_coach_close)) } }
    )
    if (details && state.result != null) AlertDialog(
        onDismissRequest = { details = false },
        title = { Text(stringResource(R.string.ai_coach_details)) },
        text = {
            Column {
                Text(state.result.model)
                Text(state.result.provider)
                Text(state.result.promptVersion)
                TextButton(onClick = { onDelete(); details = false }) {
                    Text(stringResource(R.string.ai_coach_delete))
                }
            }
        },
        confirmButton = { TextButton(onClick = { details = false }) { Text(stringResource(R.string.ai_coach_close)) } }
    )
}

@Composable
private fun AiCoachAssessmentContent(assessment: AiCoachAssessment) {
    val modifier = Modifier.fillMaxWidth().testTag("aiCoachResult").semantics { liveRegion = LiveRegionMode.Polite }
    when (assessment) {
        is AiCoachAssessment.Paragraph -> Text(assessment.text, modifier)
        is AiCoachAssessment.Sections -> Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (assessment.diagnosis.isNotEmpty()) {
                AiCoachAssessmentSection(R.string.ai_coach_diagnosis, assessment.diagnosis, "aiCoachDiagnosis")
            }
            if (assessment.improvement.isNotEmpty()) {
                AiCoachAssessmentSection(R.string.ai_coach_improvement, assessment.improvement, "aiCoachImprovement")
            }
        }
    }
}

@Composable
private fun AiCoachAssessmentSection(title: Int, items: List<String>, tag: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(title),
            modifier = Modifier.testTag(tag).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text("•", modifier = Modifier.clearAndSetSemantics {})
                Text(item, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun AiCoachLoading(
    stage: AiCoachStage, stageTitle: String? = null,
    onHide: (() -> Unit)? = null, onCancel: () -> Unit
) {
    val title = stageTitle ?: stringResource(when (stage) {
        AiCoachStage.CheckingAvailability -> R.string.ai_coach_checking
        AiCoachStage.CollectingData -> R.string.ai_coach_collecting
        AiCoachStage.PreparingResult -> R.string.ai_coach_preparing_result
        else -> R.string.ai_coach_requesting
    })
    val cancel = stringResource(if (onHide == null) R.string.ai_coach_cancel else R.string.ai_session_cancel)
    Dialog(onDismissRequest = onHide ?: onCancel) {
        OutlinedCard(Modifier.fillMaxWidth().padding(8.dp).testTag("aiCoachLoading")) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiCoachAnimation(Modifier.width(106.dp).aspectRatio(418f / 627f).testTag("aiCoachGif"))
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                }
                if (onHide != null) {
                    Button(onClick = onHide, modifier = Modifier.fillMaxWidth().testTag("aiSessionHide")) {
                        Text(stringResource(R.string.ai_session_hide))
                    }
                }
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text(cancel)
                }
            }
        }
    }
}

@Composable
private fun AiCoachAnimation(modifier: Modifier) {
    val animate = ValueAnimator.areAnimatorsEnabled()
    if (Build.VERSION.SDK_INT >= 28) {
        AiCoachAnimatedDrawable(modifier, animate)
    } else {
        AndroidView(factory = { context -> LegacyAiCoachGif(context, animate) }, modifier = modifier)
    }
}

@RequiresApi(28)
@Composable
private fun AiCoachAnimatedDrawable(modifier: Modifier, animate: Boolean) {
    val resources = LocalContext.current.resources
    val gif by produceState<Drawable?>(null, resources, animate) {
        value = withContext(Dispatchers.IO) {
            val source = ImageDecoder.createSource(resources, R.raw.ai_coach_gorilla_loading)
            if (animate) ImageDecoder.decodeDrawable(source)
            else BitmapDrawable(resources, ImageDecoder.decodeBitmap(source))
        }
    }
    AndroidView(factory = ::AiCoachGifImageView, modifier = modifier, update = { view ->
        if (view.drawable !== gif) view.show(gif)
    })
}

@RequiresApi(28)
private class AiCoachGifImageView(context: Context) : AppCompatImageView(context) {
    init {
        scaleType = ScaleType.FIT_CENTER
    }
    fun show(gif: Drawable?) {
        (drawable as? AnimatedImageDrawable)?.stop()
        setImageDrawable(gif)
        if (isAttachedToWindow) startGif()
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startGif()
    }
    override fun onDetachedFromWindow() {
        (drawable as? AnimatedImageDrawable)?.stop()
        super.onDetachedFromWindow()
    }
    private fun startGif() {
        (drawable as? AnimatedImageDrawable)?.apply {
            repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            start()
        }
    }
}

@Suppress("DEPRECATION")
private class LegacyAiCoachGif(context: Context, private val animate: Boolean) : View(context) {
    private val gif = resources.openRawResource(R.raw.ai_coach_gorilla_loading).use { Movie.decodeStream(it) }
    private val start = SystemClock.uptimeMillis()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val movie = gif ?: return
        val duration = movie.duration().coerceAtLeast(1)
        movie.setTime(if (animate) ((SystemClock.uptimeMillis() - start) % duration).toInt() else 0)
        val factor = minOf(width.toFloat() / movie.width(), height.toFloat() / movie.height())
        val save = canvas.save()
        canvas.translate((width - movie.width() * factor) / 2, (height - movie.height() * factor) / 2)
        canvas.scale(factor, factor)
        movie.draw(canvas, 0f, 0f)
        canvas.restoreToCount(save)
        if (animate && isShown) postInvalidateOnAnimation()
    }
}

@Composable
internal fun domainLabel(domain: AiInsightDomain): String = stringResource(when (domain) {
    AiInsightDomain.TRAINING -> R.string.ai_coach_overall
    AiInsightDomain.STRENGTH -> R.string.ai_coach_strength
    AiInsightDomain.BADMINTON -> R.string.ai_coach_badminton
    AiInsightDomain.FATIGUE -> R.string.ai_coach_fatigue
    AiInsightDomain.TISSUE -> R.string.ai_coach_tissue
    AiInsightDomain.PLAN -> R.string.ai_coach_plan
})

internal fun errorLabel(error: AiCoachError): Int = when (error) {
    AiCoachError.ChatGptLogin -> R.string.ai_gpt_login_error
    AiCoachError.ChatGptPermission -> R.string.ai_gpt_permission
    AiCoachError.ChatGptLimit -> R.string.ai_gpt_limit
    AiCoachError.ChatGptUnavailable -> R.string.ai_gpt_unavailable
    AiCoachError.ChatGptContext -> R.string.ai_gpt_context
    AiCoachError.ChatGptRevoke -> R.string.ai_gpt_revoke
    AiCoachError.Account -> R.string.ai_coach_error_account
    AiCoachError.FreeUnavailable -> R.string.ai_coach_error_free
    AiCoachError.StrictFreeUnavailable -> R.string.ai_model_no_routes
    AiCoachError.ModelRetired -> R.string.ai_coach_model_retired
    AiCoachError.ModelSelectionRequired -> R.string.ai_model_error_select
    AiCoachError.ModelJsonUnsupported -> R.string.ai_model_error_json
    AiCoachError.ModelContext -> R.string.ai_coach_model_context
    AiCoachError.FreeAccountRequired -> R.string.ai_coach_error_free_account
    AiCoachError.PrivacyUnavailable -> R.string.ai_coach_error_privacy
    AiCoachError.ProviderPrivacyPending -> R.string.ai_model_privacy_pending
    AiCoachError.NoRecords -> R.string.ai_coach_error_records
    AiCoachError.InputRejected -> R.string.ai_coach_error_input
    AiCoachError.RequestConsiderationRejected -> R.string.ai_request_consideration_rejected
    AiCoachError.RateLimit -> R.string.ai_coach_error_rate
    AiCoachError.FreeDailyLimit -> R.string.ai_coach_error_rate_daily
    AiCoachError.FreeMinuteLimit -> R.string.ai_coach_error_rate_minute
    AiCoachError.ProviderSharedLimit -> R.string.ai_model_error_shared
    AiCoachError.TokenMinuteLimit -> R.string.ai_model_error_token
    AiCoachError.ProviderBusy -> R.string.ai_coach_error_rate_provider
    AiCoachError.Network -> R.string.ai_coach_error_network
    AiCoachError.ServiceHttp -> R.string.ai_coach_error_service_http
    AiCoachError.ServiceError -> R.string.ai_coach_error_service
    AiCoachError.InvalidResponse -> R.string.ai_coach_error_response
    AiCoachError.RouteMismatch -> R.string.ai_coach_error_route
    AiCoachError.BillingUnverified -> R.string.ai_coach_error_billing
    AiCoachError.AnswerTruncated -> R.string.ai_coach_error_truncated
    AiCoachError.AnswerIncomplete -> R.string.ai_coach_error_incomplete
    AiCoachError.AnswerEmpty -> R.string.ai_coach_error_empty
    AiCoachError.AnswerInvalid -> R.string.ai_coach_error_answer
    AiCoachError.ResultStorage -> R.string.ai_coach_error_result_storage
    AiCoachError.Storage -> R.string.ai_coach_error_storage
    AiCoachError.AuthBrowser -> R.string.ai_coach_error_auth_browser
    AiCoachError.AuthCallback -> R.string.ai_coach_error_auth_callback
    AiCoachError.AuthReturn -> R.string.ai_coach_error_auth_return
    AiCoachError.AuthNetwork -> R.string.ai_coach_error_auth_network
    AiCoachError.AuthRequest -> R.string.ai_coach_error_auth_request
    AiCoachError.AuthExchange -> R.string.ai_coach_error_auth_exchange
    AiCoachError.AuthCodeRejected -> R.string.ai_coach_error_auth_code
    AiCoachError.AuthExpired -> R.string.ai_coach_error_auth_expired
    AiCoachError.AuthPkce -> R.string.ai_coach_error_auth_pkce
    AiCoachError.AuthKeyResponse -> R.string.ai_coach_error_auth_key_response
    AiCoachError.AuthKeyStorage -> R.string.ai_coach_error_auth_key_storage
    AiCoachError.AuthKeyReadback -> R.string.ai_coach_error_auth_key_readback
}
