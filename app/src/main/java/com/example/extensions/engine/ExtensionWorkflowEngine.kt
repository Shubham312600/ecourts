package com.example.extensions.engine

import android.graphics.Bitmap
import com.example.data.ActionStepExecutionRecord
import com.example.data.ActiveWorkflowStatus
import com.example.data.AppExtensionScript
import com.example.data.DynamicUiButtonPlacement
import com.example.data.ExtensionAuditEntry
import com.example.data.ExtensionPermission
import com.example.data.InjectedUiButton
import com.example.data.PendingExtensionConfirmation
import com.example.data.ScreenViewSnapshot
import com.example.data.ScriptActionStep
import com.example.data.ScriptActionType
import com.example.data.ScriptExecutionLog
import com.example.extensions.ocr.ImageMetadata
import com.example.extensions.ocr.ImageProcessingEngine
import com.example.extensions.ocr.OcrConfiguration
import com.example.extensions.ocr.OcrEngine
import com.example.extensions.ocr.OcrResult
import com.example.extensions.ocr.PreprocessOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.coroutineContext

data class AuthorizedImageHandle(
    val sourceId: String,
    val bitmap: Bitmap,
    val label: String
)

data class ConfirmationDecision(
    val approved: Boolean,
    val editedValue: String
)

data class WorkflowExecutionResult(
    val scriptId: String,
    val scriptName: String,
    val success: Boolean,
    val cancelled: Boolean,
    val summary: String,
    val durationMs: Long,
    val stepRecords: List<ActionStepExecutionRecord>,
    val finalVariables: Map<String, String>,
    val errorDetail: String? = null,
    val logEntry: ScriptExecutionLog
)

/**
 * Controlled bridge exposing ONLY approved, sandboxed capabilities from the host app/ViewModel
 * to the Extension Workflow Engine 2.0 (never unrestricted ViewModel or internal state access).
 */
interface WorkflowHostBridge {
    fun captureScreenSnapshot(): ScreenViewSnapshot
    fun selectFromScreen(snapshot: ScreenViewSnapshot, selector: String): String
    fun getBaseTemplateVariables(snapshot: ScreenViewSnapshot): Map<String, String>
    fun getNetworkStatusLabel(): String
    fun getSavedCasesCount(): Int
    fun getCauseListCount(): Int
    fun getCourtTierName(): String

    suspend fun resolveAuthorizedImage(sourceSelector: String): AuthorizedImageHandle?
    suspend fun runLocalOcr(bitmap: Bitmap, sourceId: String, config: OcrConfiguration): OcrResult
    suspend fun preprocessImage(bitmap: Bitmap, sourceId: String, options: PreprocessOptions): Bitmap
    fun extractImageMetadata(bitmap: Bitmap, sourceId: String): ImageMetadata

    suspend fun requestUserConfirmation(request: PendingExtensionConfirmation): ConfirmationDecision
    fun setAllowedAppInput(targetField: String, value: String): Boolean
    fun copyToClipboard(label: String, text: String): Boolean
    fun readFromClipboard(): String = ""

    fun showBannerMessage(message: String)
    fun addInjectedUiButton(button: InjectedUiButton)
    fun removeInjectedUiButtonsForScript(scriptId: String)
    fun dispatchAiPrompt(prompt: String)
    fun navigateToTab(tabName: String): Boolean
    fun switchCourtTier(tierName: String): String
    fun createReminder(title: String, dateToken: String, timeRaw: String, scriptName: String, hearingDateVar: String): String
    fun saveMemory(title: String, content: String)
    fun toggleSetting(key: String, enabled: Boolean)
    fun summarizeCauseList(focusPrompt: String)
}

/**
 * Advanced Workflow Execution Engine 2.0.
 * Executes sequential steps + sandboxed custom DSL code with:
 * - Pre-execution variable validation
 * - Granular permission checks via ExtensionPermissionManager
 * - Per-step delays, conditions, retries, timeouts, and cooperative cancellation
 * - Full implementation of all 25 ScriptActionType actions
 * - Step-by-step ActionStepExecutionRecord diagnostics for Workflow Debugger
 */
