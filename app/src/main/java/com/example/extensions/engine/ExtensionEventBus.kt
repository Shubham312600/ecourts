package com.example.extensions.engine

import com.example.data.ActiveWorkflowStatus
import com.example.data.AppExtensionScript
import com.example.data.ExtensionAuditEntry
import com.example.data.ScriptTriggerEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

data class ExtensionEvent(
    val id: String = UUID.randomUUID().toString(),
    val type: ScriptTriggerEvent,
    val payload: Map<String, String> = emptyMap(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val dedupKey: String = "${type.name}:${payload.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }}"
)

data class RegisteredEventListenerInfo(
    val scriptId: String,
    val scriptName: String,
    val trigger: ScriptTriggerEvent,
    val priority: Int,
    val enabled: Boolean,
    val conditionExpression: String
)

data class EventDispatchResult(
    val eventId: String,
    val triggeredScriptIds: List<String>,
    val skippedReason: String? = null
)

/**
 * Advanced Event Observer Engine 2.0 for eCourts AI extensions.
 * Guarantees:
 * - Reliable event routing (including v1 <-> v2 trigger aliases)
 * - Duplicate event suppression within configurable debounce window
 * - Infinite event loop guard (bounded dispatch depth & active re-entrancy check)
 * - Predictable execution order (priority DESC, createdAtMillis ASC, id ASC)
 * - Independent per-extension error isolation
 * - Non-blocking coroutine execution with per-run cancellation
 */
class ExtensionEventBus(
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val permissionManager: ExtensionPermissionManager,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val defaultDedupWindowMs: Long = 350L
) {
    private val recentEvents = CopyOnWriteArrayList<ExtensionEvent>()
    private val lastDedupTimestamps = ConcurrentHashMap<String, Long>()
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeRunStatuses = ConcurrentHashMap<String, ActiveWorkflowStatus>()
    private val runningScriptIds = ConcurrentHashMap.newKeySet<String>()
    private val currentDispatchDepth = AtomicInteger(0)

    fun listRegisteredListeners(scripts: List<AppExtensionScript>): List<RegisteredEventListenerInfo> {
        return scripts
            .sortedWith(
                compareByDescending<AppExtensionScript> { it.configuration.priority }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
            .map {
                RegisteredEventListenerInfo(
                    scriptId = it.id,
                    scriptName = it.name,
                    trigger = it.trigger,
                    priority = it.configuration.priority,
                    enabled = it.enabled,
                    conditionExpression = it.conditionExpression
                )
            }
    }

    fun getRecentEvents(): List<ExtensionEvent> = recentEvents.toList()

    fun getActiveRuns(): List<ActiveWorkflowStatus> = activeRunStatuses.values.sortedBy { it.startedAtMillis }

    fun updateRunStatus(status: ActiveWorkflowStatus) {
        activeRunStatuses[status.runId] = status
    }

    fun cancelRun(runId: String): Boolean {
        val job = activeJobs.remove(runId)
        activeRunStatuses.remove(runId)
        return if (job != null) {
            job.cancel(CancellationException("Workflow cancelled by user"))
            true
        } else {
            false
        }
    }

    fun cancelAllRuns() {
        val keys = activeJobs.keys.toList()
        keys.forEach { cancelRun(it) }
        runningScriptIds.clear()
        activeRunStatuses.clear()
    }

    /**
     * Dispatches an application event asynchronously to all matching enabled extensions
     * in deterministic priority order without blocking the Android main thread.
     */
    fun dispatch(
        event: ExtensionEvent,
        scripts: List<AppExtensionScript>,
        engineEnabled: Boolean,
        extraCandidateEvents: Set<ScriptTriggerEvent> = emptySet(),
        conditionEvaluator: (AppExtensionScript, ExtensionEvent) -> Boolean,
        onStatusChanged: ((List<ActiveWorkflowStatus>) -> Unit)? = null,
        executor: suspend (runId: String, script: AppExtensionScript, event: ExtensionEvent) -> Unit
    ): EventDispatchResult {
        if (!engineEnabled) {
            return EventDispatchResult(event.id, emptyList(), skippedReason = "Scripts engine disabled")
        }

        val now = clockMillis()
        // 1. Duplicate event suppression
        val lastFiredAt = lastDedupTimestamps[event.dedupKey]
        if (lastFiredAt != null && (now - lastFiredAt) < defaultDedupWindowMs) {
            return EventDispatchResult(event.id, emptyList(), skippedReason = "Duplicate event suppressed")
        }
        lastDedupTimestamps[event.dedupKey] = now
        if (lastDedupTimestamps.size > MAX_DEDUP_KEYS) {
            lastDedupTimestamps.entries.removeIf { (now - it.value) > 15_000L }
        }

        // 2. Infinite loop guard
        val depth = currentDispatchDepth.get()
        if (depth >= MAX_EVENT_DISPATCH_DEPTH) {
            permissionManager.recordAudit(
                ExtensionAuditEntry(
                    scriptId = "system",
                    scriptName = "Event Observer 2.0",
                    category = "EVENT",
                    action = event.type.name,
                    detail = "Blocked recursive event loop at depth $depth.",
                    allowed = false
                )
            )
            return EventDispatchResult(event.id, emptyList(), skippedReason = "Loop guard triggered")
        }

        recordRecentEvent(event)

        val matchedEvents = event.type.equivalentTriggers() + extraCandidateEvents.flatMap { it.equivalentTriggers() }
        val candidates = scripts
            .filter { script ->
                script.enabled &&
                    script.trigger in matchedEvents &&
                    script.id !in runningScriptIds &&
                    runCatching { conditionEvaluator(script, event) }.getOrDefault(false)
            }
            .sortedWith(
                compareByDescending<AppExtensionScript> { it.configuration.priority }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )

        if (candidates.isEmpty()) {
            return EventDispatchResult(event.id, emptyList())
        }

        val batchRunId = "batch_${event.id}"
        val job = scope.launch(dispatcher + SupervisorJob()) {
            currentDispatchDepth.incrementAndGet()
            try {
                for (script in candidates) {
                    val runId = "${script.id}_${UUID.randomUUID().toString().take(8)}"
                    if (!runningScriptIds.add(script.id)) {
                        continue
                    }
                    val initialStatus = ActiveWorkflowStatus(
                        runId = runId,
                        scriptId = script.id,
                        scriptName = script.name,
                        triggerLabel = event.type.badge,
                        currentStepIndex = 0,
                        totalSteps = script.actions.size + if (script.customCode.isNotBlank()) 1 else 0,
                        currentActionLabel = "Running…"
                    )
                    activeRunStatuses[runId] = initialStatus
                    onStatusChanged?.invoke(getActiveRuns())
                    try {
                        executor(runId, script, event)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        // Error isolation: never allow one extension failure to stop subsequent listeners
                        permissionManager.recordAudit(
                            ExtensionAuditEntry(
                                scriptId = script.id,
                                scriptName = script.name,
                                category = "WORKFLOW",
                                action = event.type.name,
                                detail = "Isolated failure: ${err.localizedMessage ?: err.javaClass.simpleName}",
                                allowed = false
                            )
                        )
                    } finally {
                        runningScriptIds.remove(script.id)
                        activeRunStatuses.remove(runId)
                        onStatusChanged?.invoke(getActiveRuns())
                    }
                }
            } finally {
                currentDispatchDepth.decrementAndGet()
                activeJobs.remove(batchRunId)
                onStatusChanged?.invoke(getActiveRuns())
            }
        }

        activeJobs[batchRunId] = job
        return EventDispatchResult(
            eventId = event.id,
            triggeredScriptIds = candidates.map { it.id }
        )
    }

    /**
     * Launches a single manually-invoked workflow asynchronously with full tracking & cancellation.
     */
    fun launchManualRun(
        script: AppExtensionScript,
        event: ExtensionEvent,
        onStatusChanged: ((List<ActiveWorkflowStatus>) -> Unit)? = null,
        executor: suspend (runId: String, script: AppExtensionScript, event: ExtensionEvent) -> Unit
    ): String {
        val runId = "manual_${script.id}_${UUID.randomUUID().toString().take(8)}"
        val status = ActiveWorkflowStatus(
            runId = runId,
            scriptId = script.id,
            scriptName = script.name,
            triggerLabel = event.type.badge,
            currentStepIndex = 0,
            totalSteps = script.actions.size + if (script.customCode.isNotBlank()) 1 else 0,
            currentActionLabel = "Initializing…"
        )
        activeRunStatuses[runId] = status
        onStatusChanged?.invoke(getActiveRuns())

        val job = scope.launch(dispatcher + SupervisorJob()) {
            runningScriptIds.add(script.id)
            try {
                executor(runId, script, event)
            } finally {
                runningScriptIds.remove(script.id)
                activeRunStatuses.remove(runId)
                activeJobs.remove(runId)
                onStatusChanged?.invoke(getActiveRuns())
            }
        }
        activeJobs[runId] = job
        return runId
    }

    private fun recordRecentEvent(event: ExtensionEvent) {
        recentEvents.add(0, event)
        while (recentEvents.size > MAX_RECENT_EVENTS) {
            recentEvents.removeAt(recentEvents.lastIndex)
        }
    }

    companion object {
        private const val MAX_EVENT_DISPATCH_DEPTH = 3
        private const val MAX_RECENT_EVENTS = 60
        private const val MAX_DEDUP_KEYS = 200
    }
}
