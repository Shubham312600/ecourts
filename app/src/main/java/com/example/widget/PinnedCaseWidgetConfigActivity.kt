package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CachedHearingAlarmTarget
import com.example.data.LocalUserDataStore
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ECourtsAiTheme
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite

/**
 * Configuration Activity launched automatically when the user adds or reconfigures
 * a Pinned Case Countdown Widget (Widget 4) on their Android home screen.
 */
class PinnedCaseWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))

        val store = LocalUserDataStore(applicationContext)
        val snapshot = store.loadWidgetDocketSnapshot()
        val cases = snapshot.savedCasesSummary.ifEmpty { snapshot.upcomingHearings }
        val currentPinnedId = store.getPinnedCaseIdForWidget(appWidgetId)

        setContent {
            ECourtsAiTheme {
                PinnedCasePickerScreen(
                    cases = cases,
                    currentlyPinnedCaseId = currentPinnedId,
                    onSelectCase = { selected ->
                        store.savePinnedCaseIdForWidget(appWidgetId, selected.caseId)
                        confirmWidgetAndFinish()
                    },
                    onUseAutoNextHearing = {
                        store.removePinnedCaseIdForWidget(appWidgetId)
                        confirmWidgetAndFinish()
                    },
                    onCancel = { finish() }
                )
            }
        }
    }

    private fun confirmWidgetAndFinish() {
        val manager = AppWidgetManager.getInstance(applicationContext)
        PinnedCaseWidgetProvider.updateWidget(applicationContext, manager, appWidgetId)
        val resultIntent = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}

@Composable
private fun PinnedCasePickerScreen(
    cases: List<CachedHearingAlarmTarget>,
    currentlyPinnedCaseId: String?,
    onSelectCase: (CachedHearingAlarmTarget) -> Unit,
    onUseAutoNextHearing: () -> Unit,
    onCancel: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(cases, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            cases
        } else {
            cases.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.caseNumber.contains(q, ignoreCase = true) ||
                    it.cnrNumber.contains(q, ignoreCase = true) ||
                    it.courtHall.contains(q, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A245E))
                )
            )
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = null,
                    tint = CyanHighlight,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Pin Case to Home Screen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite
                    )
                    Text(
                        text = "Choose any saved case for live countdown tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB8D4FF)
                    )
                }
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = PureWhite)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = { Text("Search case number, party, or CNR…", color = Color(0xFF9EC5FF)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CyanHighlight) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                focusedBorderColor = CyanHighlight,
                unfocusedBorderColor = Color(0xFF3462B5),
                focusedContainerColor = Color(0xFF0D2A6B),
                unfocusedContainerColor = Color(0xFF0D2A6B)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onUseAutoNextHearing,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF154296),
                contentColor = PureWhite
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Gavel, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Auto-Track Next Upcoming Hearing", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (cases.isEmpty()) "No saved cases synced yet" else "No matching cases",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap 'Auto-Track Next Upcoming Hearing' above to place the widget now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB8D4FF)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(filtered, key = { idx, item -> "${idx}_${item.caseId}" }) { _, item ->
                    val isSelected = item.caseId == currentlyPinnedCaseId
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFF164299) else Color(0xFF0E2C6E)
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) CyanHighlight else Color(0xFF2855A8)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCase(item) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.caseNumber.ifBlank { item.cnrNumber.ifBlank { "Case" } },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GoldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.nextHearingDateIso.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0x2600D5E8),
                                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = item.nextHearingDateIso,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CyanHighlight,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.title.ifBlank { item.caseNumber },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = listOf(item.courtHall, item.stage)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB8D4FF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