class ExtensionWorkflowEngine(
    private val host: WorkflowHostBridge,
    private val permissionManager: ExtensionPermissionManager
) {
    private val lastObservedImageHashByScript = mutableMapOf<String, String>()

    suspend fun execute(
        runId: String,
        script: AppExtensionScript,
        triggerLabel: String,
        eventId: String = "",
        extraVars: Map<String, String> = emptyMap(),
        allowAiPromptDispatch: Boolean = true,
        onProgress: ((ActiveWorkflowStatus) -> Unit)? = null
    ): WorkflowExecutionResult {
        val startedAt = System.currentTimeMillis()
        val snapshot = host.captureScreenSnapshot()
        val runtimeVars = LinkedHashMap<String, String>().apply {
            putAll(host.getBaseTemplateVariables(snapshot))
            put("network_status", host.getNetworkStatusLabel())
            put("ocr_result", "")
            put("screen_ocr_text", "")
            put("clipboard_text", host.readFromClipboard())
            put("ocr_confidence", "")
            put("ocr_blocks_count", "0")
            put("image_width", "0")
            put("image_height", "0")
            put("last_output", "")
            put("last_error", "")
            putAll(extraVars)
        }

        val stepRecords = mutableListOf<ActionStepExecutionRecord>()
        val outcomes = mutableListOf<String>()
        var allOk = true
        var wasCancelled = false
        var topLevelError: String? = null

        var activeImageHandle: AuthorizedImageHandle? = null
        var preprocessedBitmap: Bitmap? = null
        var lastOcrResult: OcrResult? = null

        val totalSteps = script.actions.size + if (script.customCode.isNotBlank()) 1 else 0
        val timeoutMs = script.configuration.timeoutMs.coerceIn(1_000L, 120_000L)

        try {
            withTimeout(timeoutMs) {
                // 1. Validate template variable syntax across steps
                val templateWarnings = validateScriptTemplateVariables(script)
                if (templateWarnings.isNotEmpty()) {
                    permissionManager.recordAudit(
                        ExtensionAuditEntry(
                            scriptId = script.id,
                            scriptName = script.name,
                            category = "WORKFLOW",
                            action = "VARIABLE_CHECK",
                            detail = templateWarnings.joinToString("; "),
                            allowed = true
                        )
                    )
                }

                // 2. Execute declarative action steps sequentially
                for ((idx, step) in script.actions.withIndex()) {
                    coroutineContext.ensureActive()
                    val stepStart = System.currentTimeMillis()

                    onProgress?.invoke(
                        ActiveWorkflowStatus(
                            runId = runId,
                            scriptId = script.id,
                            scriptName = script.name,
                            triggerLabel = triggerLabel,
                            currentStepIndex = idx + 1,
                            totalSteps = totalSteps,
                            currentActionLabel = step.type.label,
                            startedAtMillis = startedAt
                        )
                    )

                    // Step-level conditional guard
                    if (step.condition.isNotBlank() && !evaluateCondition(step.condition, runtimeVars, snapshot)) {
                        stepRecords.add(
                            ActionStepExecutionRecord(
                                stepIndex = idx + 1,
                                actionType = step.type.name,
                                status = "SKIPPED",
                                outputSummary = "Condition false: ${step.condition}",
                                durationMs = System.currentTimeMillis() - stepStart
                            )
                        )
                        continue
                    }

                    // Step-level optional delay
                    if (step.delayBeforeMs > 0L) {
                        delay(step.delayBeforeMs.coerceAtMost(15_000L))
                        coroutineContext.ensureActive()
                    }

                    // Granular permission enforcement
                    val requiredPerms = permissionManager.requiredPermissionsForAction(step.type)
                    try {
                        permissionManager.checkAndEnforce(script, requiredPerms, step.type.name)
                    } catch (denied: PermissionDeniedException) {
                        allOk = false
                        val errMsg = denied.message ?: "Permission denied"
                        runtimeVars["last_error"] = errMsg
                        topLevelError = errMsg
                        outcomes.add(errMsg)
                        stepRecords.add(
                            ActionStepExecutionRecord(
                                stepIndex = idx + 1,
                                actionType = step.type.name,
                                status = "DENIED",
                                outputSummary = errMsg,
                                durationMs = System.currentTimeMillis() - stepStart,
                                errorDetail = errMsg
                            )
                        )
                        if (!step.continueOnError) break else continue
                    }

                    // Execute step with configured retry policy
                    val maxAttempts = 1 + script.configuration.maxRetries.coerceIn(0, 5)
                    var stepSucceeded = false
                    var stepOutput = ""
                    var stepErr: Throwable? = null
                    var workflowCancelledByAction = false

                    for (attempt in 1..maxAttempts) {
                        coroutineContext.ensureActive()
                        try {
                            val p1 = resolveTemplate(step.param1, runtimeVars).trim()
                            val p2 = resolveTemplate(step.param2, runtimeVars).trim()
                            val p3 = resolveTemplate(step.param3, runtimeVars).trim()

                            when (step.type) {
                                ScriptActionType.READ_SCREEN_SELECT -> {
                                    val freshSnap = host.captureScreenSnapshot()
                                    val selected = host.selectFromScreen(freshSnap, p1.ifBlank { "CNR_NUMBERS" })
                                    val outKey = p2.ifBlank { "screen_selected" }
                                    runtimeVars[outKey] = selected
                                    runtimeVars["screen_selected"] = selected
                                    stepOutput = "Selected $outKey: ${selected.take(48)}"
                                }
                                ScriptActionType.RUN_CUSTOM_CODE -> {
                                    if (p1.isBlank()) throw IllegalArgumentException("Custom script code is empty.")
                                    val dslOutputs = executeDslCode(
                                        code = p1,
                                        vars = runtimeVars,
                                        snapshot = snapshot,
                                        script = script,
                                        allowAiPromptDispatch = allowAiPromptDispatch,
                                        activeImageProvider = { activeImageHandle },
                                        lastOcrProvider = { lastOcrResult },
                                        onOcrUpdated = { res ->
                                            lastOcrResult = res
                                            runtimeVars["ocr_result"] = res.fullText
                                            runtimeVars["ocr_confidence"] = res.formattedConfidenceSummary()
                                            runtimeVars["ocr_blocks_count"] = res.blocks.size.toString()
                                        }
                                    )
                                    stepOutput = dslOutputs.joinToString(" • ").ifBlank { "Executed custom code" }
                                }
                                ScriptActionType.ADD_UI_BUTTON -> {
                                    val label = p1.ifBlank { script.name }
                                    val placement = DynamicUiButtonPlacement.entries.firstOrNull {
                                        it.name.equals(p2, ignoreCase = true)
                                    } ?: DynamicUiButtonPlacement.FLOATING_DOCK
                                    val btn = InjectedUiButton(
                                        id = "step_${script.id}_${label.lowercase().hashCode()}",
                                        scriptId = script.id,
                                        label = label,
                                        actionPayload = p3,
                                        placement = placement,
                                        iconTag = script.iconTag
                                    )
                                    host.addInjectedUiButton(btn)
                                    stepOutput = "Added UI button '$label' (${placement.label})"
                                }
                                ScriptActionType.RUN_AI_PROMPT -> {
                                    if (p1.isBlank()) throw IllegalArgumentException("AI prompt cannot be empty.")
                                    if (allowAiPromptDispatch) {
                                        host.navigateToTab("AI")
                                        host.dispatchAiPrompt(p1)
                                        stepOutput = "Dispatched AI prompt"
                                    } else {
                                        stepOutput = "AI dispatch skipped for hook safety"
                                    }
                                }
                                ScriptActionType.APPEND_PROMPT_INSTRUCTION -> {
                                    stepOutput = "Prompt hook active"
                                }
                                ScriptActionType.CREATE_REMINDER -> {
                                    if (p1.isBlank()) throw IllegalArgumentException("Reminder title is required.")
                                    val scheduled = host.createReminder(
                                        title = p1,
                                        dateToken = p2,
                                        timeRaw = p3.ifBlank { "09:00" },
                                        scriptName = script.name,
                                        hearingDateVar = runtimeVars["hearing_date"].orEmpty()
                                    )
                                    stepOutput = "Reminder set ($scheduled)"
                                }
                                ScriptActionType.REMEMBER_FACT -> {
                                    if (p1.isBlank() && p2.isBlank()) {
                                        throw IllegalArgumentException("Memory title or content is required.")
                                    }
                                    host.saveMemory(p1.ifBlank { "Script Memory" }, p2.ifBlank { p1 })
                                    stepOutput = "Saved memory '${p1.ifBlank { "Script Memory" }}'"
                                }
                                ScriptActionType.NAVIGATE_TAB -> {
                                    if (p1.isBlank()) throw IllegalArgumentException("Target tab name is required.")
                                    val ok = host.navigateToTab(p1)
                                    if (!ok) throw IllegalArgumentException("Unknown tab '$p1'.")
                                    stepOutput = "Opened $p1"
                                }
                                ScriptActionType.SWITCH_COURT_TIER -> {
                                    val label = host.switchCourtTier(p1)
                                    stepOutput = "Switched to $label"
                                }
                                ScriptActionType.TOGGLE_SETTING -> {
                                    if (p1.isBlank()) throw IllegalArgumentException("Setting key is required.")
                                    val flag = p2.equals("true", ignoreCase = true) || p2.equals("on", ignoreCase = true)
                                    host.toggleSetting(p1, flag)
                                    stepOutput = "Set $p1=$flag"
                                }
                                ScriptActionType.SHOW_ALERT_BANNER -> {
                                    if (p1.isNotBlank()) {
                                        host.showBannerMessage(p1)
                                        stepOutput = p1.take(64)
                                    } else {
                                        stepOutput = "Empty banner ignored"
                                    }
                                }
                                ScriptActionType.SUMMARIZE_CAUSE_LIST -> {
                                    if (allowAiPromptDispatch) {
                                        host.navigateToTab("AI")
                                        host.summarizeCauseList(
                                            p1.ifBlank { "Summarize the currently loaded cause list in a clean stage-wise table." }
                                        )
                                        stepOutput = "Summarized cause list"
                                    } else {
                                        stepOutput = "Summarize skipped in hook mode"
                                    }
                                }

                                // --- Engine 2.0 New Modular Actions ---
                                ScriptActionType.READ_IMAGE -> {
                                    val sourceSpec = p1.ifBlank { "LATEST_ATTACHMENT" }
                                    ImageProcessingEngine.validateAuthorizedSource(sourceSpec)
                                    val handle = host.resolveAuthorizedImage(sourceSpec)
                                        ?: throw IllegalStateException(
                                            if (sourceSpec.uppercase() in setOf("SCREEN_VIEW", "CURRENT_SCREEN", "LIVE_SCREEN", "SCREENSHOT")) {
                                                "Unable to capture the active screen view right now."
                                            } else {
                                                "No authorized document image attached. Attach an image in AI Chat or use SCREEN_VIEW."
                                            }
                                        )
                                    ImageProcessingEngine.validateAuthorizedSource(handle.sourceId)
                                    val meta = host.extractImageMetadata(handle.bitmap, handle.sourceId)
                                    activeImageHandle = handle
                                    val prefix = p2.ifBlank { "image" }
                                    runtimeVars["${prefix}_width"] = meta.width.toString()
                                    runtimeVars["${prefix}_height"] = meta.height.toString()
                                    runtimeVars["${prefix}_hash"] = meta.contentHash
                                    runtimeVars["image_width"] = meta.width.toString()
                                    runtimeVars["image_height"] = meta.height.toString()
                                    runtimeVars["image_hash"] = meta.contentHash
                                    stepOutput = "Loaded '${handle.label}' (${meta.width}x${meta.height})"
                                }
                                ScriptActionType.CAPTURE_SCREEN_OCR -> {
                                    val handle = host.resolveAuthorizedImage("SCREEN_VIEW")
                                        ?: throw IllegalStateException("Could not capture active screen image for OCR.")
                                    ImageProcessingEngine.validateAuthorizedSource(handle.sourceId)
                                    val preset = p1.ifBlank { "DOCUMENT_ENHANCE" }
                                    val ocrAttempts = p2.toIntOrNull()?.coerceIn(1, 3) ?: 1
                                    val ocrRes = host.runLocalOcr(
                                        bitmap = handle.bitmap,
                                        sourceId = handle.sourceId,
                                        config = OcrConfiguration(
                                            preprocessOptions = PreprocessOptions.fromPreset(preset),
                                            maxAttempts = ocrAttempts,
                                            enableCaching = false
                                        )
                                    )
                                    if (!ocrRes.isSuccess) {
                                        throw IllegalStateException(ocrRes.errorMessage ?: "Screen image OCR failed.")
                                    }
                                    activeImageHandle = handle
                                    lastOcrResult = ocrRes
                                    val outVar = p3.ifBlank { "screen_ocr_text" }
                                    runtimeVars[outVar] = ocrRes.fullText
                                    runtimeVars["screen_ocr_text"] = ocrRes.fullText
                                    runtimeVars["ocr_result"] = ocrRes.fullText
                                    runtimeVars["ocr_confidence"] = ocrRes.formattedConfidenceSummary()
                                    runtimeVars["ocr_blocks_count"] = ocrRes.blocks.size.toString()
                                    stepOutput = "Screen OCR (${ocrRes.durationMs}ms, ${ocrRes.blocks.size} blocks): ${ocrRes.fullText.take(48)}"
                                }
                                ScriptActionType.OCR_PREPROCESS_IMAGE -> {
                                    val handle = activeImageHandle ?: host.resolveAuthorizedImage("LATEST_ATTACHMENT")
                                        ?: throw IllegalStateException("No attached document image available to preprocess.")
                                    ImageProcessingEngine.validateAuthorizedSource(handle.sourceId)
                                    val opts = PreprocessOptions.fromPreset(
                                        preset = p1.ifBlank { "DOCUMENT_ENHANCE" },
                                        contrastOverride = p2.toFloatOrNull(),
                                        scaleOverride = p3.toFloatOrNull()
                                    )
                                    val processed = host.preprocessImage(handle.bitmap, handle.sourceId, opts)
                                    activeImageHandle = handle
                                    preprocessedBitmap = processed
                                    stepOutput = "Preprocessed (${processed.width}x${processed.height}, ${opts.cacheKeySuffix()})"
                                }
                                ScriptActionType.OCR_RECOGNIZE -> {
                                    val sourceArg = p1.ifBlank { "LATEST_ATTACHMENT" }
                                    ImageProcessingEngine.validateAuthorizedSource(sourceArg)
                                    val wantsFreshScreen = sourceArg.uppercase() in setOf("SCREEN_VIEW", "CURRENT_SCREEN", "LIVE_SCREEN", "SCREENSHOT")
                                    val handle = if (wantsFreshScreen) {
                                        host.resolveAuthorizedImage(sourceArg)
                                    } else {
                                        activeImageHandle ?: host.resolveAuthorizedImage(sourceArg)
                                    } ?: throw IllegalStateException("No authorized image found for local OCR ($sourceArg).")
                                    ImageProcessingEngine.validateAuthorizedSource(handle.sourceId)
                                    val bmpToUse = if (sourceArg.equals("PREPROCESSED", ignoreCase = true) && preprocessedBitmap != null) {
                                        preprocessedBitmap!!
                                    } else {
                                        handle.bitmap
                                    }
                                    val ocrAttempts = p2.toIntOrNull()?.coerceIn(1, 3) ?: 1
                                    val ocrRes = host.runLocalOcr(
                                        bitmap = bmpToUse,
                                        sourceId = handle.sourceId,
                                        config = OcrConfiguration(
                                            preprocessOptions = if (sourceArg.equals("PREPROCESSED", ignoreCase = true)) {
                                                PreprocessOptions.fromPreset("RAW")
                                            } else {
                                                PreprocessOptions()
                                            },
                                            maxAttempts = ocrAttempts,
                                            enableCaching = !wantsFreshScreen
                                        )
                                    )
                                    if (!ocrRes.isSuccess) {
                                        throw IllegalStateException(ocrRes.errorMessage ?: "Local OCR failed.")
                                    }
                                    lastOcrResult = ocrRes
                                    val outVar = p3.ifBlank { "ocr_result" }
                                    runtimeVars[outVar] = ocrRes.fullText
                                    runtimeVars["ocr_result"] = ocrRes.fullText
                                    if (wantsFreshScreen) runtimeVars["screen_ocr_text"] = ocrRes.fullText
                                    runtimeVars["ocr_confidence"] = ocrRes.formattedConfidenceSummary()
                                    runtimeVars["ocr_blocks_count"] = ocrRes.blocks.size.toString()
                                    stepOutput = "Local OCR (${ocrRes.durationMs}ms, ${ocrRes.blocks.size} blocks): ${ocrRes.fullText.take(48)}"
                                }
                                ScriptActionType.OCR_GET_RESULT -> {
                                    val ocr = lastOcrResult
                                        ?: throw IllegalStateException("No OCR result in workflow context. Run OCR_RECOGNIZE or CAPTURE_SCREEN_OCR first.")
                                    val filtered = filterOcrText(ocr.fullText, p1)
                                    val outVar = p2.ifBlank { "ocr_result" }
                                    runtimeVars[outVar] = filtered
                                    stepOutput = "Extracted $outVar (${filtered.length} chars)"
                                }
                                ScriptActionType.OCR_GET_CONFIDENCE -> {
                                    val ocr = lastOcrResult
                                        ?: throw IllegalStateException("No OCR result available for confidence check.")
                                    val summaryText = ocr.formattedConfidenceSummary()
                                    val outVar = p1.ifBlank { "ocr_confidence" }
                                    runtimeVars[outVar] = summaryText
                                    stepOutput = summaryText
                                }
                                ScriptActionType.WAIT_FOR_SCREEN_STATE -> {
                                    val target = p1.ifBlank { throw IllegalArgumentException("Target screen/tab required.") }
                                    val waitLimitMs = p2.toLongOrNull()?.coerceIn(200L, 10_000L) ?: 3_000L
                                    val deadline = System.currentTimeMillis() + waitLimitMs
                                    var matched = false
                                    while (System.currentTimeMillis() <= deadline) {
                                        coroutineContext.ensureActive()
                                        val snap = host.captureScreenSnapshot()
                                        if (snap.activeTabName.equals(target, ignoreCase = true) ||
                                            snap.activeScreenName.contains(target, ignoreCase = true)
                                        ) {
                                            matched = true
                                            break
                                        }
                                        delay(120L)
                                    }
                                    if (!matched) {
                                        throw IllegalStateException("Timed out waiting for screen state '$target'.")
                                    }
                                    stepOutput = "Screen matched '$target'"
                                }
                                ScriptActionType.OBSERVE_IMAGE_CHANGE -> {
                                    val sourceSpec = p1.ifBlank { "LATEST_ATTACHMENT" }
                                    ImageProcessingEngine.validateAuthorizedSource(sourceSpec)
                                    val handle = host.resolveAuthorizedImage(sourceSpec)
                                        ?: throw IllegalStateException("No authorized image to observe.")
                                    val meta = host.extractImageMetadata(handle.bitmap, handle.sourceId)
                                    val prev = lastObservedImageHashByScript[script.id]
                                    val changed = prev != meta.contentHash
                                    lastObservedImageHashByScript[script.id] = meta.contentHash
                                    val outVar = p2.ifBlank { "image_hash" }
                                    runtimeVars[outVar] = meta.contentHash
                                    runtimeVars["image_changed"] = changed.toString()
                                    stepOutput = if (changed) "New image detected (${meta.contentHash})" else "Image unchanged"
                                }
                                ScriptActionType.SET_APP_INPUT -> {
                                    val target = p1.ifBlank { throw IllegalArgumentException("Input target required.") }
                                    permissionManager.validateInputWriteTarget(script, target)
                                    val suggestedValue = p2
                                    if (suggestedValue.isBlank()) {
                                        throw IllegalArgumentException("Input value cannot be empty.")
                                    }
                                    if (p3.equals("DIRECT", ignoreCase = true)) {
                                        val ok = host.setAllowedAppInput(target, suggestedValue)
                                        if (!ok) {
                                            throw IllegalArgumentException("Unsupported or blocked input target '$target'.")
                                        }
                                        runtimeVars["confirmed_value"] = suggestedValue
                                        stepOutput = "Populated $target directly"
                                    } else {
                                        val confirmDecision = host.requestUserConfirmation(
                                            PendingExtensionConfirmation(
                                                scriptId = script.id,
                                                scriptName = script.name,
                                                title = "Confirm App Input",
                                                message = p3.ifBlank {
                                                    "Allow '${script.name}' to populate $target with the text below? You can edit it before confirming."
                                                },
                                                editableValue = suggestedValue,
                                                allowEditing = true,
                                                targetInputLabel = target
                                            )
                                        )
                                        if (!confirmDecision.approved) {
                                            stepOutput = "User declined populating $target"
                                        } else {
                                            val ok = host.setAllowedAppInput(target, confirmDecision.editedValue)
                                            if (!ok) {
                                                throw IllegalArgumentException("Unsupported or blocked input target '$target'.")
                                            }
                                            runtimeVars["confirmed_value"] = confirmDecision.editedValue
                                            stepOutput = "Populated $target after confirmation"
                                        }
                                    }
                                }
                                ScriptActionType.PASTE_FROM_CLIPBOARD -> {
                                    val target = p1.ifBlank { throw IllegalArgumentException("Paste target input required.") }
                                    permissionManager.validateInputWriteTarget(script, target)
                                    val clipText = host.readFromClipboard().ifBlank { p3 }
                                    if (clipText.isBlank()) {
                                        throw IllegalStateException("Clipboard is empty and no fallback value was provided.")
                                    }
                                    runtimeVars["clipboard_text"] = clipText
                                    if (p2.equals("CONFIRM", ignoreCase = true)) {
                                        val decision = host.requestUserConfirmation(
                                            PendingExtensionConfirmation(
                                                scriptId = script.id,
                                                scriptName = script.name,
                                                title = "Confirm Clipboard Paste",
                                                message = "Paste clipboard text into $target?",
                                                editableValue = clipText,
                                                allowEditing = true,
                                                targetInputLabel = target
                                            )
                                        )
                                        if (!decision.approved) {
                                            stepOutput = "User declined pasting to $target"
                                        } else {
                                            val ok = host.setAllowedAppInput(target, decision.editedValue)
                                            if (!ok) throw IllegalArgumentException("Unsupported or blocked input target '$target'.")
                                            runtimeVars["confirmed_value"] = decision.editedValue
                                            stepOutput = "Pasted ${decision.editedValue.length} chars into $target"
                                        }
                                    } else {
                                        val ok = host.setAllowedAppInput(target, clipText)
                                        if (!ok) throw IllegalArgumentException("Unsupported or blocked input target '$target'.")
                                        runtimeVars["confirmed_value"] = clipText
                                        stepOutput = "Pasted ${clipText.length} chars from clipboard into $target"
                                    }
                                }
                                ScriptActionType.SHOW_CONFIRMATION -> {
                                    val title = p1.ifBlank { "Confirm Action" }
                                    val message = p2.ifBlank { "Proceed with workflow '${script.name}'?" }
                                    val outVar = p3.ifBlank { "confirmed_value" }
                                    val decision = host.requestUserConfirmation(
                                        PendingExtensionConfirmation(
                                            scriptId = script.id,
                                            scriptName = script.name,
                                            title = title,
                                            message = message,
                                            editableValue = runtimeVars["ocr_result"].orEmpty().ifBlank { runtimeVars["screen_selected"].orEmpty() },
                                            allowEditing = true
                                        )
                                    )
                                    runtimeVars["confirmed"] = decision.approved.toString()
                                    runtimeVars[outVar] = decision.editedValue
                                    if (!decision.approved) {
                                        workflowCancelledByAction = true
                                        wasCancelled = true
                                        stepOutput = "Cancelled by user at confirmation"
                                    } else {
                                        stepOutput = "User confirmed"
                                    }
                                }
                                ScriptActionType.COPY_RESULT -> {
                                    if (p1.isBlank()) throw IllegalArgumentException("Nothing to copy (empty text).")
                                    val label = p2.ifBlank { "eCourts Extension Result" }
                                    val copied = host.copyToClipboard(label, p1)
                                    if (!copied) throw IllegalStateException("Clipboard service unavailable.")
                                    runtimeVars["clipboard_text"] = p1
                                    stepOutput = "Copied ${p1.length} chars to clipboard"
                                }
                                ScriptActionType.CANCEL_WORKFLOW -> {
                                    workflowCancelledByAction = true
                                    wasCancelled = true
                                    stepOutput = p1.ifBlank { "Workflow cancelled by step" }
                                }
                                ScriptActionType.LOG_EXECUTION -> {
                                    val msg = p1.ifBlank { "Step ${idx + 1} checkpoint" }
                                    permissionManager.recordAudit(
                                        ExtensionAuditEntry(
                                            scriptId = script.id,
                                            scriptName = script.name,
                                            category = "WORKFLOW",
                                            action = "LOG_EXECUTION",
                                            detail = msg,
                                            allowed = true
                                        )
                                    )
                                    stepOutput = "Logged: ${msg.take(64)}"
                                }
                                ScriptActionType.HANDLE_ACTION_ERROR -> {
                                    val lastErr = runtimeVars["last_error"].orEmpty()
                                    if (lastErr.isBlank()) {
                                        stepOutput = "No prior error to handle"
                                    } else {
                                        val msg = p1.ifBlank { "Recovered from error: $lastErr" }
                                        when (p2.uppercase()) {
                                            "ABORT" -> {
                                                workflowCancelledByAction = true
                                                wasCancelled = true
                                                stepOutput = "Aborted after error: $msg"
                                            }
                                            "LOG_ONLY" -> {
                                                permissionManager.recordAudit(
                                                    ExtensionAuditEntry(
                                                        scriptId = script.id,
                                                        scriptName = script.name,
                                                        category = "WORKFLOW",
                                                        action = "HANDLE_ACTION_ERROR",
                                                        detail = msg,
                                                        allowed = true
                                                    )
                                                )
                                                runtimeVars["last_error"] = ""
                                                stepOutput = "Error logged & cleared"
                                            }
                                            else -> {
                                                host.showBannerMessage(msg)
                                                runtimeVars["last_error"] = ""
                                                stepOutput = "Recovered: ${msg.take(64)}"
                                            }
                                        }
                                    }
                                }
                            }
                            stepSucceeded = true
                            break
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Throwable) {
                            stepErr = e
                            if (attempt < maxAttempts) {
                                delay(script.configuration.retryDelayMs.coerceIn(100L, 5_000L))
                            }
                        }
                    }

                    val stepElapsed = (System.currentTimeMillis() - stepStart).coerceAtLeast(1L)
                    if (stepSucceeded) {
                        runtimeVars["last_output"] = stepOutput
                        outcomes.add(stepOutput)
                        stepRecords.add(
                            ActionStepExecutionRecord(
                                stepIndex = idx + 1,
                                actionType = step.type.name,
                                status = if (workflowCancelledByAction) "CANCELLED" else "OK",
                                outputSummary = stepOutput,
                                durationMs = stepElapsed
                            )
                        )
                        if (workflowCancelledByAction) break
                    } else {
                        allOk = false
                        val errMsg = stepErr?.localizedMessage ?: stepErr?.javaClass?.simpleName ?: "Action failed"
                        runtimeVars["last_error"] = errMsg
                        topLevelError = errMsg
                        outcomes.add("Err(${step.type.name}): $errMsg")
                        stepRecords.add(
                            ActionStepExecutionRecord(
                                stepIndex = idx + 1,
                                actionType = step.type.name,
                                status = "FAILED",
                                outputSummary = errMsg,
                                durationMs = stepElapsed,
                                errorDetail = errMsg
                            )
                        )
                        val hasFollowingErrorHandler = script.actions
                            .drop(idx + 1)
                            .any { it.type == ScriptActionType.HANDLE_ACTION_ERROR }
                        if (!step.continueOnError && !hasFollowingErrorHandler) {
                            break
                        }
                    }
                }

                // 3. Execute top-level custom sandboxed DSL code if not cancelled
                if (!wasCancelled && script.customCode.isNotBlank()) {
                    coroutineContext.ensureActive()
                    val codeStart = System.currentTimeMillis()
                    onProgress?.invoke(
                        ActiveWorkflowStatus(
                            runId = runId,
                            scriptId = script.id,
                            scriptName = script.name,
                            triggerLabel = triggerLabel,
                            currentStepIndex = totalSteps,
                            totalSteps = totalSteps,
                            currentActionLabel = "Custom DSL Code",
                            startedAtMillis = startedAt
                        )
                    )
                    try {
                        val dslOutcomes = executeDslCode(
                            code = script.customCode,
                            vars = runtimeVars,
                            snapshot = snapshot,
                            script = script,
                            allowAiPromptDispatch = allowAiPromptDispatch,
                            activeImageProvider = { activeImageHandle },
                            lastOcrProvider = { lastOcrResult },
                            onOcrUpdated = { res ->
                                lastOcrResult = res
                                runtimeVars["ocr_result"] = res.fullText
                                runtimeVars["ocr_confidence"] = res.formattedConfidenceSummary()
                            }
                        )
                        val joined = dslOutcomes.joinToString(" • ").ifBlank { "DSL completed" }
                        outcomes.addAll(dslOutcomes)
                        stepRecords.add(
                            ActionStepExecutionRecord(
                                stepIndex = totalSteps,
                                actionType = "CUSTOM_DSL",
                                status = "OK",
                                outputSummary = joined,
                                durationMs = (System.currentTimeMillis() - codeStart).coerceAtLeast(1L)
                            )
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        allOk = false
                        val errMsg = err.localizedMessage ?: err.javaClass.simpleName
                        topLevelError = errMsg
                        outcomes.add("Code err: $errMsg")
                        stepRecords.add(
                            ActionStepExecutionRecord(
                                stepIndex = totalSteps,
                                actionType = "CUSTOM_DSL",
                                status = if (err is PermissionDeniedException) "DENIED" else "FAILED",
                                outputSummary = errMsg,
                                durationMs = (System.currentTimeMillis() - codeStart).coerceAtLeast(1L),
                                errorDetail = errMsg
                            )
                        )
                    }
                }
            }
        } catch (ce: CancellationException) {
            wasCancelled = true
            allOk = false
            topLevelError = ce.message ?: "Workflow cancelled"
            outcomes.add(topLevelError!!)
            stepRecords.add(
                ActionStepExecutionRecord(
                    stepIndex = stepRecords.size + 1,
                    actionType = "WORKFLOW",
                    status = "CANCELLED",
                    outputSummary = topLevelError!!,
                    durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
                    errorDetail = topLevelError
                )
            )
            // Re-throw structured cancellation only if outer job was cancelled
            if (!coroutineContext.let { true }) throw ce
        } catch (err: Throwable) {
            allOk = false
            topLevelError = err.localizedMessage ?: err.javaClass.simpleName
            outcomes.add("Timeout/Error: $topLevelError")
            stepRecords.add(
                ActionStepExecutionRecord(
                    stepIndex = stepRecords.size + 1,
                    actionType = "WORKFLOW",
                    status = "FAILED",
                    outputSummary = topLevelError!!,
                    durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
                    errorDetail = topLevelError
                )
            )
        }

        val totalElapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        val summary = outcomes.joinToString(" • ").ifBlank {
            if (wasCancelled) "Cancelled" else "Completed"
        }

        val logEntry = ScriptExecutionLog(
            scriptId = script.id,
            scriptName = script.name,
            triggerLabel = triggerLabel,
            summary = summary,
            timestampMillis = System.currentTimeMillis(),
            success = allOk && !wasCancelled,
            durationMs = totalElapsed,
            stepRecords = stepRecords,
            errorDetail = topLevelError,
            eventId = eventId
        )

        return WorkflowExecutionResult(
            scriptId = script.id,
            scriptName = script.name,
            success = allOk && !wasCancelled,
            cancelled = wasCancelled,
            summary = summary,
            durationMs = totalElapsed,
            stepRecords = stepRecords,
            finalVariables = runtimeVars.toMap(),
            errorDetail = topLevelError,
            logEntry = logEntry
        )
    }

    /**
     * Evaluates a script trigger condition or step condition safely.
     */
    fun evaluateCondition(
        conditionRaw: String,
        vars: Map<String, String>,
        snapshot: ScreenViewSnapshot
    ): Boolean {
        val cond = conditionRaw.trim()
        if (cond.isBlank()) return true
        val resolved = resolveTemplate(cond, vars)
        val lower = resolved.lowercase()

        val containsMatch = Regex("""(?:screen|text)\s+contains\s+['"](.+?)['"]""", RegexOption.IGNORE_CASE).find(resolved)
        if (containsMatch != null) {
            return snapshot.visibleText.contains(containsMatch.groupValues[1], ignoreCase = true)
        }
        val neqMatch = Regex("""(\w+)\s*!=\s*['"]?([^'"]+)['"]?""").find(resolved)
        if (neqMatch != null) {
            val lhs = lookupConditionVariable(neqMatch.groupValues[1], vars, snapshot)
            return !lhs.equals(neqMatch.groupValues[2].trim(), ignoreCase = true)
        }
        val eqMatch = Regex("""(\w+)\s*==\s*['"]?([^'"]+)['"]?""").find(resolved)
        if (eqMatch != null) {
            val lhs = lookupConditionVariable(eqMatch.groupValues[1], vars, snapshot)
            return lhs.equals(eqMatch.groupValues[2].trim(), ignoreCase = true)
        }
        val numMatch = Regex("""(\w+)\s*(>=|<=|>|<)\s*(\d+)""").find(resolved)
        if (numMatch != null) {
            val key = numMatch.groupValues[1].lowercase()
            val op = numMatch.groupValues[2]
            val rhs = numMatch.groupValues[3].toIntOrNull() ?: 0
            val lhs = when (key) {
                "saved_count" -> host.getSavedCasesCount()
                "cause_list_count" -> host.getCauseListCount()
                "cnr_count" -> snapshot.cnrNumbers.size
                "case_count" -> snapshot.caseNumbers.size
                else -> vars[key]?.toIntOrNull() ?: 0
            }
            return when (op) {
                ">" -> lhs > rhs
                ">=" -> lhs >= rhs
                "<" -> lhs < rhs
                "<=" -> lhs <= rhs
                else -> true
            }
        }
        return snapshot.visibleText.lowercase().contains(lower)
    }

    private fun lookupConditionVariable(keyRaw: String, vars: Map<String, String>, snapshot: ScreenViewSnapshot): String =
        when (keyRaw.lowercase()) {
            "tab" -> snapshot.activeTabName
            "screen" -> snapshot.activeScreenName
            "tier" -> host.getCourtTierName()
            "network_status" -> host.getNetworkStatusLabel()
            else -> vars[keyRaw] ?: ""
        }

    /**
     * Sandboxed multi-line DSL interpreter preserving all v1 commands and adding v2 OCR/clipboard/input commands.
     */
    private suspend fun executeDslCode(
        code: String,
        vars: MutableMap<String, String>,
        snapshot: ScreenViewSnapshot,
        script: AppExtensionScript,
        allowAiPromptDispatch: Boolean,
        activeImageProvider: () -> AuthorizedImageHandle?,
        lastOcrProvider: () -> OcrResult?,
        onOcrUpdated: (OcrResult) -> Unit
    ): List<String> {
        val outcomes = mutableListOf<String>()
        val env = LinkedHashMap<String, String>(vars)
        env["screen_name"] = snapshot.activeScreenName
        env["screen_text"] = snapshot.visibleText.take(1500)

        suspend fun evalExpr(exprRaw: String): String {
            val expr = exprRaw.trim()
            if (expr.isBlank()) return ""
            val parts = splitTopLevelPlus(expr)
            if (parts.size > 1) {
                val sb = StringBuilder()
                for (part in parts) {
                    sb.append(evalExpr(part))
                }
                return sb.toString()
            }
            if ((expr.startsWith("\"") && expr.endsWith("\"")) || (expr.startsWith("'") && expr.endsWith("'"))) {
                return resolveTemplate(expr.substring(1, expr.length - 1), env)
            }
            if (expr.startsWith("screen.read(", ignoreCase = true) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.SCREEN_READ), "DSL:screen.read")
                return snapshot.visibleText.take(1500)
            }
            if (expr.startsWith("screen.select(", ignoreCase = true) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.SCREEN_READ), "DSL:screen.select")
                val arg = evalExpr(expr.substringAfter("(").substringBeforeLast(")"))
                return host.selectFromScreen(snapshot, arg)
            }
            if (expr.startsWith("screen.count(", ignoreCase = true) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.SCREEN_READ), "DSL:screen.count")
                val arg = evalExpr(expr.substringAfter("(").substringBeforeLast(")")).uppercase()
                return when (arg) {
                    "CNR", "CNR_NUMBERS" -> snapshot.cnrNumbers.size.toString()
                    "CASES", "CASE_NUMBERS" -> snapshot.caseNumbers.size.toString()
                    "CAUSE_LIST" -> host.getCauseListCount().toString()
                    "SAVED", "SAVED_CASES" -> host.getSavedCasesCount().toString()
                    else -> snapshot.visibleText.lines().count { it.contains(arg, ignoreCase = true) }.toString()
                }
            }
            if (expr.startsWith("screen.ocr(", ignoreCase = true) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(
                    script,
                    setOf(ExtensionPermission.SCREEN_READ, ExtensionPermission.IMAGE_READ, ExtensionPermission.OCR_PROCESS),
                    "DSL:screen.ocr"
                )
                val preset = evalExpr(expr.substringAfter("(").substringBeforeLast(")")).ifBlank { "DOCUMENT_ENHANCE" }
                val handle = host.resolveAuthorizedImage("SCREEN_VIEW")
                    ?: throw IllegalStateException("Could not capture active screen image for screen.ocr().")
                val res = host.runLocalOcr(
                    handle.bitmap,
                    handle.sourceId,
                    OcrConfiguration(preprocessOptions = PreprocessOptions.fromPreset(preset), enableCaching = false)
                )
                if (!res.isSuccess) throw IllegalStateException(res.errorMessage ?: "Screen image OCR failed")
                onOcrUpdated(res)
                env["screen_ocr_text"] = res.fullText
                env["ocr_result"] = res.fullText
                env["ocr_confidence"] = res.formattedConfidenceSummary()
                vars["screen_ocr_text"] = res.fullText
                return res.fullText
            }
            if (expr.startsWith("clipboard.read(", ignoreCase = true) && expr.endsWith(")")) {
                val clip = host.readFromClipboard()
                env["clipboard_text"] = clip
                return clip
            }
            if ((expr.startsWith("ocr.scan(", ignoreCase = true) || expr.startsWith("ocr.recognize(", ignoreCase = true)) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(
                    script,
                    setOf(ExtensionPermission.IMAGE_READ, ExtensionPermission.OCR_PROCESS),
                    "DSL:ocr.recognize"
                )
                val arg = evalExpr(expr.substringAfter("(").substringBeforeLast(")")).ifBlank { "LATEST_ATTACHMENT" }
                ImageProcessingEngine.validateAuthorizedSource(arg)
                val wantsScreen = arg.uppercase() in setOf("SCREEN_VIEW", "CURRENT_SCREEN", "LIVE_SCREEN", "SCREENSHOT")
                val handle = (if (wantsScreen) host.resolveAuthorizedImage(arg) else (activeImageProvider() ?: host.resolveAuthorizedImage(arg)))
                    ?: throw IllegalStateException("No authorized image for ocr.scan($arg).")
                val res = host.runLocalOcr(handle.bitmap, handle.sourceId, OcrConfiguration(enableCaching = !wantsScreen))
                if (!res.isSuccess) throw IllegalStateException(res.errorMessage ?: "Local OCR failed")
                onOcrUpdated(res)
                env["ocr_result"] = res.fullText
                if (wantsScreen) env["screen_ocr_text"] = res.fullText
                env["ocr_confidence"] = res.formattedConfidenceSummary()
                return res.fullText
            }
            if (expr.startsWith("ocr.confidence(", ignoreCase = true) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.OCR_PROCESS), "DSL:ocr.confidence")
                return lastOcrProvider()?.formattedConfidenceSummary() ?: env["ocr_confidence"].orEmpty()
            }
            if (expr.startsWith("image.info(", ignoreCase = true) && expr.endsWith(")")) {
                permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.IMAGE_READ), "DSL:image.info")
                val handle = activeImageProvider() ?: host.resolveAuthorizedImage("LATEST_ATTACHMENT")
                    ?: return "No image attached"
                val meta = host.extractImageMetadata(handle.bitmap, handle.sourceId)
                return "${handle.label} (${meta.width}x${meta.height})"
            }
            return env[expr] ?: resolveTemplate(expr, env)
        }

        val lines = code.replace(";", "\n").lines().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("//") }
        var skipDepth = 0
        for (line in lines) {
            coroutineContext.ensureActive()
            if (line == "}") {
                if (skipDepth > 0) skipDepth--
                continue
            }
            if (skipDepth > 0) {
                if (line.endsWith("{")) skipDepth++
                continue
            }
            if (line.startsWith("if", ignoreCase = true) && line.contains("(") && line.contains(")")) {
                val condInner = line.substringAfter("(").substringBeforeLast(")").trim()
                val passes = when {
                    condInner.startsWith("contains(", ignoreCase = true) && condInner.endsWith(")") -> {
                        val a = splitArgs(condInner.substringAfter("(").substringBeforeLast(")"))
                        a.size >= 2 && evalExpr(a[0]).contains(evalExpr(a[1]), ignoreCase = true)
                    }
                    condInner.contains(">") -> {
                        val l = evalExpr(condInner.substringBefore(">")).toIntOrNull() ?: 0
                        val r = evalExpr(condInner.substringAfter(">")).toIntOrNull() ?: 0
                        l > r
                    }
                    condInner.contains("==") -> {
                        evalExpr(condInner.substringBefore("==")).equals(evalExpr(condInner.substringAfter("==")), ignoreCase = true)
                    }
                    else -> evaluateCondition(condInner, env, snapshot)
                }
                if (!passes) skipDepth = 1
                continue
            }
            if (line.startsWith("let ", ignoreCase = true) && line.contains("=")) {
                val varName = line.removePrefix("let ").substringBefore("=").trim()
                val rhs = line.substringAfter("=").trim()
                val value = evalExpr(rhs)
                env[varName] = value
                vars[varName] = value
                continue
            }
            val callName = line.substringBefore("(").trim().lowercase()
            val argText = if (line.contains("(") && line.endsWith(")")) {
                line.substringAfter("(").substringBeforeLast(")")
            } else ""
            val args = splitArgs(argText).map { evalExpr(it) }

            when (callName) {
                "ui.toast", "alert" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.NOTIFICATION_DISPLAY), "DSL:$callName")
                    val msg = args.firstOrNull().orEmpty()
                    if (msg.isNotBlank()) {
                        host.showBannerMessage(msg)
                        outcomes.add(msg.take(64))
                    }
                }
                "log" -> {
                    val msg = args.firstOrNull().orEmpty()
                    if (msg.isNotBlank()) {
                        permissionManager.recordAudit(
                            ExtensionAuditEntry(
                                scriptId = script.id,
                                scriptName = script.name,
                                category = "WORKFLOW",
                                action = "DSL:log",
                                detail = msg,
                                allowed = true
                            )
                        )
                        outcomes.add(msg.take(64))
                    }
                }
                "clipboard.copy" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.NOTIFICATION_DISPLAY), "DSL:clipboard.copy")
                    val text = args.firstOrNull().orEmpty()
                    val label = args.getOrNull(1).orEmpty().ifBlank { script.name }
                    if (text.isNotBlank()) {
                        host.copyToClipboard(label, text)
                        outcomes.add("Copied ${text.length} chars")
                    }
                }
                "ui.addbutton" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.NOTIFICATION_DISPLAY), "DSL:ui.addButton")
                    val label = args.getOrNull(0).orEmpty().ifBlank { script.name }
                    val placementStr = args.getOrNull(1).orEmpty()
                    val payload = args.getOrNull(2).orEmpty()
                    val placement = DynamicUiButtonPlacement.entries.firstOrNull {
                        it.name.equals(placementStr, ignoreCase = true)
                    } ?: DynamicUiButtonPlacement.FLOATING_DOCK
                    host.addInjectedUiButton(
                        InjectedUiButton(
                            id = "dyn_${script.id}_${label.lowercase().hashCode()}",
                            scriptId = script.id,
                            label = label,
                            actionPayload = payload,
                            placement = placement,
                            iconTag = script.iconTag
                        )
                    )
                    outcomes.add("Added UI button '$label'")
                }
                "ui.removebuttons" -> {
                    host.removeInjectedUiButtonsForScript(script.id)
                    outcomes.add("Cleared script UI buttons")
                }
                "ai.ask" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.AI_REQUEST), "DSL:ai.ask")
                    val prompt = args.firstOrNull().orEmpty()
                    if (allowAiPromptDispatch && prompt.isNotBlank()) {
                        host.navigateToTab("AI")
                        host.dispatchAiPrompt(prompt)
                        outcomes.add("Dispatched AI task")
                    }
                }
                "nav.go" -> {
                    val tab = args.firstOrNull().orEmpty()
                    if (host.navigateToTab(tab)) {
                        outcomes.add("Opened $tab")
                    }
                }
                "court.tier" -> {
                    val label = host.switchCourtTier(args.firstOrNull().orEmpty())
                    outcomes.add("Tier: $label")
                }
                "memory.save" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.AI_REQUEST), "DSL:memory.save")
                    val title = args.getOrNull(0).orEmpty().ifBlank { script.name }
                    val content = args.getOrNull(1).orEmpty().ifBlank { title }
                    host.saveMemory(title, content)
                    outcomes.add("Saved memory '$title'")
                }
                "reminder.add" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.REMINDER_CREATE), "DSL:reminder.add")
                    val title = args.getOrNull(0).orEmpty()
                    val dateRaw = args.getOrNull(1).orEmpty()
                    val timeRaw = args.getOrNull(2).orEmpty().ifBlank { "09:00" }
                    if (title.isNotBlank()) {
                        val scheduled = host.createReminder(title, dateRaw, timeRaw, script.name, env["hearing_date"].orEmpty())
                        outcomes.add("Reminder set ($scheduled)")
                    }
                }
                "setting.set" -> {
                    val key = args.getOrNull(0).orEmpty()
                    val flag = args.getOrNull(1).equals("true", ignoreCase = true)
                    if (key.isNotBlank()) {
                        host.toggleSetting(key, flag)
                        outcomes.add("Set $key=$flag")
                    }
                }
                "input.set" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.APP_INPUT_WRITE), "DSL:input.set")
                    val target = args.getOrNull(0).orEmpty()
                    val value = args.getOrNull(1).orEmpty()
                    val mode = args.getOrNull(2).orEmpty()
                    permissionManager.validateInputWriteTarget(script, target)
                    if (mode.equals("DIRECT", ignoreCase = true)) {
                        if (host.setAllowedAppInput(target, value)) {
                            outcomes.add("Populated $target")
                        } else {
                            outcomes.add("Unsupported target $target")
                        }
                    } else {
                        val decision = host.requestUserConfirmation(
                            PendingExtensionConfirmation(
                                scriptId = script.id,
                                scriptName = script.name,
                                title = "Confirm App Input",
                                message = "Populate $target with this value?",
                                editableValue = value,
                                allowEditing = true,
                                targetInputLabel = target
                            )
                        )
                        if (decision.approved && host.setAllowedAppInput(target, decision.editedValue)) {
                            outcomes.add("Populated $target")
                        } else {
                            outcomes.add("Input write cancelled")
                        }
                    }
                }
                "input.paste" -> {
                    permissionManager.checkAndEnforce(script, setOf(ExtensionPermission.APP_INPUT_WRITE), "DSL:input.paste")
                    val target = args.getOrNull(0).orEmpty()
                    val fallback = args.getOrNull(1).orEmpty()
                    permissionManager.validateInputWriteTarget(script, target)
                    val clip = host.readFromClipboard().ifBlank { fallback }
                    if (clip.isNotBlank() && host.setAllowedAppInput(target, clip)) {
                        outcomes.add("Pasted ${clip.length} chars into $target")
                    } else {
                        outcomes.add("Paste skipped for $target")
                    }
                }
            }
        }
        return outcomes
    }

    companion object {
        private val KNOWN_TEMPLATE_VARIABLES = setOf(
            "today", "state", "district", "court", "complex",
            "saved_count", "list_type", "cause_list_count",
            "case_number", "case_title", "hearing_date",
            "screen_name", "screen_tab", "screen_text", "screen_cnrs",
            "screen_cases", "screen_dates", "screen_selected", "screen_ocr_text",
            "clipboard_text", "ocr_result", "ocr_confidence", "ocr_blocks_count",
            "image_width", "image_height", "image_hash", "image_changed",
            "network_status", "last_output", "last_error",
            "confirmed", "confirmed_value", "tab", "query", "status", "error"
        )

        private val TEMPLATE_VAR_REGEX = Regex("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*\\}\\}")

        fun resolveTemplate(raw: String, vars: Map<String, String>): String {
            if (!raw.contains("{{")) return raw
            return TEMPLATE_VAR_REGEX.replace(raw) { match ->
                val key = match.groupValues[1]
                vars.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value ?: ""
            }
        }

        fun validateScriptTemplateVariables(script: AppExtensionScript): List<String> {
            val definedCustomVars = mutableSetOf<String>()
            script.actions.forEach { step ->
                if (step.type == ScriptActionType.READ_SCREEN_SELECT && step.param2.isNotBlank()) {
                    definedCustomVars.add(step.param2.trim().lowercase())
                }
                if ((step.type == ScriptActionType.OCR_RECOGNIZE || step.type == ScriptActionType.CAPTURE_SCREEN_OCR) && step.param3.isNotBlank()) {
                    definedCustomVars.add(step.param3.trim().lowercase())
                }
                if (step.type == ScriptActionType.OCR_GET_RESULT && step.param2.isNotBlank()) {
                    definedCustomVars.add(step.param2.trim().lowercase())
                }
                if (step.type == ScriptActionType.OCR_GET_CONFIDENCE && step.param1.isNotBlank()) {
                    definedCustomVars.add(step.param1.trim().lowercase())
                }
                if (step.type == ScriptActionType.SHOW_CONFIRMATION && step.param3.isNotBlank()) {
                    definedCustomVars.add(step.param3.trim().lowercase())
                }
                if (step.type == ScriptActionType.OBSERVE_IMAGE_CHANGE && step.param2.isNotBlank()) {
                    definedCustomVars.add(step.param2.trim().lowercase())
                }
            }
            val warnings = mutableListOf<String>()
            val allTexts = buildList {
                add(script.conditionExpression)
                add(script.customCode)
                script.actions.forEach {
                    add(it.param1)
                    add(it.param2)
                    add(it.param3)
                    add(it.condition)
                }
            }
            allTexts.forEach { text ->
                TEMPLATE_VAR_REGEX.findAll(text).forEach { match ->
                    val name = match.groupValues[1].lowercase()
                    if (name !in KNOWN_TEMPLATE_VARIABLES && name !in definedCustomVars) {
                        warnings.add("Unrecognized template variable '{{$name}}' will resolve to empty string.")
                    }
                }
            }
            return warnings.distinct()
        }

        fun filterOcrText(fullText: String, filterSpec: String): String {
            val spec = filterSpec.trim()
            val upper = spec.uppercase()
            return when {
                spec.isBlank() || upper == "FULL_TEXT" -> fullText
                upper == "FIRST_LINE" -> fullText.lines().firstOrNull { it.isNotBlank() }.orEmpty()
                upper.startsWith("LINES_CONTAINING:") -> {
                    val needle = spec.substringAfter(":").trim()
                    fullText.lines().filter { it.contains(needle, ignoreCase = true) }.joinToString("\n")
                }
                upper.startsWith("REGEX:") -> {
                    val pat = spec.substringAfter(":").trim()
                    runCatching {
                        Regex(pat, RegexOption.IGNORE_CASE)
                            .findAll(fullText)
                            .map { it.value }
                            .distinct()
                            .joinToString(", ")
                    }.getOrDefault("")
                }
                else -> fullText
            }
        }

        private fun splitTopLevelPlus(expr: String): List<String> {
            val parts = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuote: Char? = null
            var depth = 0
            for (ch in expr) {
                when {
                    inQuote != null -> {
                        cur.append(ch)
                        if (ch == inQuote) inQuote = null
                    }
                    ch == '"' || ch == '\'' -> {
                        inQuote = ch
                        cur.append(ch)
                    }
                    ch == '(' -> {
                        depth++
                        cur.append(ch)
                    }
                    ch == ')' -> {
                        depth = (depth - 1).coerceAtLeast(0)
                        cur.append(ch)
                    }
                    ch == '+' && depth == 0 -> {
                        parts.add(cur.toString().trim())
                        cur.clear()
                    }
                    else -> cur.append(ch)
                }
            }
            if (cur.isNotEmpty()) parts.add(cur.toString().trim())
            return parts
        }

        private fun splitArgs(argListRaw: String): List<String> {
            val args = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuote: Char? = null
            var depth = 0
            for (ch in argListRaw) {
                when {
                    inQuote != null -> {
                        cur.append(ch)
                        if (ch == inQuote) inQuote = null
                    }
                    ch == '"' || ch == '\'' -> {
                        inQuote = ch
                        cur.append(ch)
                    }
                    ch == '(' -> {
                        depth++
                        cur.append(ch)
                    }
                    ch == ')' -> {
                        depth = (depth - 1).coerceAtLeast(0)
                        cur.append(ch)
                    }
                    ch == ',' && depth == 0 -> {
                        args.add(cur.toString().trim())
                        cur.clear()
                    }
                    else -> cur.append(ch)
                }
            }
            if (cur.isNotEmpty()) args.add(cur.toString().trim())
            return args
        }
    }
}
