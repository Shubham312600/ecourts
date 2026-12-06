package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import java.util.UUID

/**
 * Unified deep-link contract shared by all 5 eCourts AI Android Home Screen Widgets
 * so tapping any widget button or list row opens MainActivity directly into the target screen/action.
 */
data class WidgetDeepLinkRequest(
    val action: String,
    val caseId: String? = null,
    val cnrNumber: String? = null,
    val scriptId: String? = null,
    val drawerTool: String? = null,
    val dateIso: String? = null,
    val nonce: String = UUID.randomUUID().toString()
)

object WidgetDeepLink {
    const val EXTRA_WIDGET_ACTION = "com.example.widget.EXTRA_WIDGET_ACTION"
    const val EXTRA_CASE_ID = "com.example.widget.EXTRA_CASE_ID"
    const val EXTRA_CASE_CNR = "com.example.widget.EXTRA_CASE_CNR"
    const val EXTRA_SCRIPT_ID = "com.example.widget.EXTRA_SCRIPT_ID"
    const val EXTRA_DRAWER_TOOL = "com.example.widget.EXTRA_DRAWER_TOOL"
    const val EXTRA_DATE_ISO = "com.example.widget.EXTRA_DATE_ISO"
    const val EXTRA_NONCE = "com.example.widget.EXTRA_NONCE"

    const val ACTION_OPEN_CASE = "OPEN_CASE"
    const val ACTION_OPEN_AI_CHAT = "OPEN_AI_CHAT"
    const val ACTION_OPEN_AI_FULLSCREEN = "OPEN_AI_FULLSCREEN"
    const val ACTION_OPEN_AI_VOICE = "OPEN_AI_VOICE"
    const val ACTION_RUN_MORNING_BRIEF = "RUN_MORNING_BRIEF"
    const val ACTION_OPEN_CNR_SEARCH = "OPEN_CNR_SEARCH"
    const val ACTION_OPEN_CAUSE_LIST = "OPEN_CAUSE_LIST"
    const val ACTION_OPEN_CALENDAR = "OPEN_CALENDAR"
    const val ACTION_OPEN_ADD_REMINDER = "OPEN_ADD_REMINDER"
    const val ACTION_OPEN_DRAWER_TOOL = "OPEN_DRAWER_TOOL"
    const val ACTION_RUN_SCRIPT = "RUN_SCRIPT"
    const val ACTION_SHARE_CASE_WHATSAPP = "SHARE_CASE_WHATSAPP"

    fun buildLaunchIntent(
        context: Context,
        action: String,
        caseId: String? = null,
        cnrNumber: String? = null,
        scriptId: String? = null,
        drawerTool: String? = null,
        dateIso: String? = null
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            this.action = "com.example.widget.LAUNCH_$action"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_WIDGET_ACTION, action)
            if (!caseId.isNullOrBlank()) putExtra(EXTRA_CASE_ID, caseId)
            if (!cnrNumber.isNullOrBlank()) putExtra(EXTRA_CASE_CNR, cnrNumber)
            if (!scriptId.isNullOrBlank()) putExtra(EXTRA_SCRIPT_ID, scriptId)
            if (!drawerTool.isNullOrBlank()) putExtra(EXTRA_DRAWER_TOOL, drawerTool)
            if (!dateIso.isNullOrBlank()) putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_NONCE, System.currentTimeMillis().toString())
        }
    }

    fun buildLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        caseId: String? = null,
        cnrNumber: String? = null,
        scriptId: String? = null,
        drawerTool: String? = null,
        dateIso: String? = null
    ): PendingIntent {
        val intent = buildLaunchIntent(
            context = context,
            action = action,
            caseId = caseId,
            cnrNumber = cnrNumber,
            scriptId = scriptId,
            drawerTool = drawerTool,
            dateIso = dateIso
        )
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun parse(intent: Intent?): WidgetDeepLinkRequest? {
        if (intent == null) return null
        val action = intent.getStringExtra(EXTRA_WIDGET_ACTION)?.trim()
        if (action.isNullOrBlank()) return null
        return WidgetDeepLinkRequest(
            action = action,
            caseId = intent.getStringExtra(EXTRA_CASE_ID)?.trim()?.takeIf { it.isNotBlank() },
            cnrNumber = intent.getStringExtra(EXTRA_CASE_CNR)?.trim()?.takeIf { it.isNotBlank() },
            scriptId = intent.getStringExtra(EXTRA_SCRIPT_ID)?.trim()?.takeIf { it.isNotBlank() },
            drawerTool = intent.getStringExtra(EXTRA_DRAWER_TOOL)?.trim()?.takeIf { it.isNotBlank() },
            dateIso = intent.getStringExtra(EXTRA_DATE_ISO)?.trim()?.takeIf { it.isNotBlank() },
            nonce = intent.getStringExtra(EXTRA_NONCE)?.trim().orEmpty().ifBlank { UUID.randomUUID().toString() }
        )
    }

    fun clearFromIntent(intent: Intent?) {
        intent?.removeExtra(EXTRA_WIDGET_ACTION)
        intent?.removeExtra(EXTRA_CASE_ID)
        intent?.removeExtra(EXTRA_CASE_CNR)
        intent?.removeExtra(EXTRA_SCRIPT_ID)
        intent?.removeExtra(EXTRA_DRAWER_TOOL)
        intent?.removeExtra(EXTRA_DATE_ISO)
    }
}
