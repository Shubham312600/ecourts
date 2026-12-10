package com.example.shortcuts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.widget.WidgetDeepLink

enum class PinShortcutOutcome {
    REQUESTED,
    UNSUPPORTED_LAUNCHER,
    FAILED
}

/**
 * Bridges ShortcutEngine models into Android OS launcher surfaces:
 * 1. Dynamic app-icon long-press shortcuts (top 4 enabled shortcuts).
 * 2. Unlimited pinned Home Screen shortcut icons via ShortcutManagerCompat.
 */
object AndroidShortcutBridge {

    fun syncDynamicLauncherShortcuts(
        context: Context,
        shortcuts: List<AppShortcut>,
        enabled: Boolean
    ) {
        val appContext = context.applicationContext
        runCatching {
            if (!enabled) {
                ShortcutManagerCompat.removeAllDynamicShortcuts(appContext)
                return
            }
            val topFour = ShortcutEngine.topLauncherShortcuts(shortcuts, maxCount = 4)
            val infos = topFour.mapIndexed { rank, sc ->
                buildShortcutInfo(appContext, sc, rank)
            }
            ShortcutManagerCompat.setDynamicShortcuts(appContext, infos)
        }
    }

    fun requestPinShortcutToHomeScreen(
        context: Context,
        shortcut: AppShortcut
    ): PinShortcutOutcome {
        val appContext = context.applicationContext
        return runCatching {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(appContext)) {
                return PinShortcutOutcome.UNSUPPORTED_LAUNCHER
            }
            val pinId = "pin_${sanitizeShortcutId(shortcut.id)}"
            val info = buildShortcutInfo(
                context = appContext,
                shortcut = shortcut.copy(id = pinId),
                rank = 0
            )
            val ok = ShortcutManagerCompat.requestPinShortcut(appContext, info, null)
            if (ok) PinShortcutOutcome.REQUESTED else PinShortcutOutcome.FAILED
        }.getOrDefault(PinShortcutOutcome.FAILED)
    }

    private fun buildShortcutInfo(
        context: Context,
        shortcut: AppShortcut,
        rank: Int
    ): ShortcutInfoCompat {
        val intent = WidgetDeepLink.buildShortcutLaunchIntent(context, shortcut)
        val icon = createShortcutBadgeIcon(shortcut)
        return ShortcutInfoCompat.Builder(context, sanitizeShortcutId(shortcut.id))
            .setShortLabel(shortcut.shortLauncherLabel())
            .setLongLabel(shortcut.longLauncherLabel())
            .setIcon(icon)
            .setIntent(intent)
            .setRank(rank)
            .build()
    }

    private fun createShortcutBadgeIcon(shortcut: AppShortcut): IconCompat {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val (startColor, endColor, ringColor, glyph) = when (shortcut.iconKey) {
            ShortcutIconKey.EVENT_NOTE -> Quad(0xFF071B49.toInt(), 0xFF0E4FA8.toInt(), 0xFF00D5E8.toInt(), "CL")
            ShortcutIconKey.SEARCH -> Quad(0xFF071B49.toInt(), 0xFF1D4ED8.toInt(), 0xFF38BDF8.toInt(), "CNR")
            ShortcutIconKey.MIC -> Quad(0xFF08203E.toInt(), 0xFF0F766E.toInt(), 0xFF2DD4BF.toInt(), "AI")
            ShortcutIconKey.SPARKLES -> Quad(0xFF1E1B4B.toInt(), 0xFF4338CA.toInt(), 0xFFF5C451.toInt(), "AI")
            ShortcutIconKey.BRIEFCASE -> Quad(0xFF071B49.toInt(), 0xFF1E3A8A.toInt(), 0xFFF5C451.toInt(), "DOC")
            ShortcutIconKey.DESCRIPTION -> Quad(0xFF0F172A.toInt(), 0xFF1D4ED8.toInt(), 0xFF93C5FD.toInt(), "DRF")
            ShortcutIconKey.BALANCE -> Quad(0xFF1E1B4B.toInt(), 0xFF312E81.toInt(), 0xFFFBBF24.toInt(), "BNS")
            ShortcutIconKey.GAVEL -> Quad(0xFF071B49.toInt(), 0xFF1E3A8A.toInt(), 0xFFF5C451.toInt(), "CRT")
            ShortcutIconKey.DIRECTIONS_CAR -> Quad(0xFF064E3B.toInt(), 0xFF047857.toInt(), 0xFF34D399.toInt(), "RC")
            ShortcutIconKey.RECEIPT -> Quad(0xFF064E3B.toInt(), 0xFF0F766E.toInt(), 0xFF2DD4BF.toInt(), "CHL")
            ShortcutIconKey.SWAP -> Quad(0xFF071B49.toInt(), 0xFF0F766E.toInt(), 0xFF00D5E8.toInt(), "SW")
            ShortcutIconKey.BOOKMARK -> Quad(0xFF3B1D0A.toInt(), 0xFF92400E.toInt(), 0xFFFBBF24.toInt(), "CAS")
            ShortcutIconKey.STAR -> Quad(0xFF071B49.toInt(), 0xFF1D4ED8.toInt(), 0xFFF5C451.toInt(), "★")
            ShortcutIconKey.COMMAND -> Quad(0xFF071B49.toInt(), 0xFF0E4FA8.toInt(), 0xFF00D5E8.toInt(), "⌘")
            ShortcutIconKey.BOLT -> Quad(0xFF071B49.toInt(), 0xFF1D4ED8.toInt(), 0xFF00D5E8.toInt(), "⚡")
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                startColor, endColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Inner crest ring centered safely inside adaptive icon safe zone
        val cx = size / 2f
        val cy = size / 2f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = ringColor
        }
        canvas.drawCircle(cx, cy, 48f, ringPaint)

        // Subtle inner pill glow
        val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(cx - 42f, cy - 42f, cx + 42f, cy + 42f), 42f, 42f, innerFill)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = if (glyph.length >= 3) 34f else 42f
        }
        val textBounds = android.graphics.Rect()
        textPaint.getTextBounds(glyph, 0, glyph.length, textBounds)
        val textY = cy - textBounds.exactCenterY()
        canvas.drawText(glyph, cx, textY, textPaint)

        return IconCompat.createWithAdaptiveBitmap(bmp)
    }

    private data class Quad(
        val start: Int,
        val end: Int,
        val ring: Int,
        val glyph: String
    )
}
