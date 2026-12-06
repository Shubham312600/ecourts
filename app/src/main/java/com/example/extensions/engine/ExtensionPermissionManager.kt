package com.example.extensions.engine

import com.example.data.AppExtensionScript
import com.example.data.ExtensionAuditEntry
import com.example.data.ExtensionPermission
import com.example.data.ScriptActionType
import java.util.concurrent.CopyOnWriteArrayList

class PermissionDeniedException(
    val scriptId: String,
    val scriptName: String,
    val missingPermissions: Set<ExtensionPermission>,
    val actionLabel: String
) : SecurityException(
    "Permission denied for '${scriptName}' on '$actionLabel': requires ${missingPermissions.joinToString(", ") { it.name }}."
)

/**
 * Granular capability & security enforcement engine for eCourts AI Extensions Engine 2.0.
 * - Verifies every action & DSL call against the script's granted permissions.
 * - Blocks unauthorized actions with structured errors & audit entries.
 * - Enforces CAPTCHA input/image protection boundaries.
 */
class ExtensionPermissionManager(
    private val onAuditEntryRecorded: ((ExtensionAuditEntry) -> Unit)? = null
) {
    private val auditLog = CopyOnWriteArrayList<ExtensionAuditEntry>()

    fun requiredPermissionsForAction(actionType: ScriptActionType): Set<ExtensionPermission> = when (actionType) {
        ScriptActionType.READ_SCREEN_SELECT,
        ScriptActionType.WAIT_FOR_SCREEN_STATE -> setOf(ExtensionPermission.SCREEN_READ)

        ScriptActionType.READ_IMAGE,
        ScriptActionType.OCR_PREPROCESS_IMAGE,
        ScriptActionType.OBSERVE_IMAGE_CHANGE -> setOf(ExtensionPermission.IMAGE_READ)

        ScriptActionType.CAPTURE_SCREEN_OCR -> setOf(
            ExtensionPermission.SCREEN_READ,
            ExtensionPermission.IMAGE_READ,
            ExtensionPermission.OCR_PROCESS
        )

        ScriptActionType.OCR_RECOGNIZE,
        ScriptActionType.OCR_GET_RESULT,
        ScriptActionType.OCR_GET_CONFIDENCE -> setOf(
            ExtensionPermission.IMAGE_READ,
            ExtensionPermission.OCR_PROCESS
        )

        ScriptActionType.SET_APP_INPUT,
        ScriptActionType.PASTE_FROM_CLIPBOARD -> setOf(ExtensionPermission.APP_INPUT_WRITE)

        ScriptActionType.SHOW_ALERT_BANNER,
        ScriptActionType.SHOW_CONFIRMATION,
        ScriptActionType.ADD_UI_BUTTON,
        ScriptActionType.COPY_RESULT -> setOf(ExtensionPermission.NOTIFICATION_DISPLAY)

        ScriptActionType.CREATE_REMINDER -> setOf(ExtensionPermission.REMINDER_CREATE)

        ScriptActionType.RUN_AI_PROMPT,
        ScriptActionType.APPEND_PROMPT_INSTRUCTION,
        ScriptActionType.REMEMBER_FACT,
        ScriptActionType.SUMMARIZE_CAUSE_LIST -> setOf(ExtensionPermission.AI_REQUEST)

        ScriptActionType.RUN_CUSTOM_CODE,
        ScriptActionType.NAVIGATE_TAB,
        ScriptActionType.SWITCH_COURT_TIER,
        ScriptActionType.TOGGLE_SETTING,
        ScriptActionType.CANCEL_WORKFLOW,
        ScriptActionType.LOG_EXECUTION,
        ScriptActionType.HANDLE_ACTION_ERROR -> emptySet()
    }

    fun checkAndEnforce(
        script: AppExtensionScript,
        required: Set<ExtensionPermission>,
        actionLabel: String
    ) {
        if (required.isEmpty()) return
        val missing = required - script.grantedPermissions
        if (missing.isNotEmpty()) {
            recordAudit(
                ExtensionAuditEntry(
                    scriptId = script.id,
                    scriptName = script.name,
                    category = "PERMISSION",
                    action = actionLabel,
                    detail = "Blocked — missing permission(s): ${missing.joinToString(", ") { it.name }}",
                    allowed = false
                )
            )
            throw PermissionDeniedException(
                scriptId = script.id,
                scriptName = script.name,
                missingPermissions = missing,
                actionLabel = actionLabel
            )
        }
        recordAudit(
            ExtensionAuditEntry(
                scriptId = script.id,
                scriptName = script.name,
                category = "PERMISSION",
                action = actionLabel,
                detail = "Authorized (${required.joinToString(", ") { it.name }})",
                allowed = true
            )
        )
    }

    fun validateInputWriteTarget(script: AppExtensionScript, targetField: String) {
        if (isProtectedCaptchaInputTarget(targetField)) {
            recordAudit(
                ExtensionAuditEntry(
                    scriptId = script.id,
                    scriptName = script.name,
                    category = "SECURITY",
                    action = "SET_APP_INPUT",
                    detail = "Blocked write attempt to protected CAPTCHA input '$targetField'.",
                    allowed = false
                )
            )
            throw SecurityException(
                "Security policy: CAPTCHA input fields are protected and cannot be populated by extensions."
            )
        }
    }

    fun recordAudit(entry: ExtensionAuditEntry) {
        auditLog.add(0, entry)
        while (auditLog.size > MAX_AUDIT_ENTRIES) {
            auditLog.removeAt(auditLog.lastIndex)
        }
        onAuditEntryRecorded?.invoke(entry)
    }

    fun getAuditLogs(): List<ExtensionAuditEntry> = auditLog.toList()

    fun seedAuditLogs(entries: List<ExtensionAuditEntry>) {
        auditLog.clear()
        auditLog.addAll(entries.take(MAX_AUDIT_ENTRIES))
    }

    fun clearAuditLogs() {
        auditLog.clear()
    }

    companion object {
        private const val MAX_AUDIT_ENTRIES = 120

        fun isProtectedCaptchaInputTarget(target: String): Boolean {
            val lower = target.trim().lowercase()
            return lower.contains("captcha") ||
                lower.contains("securimage") ||
                lower.contains("verification_code")
        }
    }
}
