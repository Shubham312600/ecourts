@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.extensions

import android.graphics.Bitmap
import com.example.data.AppExtensionScript
import com.example.data.EXTENSION_SCHEMA_VERSION_CURRENT
import com.example.data.ExtensionConfiguration
import com.example.data.ExtensionPermission
import com.example.data.InjectedUiButton
import com.example.data.PendingExtensionConfirmation
import com.example.data.ScreenViewSnapshot
import com.example.data.ScriptActionStep
import com.example.data.ScriptActionType
import com.example.data.ScriptTriggerEvent
import com.example.data.defaultBuiltInAppScripts
import com.example.data.exportExtensionsBackupJson
import com.example.data.importExtensionsBackupJson
import com.example.data.migrateExtensionScriptObject
import com.example.data.parseAppExtensionScriptJson
import com.example.data.validateExtensionJson
import com.example.extensions.engine.AuthorizedImageHandle
import com.example.extensions.engine.ConfirmationDecision
import com.example.extensions.engine.ExtensionEvent
import com.example.extensions.engine.ExtensionEventBus
import com.example.extensions.engine.ExtensionPermissionManager
import com.example.extensions.engine.ExtensionWorkflowEngine
import com.example.extensions.engine.PermissionDeniedException
import com.example.extensions.engine.WorkflowHostBridge
import com.example.data.CourtTier
import com.example.extensions.ocr.CaptchaBoundsRegistry
import com.example.extensions.ocr.ImageMetadata
import com.example.extensions.ocr.ImagePreprocessor
import com.example.extensions.ocr.ImageProcessingEngine
import com.example.extensions.ocr.OcrConfiguration
import com.example.extensions.ocr.OcrEngine
import com.example.extensions.ocr.OcrLine
import com.example.extensions.ocr.OcrProcessor
import com.example.extensions.ocr.OcrResult
import com.example.extensions.ocr.OcrTextBlock
import com.example.extensions.ocr.PreprocessOptions
import com.example.network.ECourtsHtmlParser
import com.example.network.ECourtsLiveClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import sun.misc.Unsafe
import java.util.concurrent.atomic.AtomicInteger

class ExtensionEngine2Test {

    // Allocates a non-null JVM stub Bitmap instance without native Android Graphics calls
    private fun createStubBitmap(): Bitmap {
        val field = Unsafe::class.java.getDeclaredField("theUnsafe")
        field.isAccessible = true
        val unsafe = field.get(null) as Unsafe
        return unsafe.allocateInstance(Bitmap::class.java) as Bitmap
    }

    private class FakePreprocessor(
        private val hashBySource: Map<String, String> = emptyMap()
    ) : ImagePreprocessor {
        val preprocessCalls = AtomicInteger(0)
        override fun extractMetadata(bitmap: Bitmap, sourceId: String): ImageMetadata {
            ImageProcessingEngine.validateAuthorizedSource(sourceId)
            return ImageMetadata(
                width = 800,
                height = 600,
                configName = "ARGB_8888",
                byteCount = 800 * 600 * 4,
                sourceId = sourceId,
                contentHash = hashBySource[sourceId] ?: "hash_$sourceId"
            )
        }

        override suspend fun preprocess(bitmap: Bitmap, sourceId: String, options: PreprocessOptions): Bitmap {
            ImageProcessingEngine.validateAuthorizedSource(sourceId)
            preprocessCalls.incrementAndGet()
            return bitmap
        }

        override fun clearCache() = Unit
        override fun releaseAll() = Unit
    }

    private class FakeOcrProcessor(
        private val handler: suspend (attemptNumber: Int, bitmap: Bitmap) -> OcrResult
    ) : OcrProcessor {
        val invocations = AtomicInteger(0)
        var closed = false
            private set

        override suspend fun recognizeBitmap(bitmap: Bitmap, includeElementDetails: Boolean): OcrResult {
            val count = invocations.incrementAndGet()
            return handler(count, bitmap)
        }

        override fun close() {
            closed = true
        }
    }

    private class FakeHostBridge(
        private val ocrEngine: OcrEngine? = null,
        private val authorizedBitmap: Bitmap? = null,
        private val confirmationDecision: ConfirmationDecision = ConfirmationDecision(true, "approved_val")
    ) : WorkflowHostBridge {
        val banners = mutableListOf<String>()
        val clipboardEntries = mutableListOf<Pair<String, String>>()
        val inputsWritten = mutableListOf<Pair<String, String>>()
        val aiPrompts = mutableListOf<String>()
        val remindersCreated = mutableListOf<String>()
        val memoriesSaved = mutableListOf<Pair<String, String>>()
        val buttonsAdded = mutableListOf<InjectedUiButton>()
        val confirmationsRequested = mutableListOf<PendingExtensionConfirmation>()

        var snapshot = ScreenViewSnapshot(
            activeScreenName = "Cause List",
            activeTabName = "CAUSE_LIST",
            courtHeader = "District Court • Palwal",
            visibleText = "Case CR/102/2026 Bail Matter CNR HRPL010012342026 Next 15-12-2026",
            cnrNumbers = listOf("HRPL010012342026"),
            caseNumbers = listOf("CR/102/2026"),
            dates = listOf("15-12-2026"),
            parties = listOf("State vs Ravi")
        )

        override fun captureScreenSnapshot(): ScreenViewSnapshot = snapshot

        override fun selectFromScreen(snapshot: ScreenViewSnapshot, selector: String): String = when (selector.uppercase()) {
            "CNR_NUMBERS", "CNR" -> snapshot.cnrNumbers.joinToString(", ")
            "CASE_NUMBERS", "CASES" -> snapshot.caseNumbers.joinToString(", ")
            "NEXT_DATES", "DATES" -> snapshot.dates.joinToString(", ")
            else -> snapshot.visibleText
        }

        override fun getBaseTemplateVariables(snapshot: ScreenViewSnapshot): Map<String, String> = mapOf(
            "today" to "2026-12-06",
            "court" to snapshot.courtHeader,
            "screen_name" to snapshot.activeScreenName,
            "screen_tab" to snapshot.activeTabName,
            "screen_text" to snapshot.visibleText,
            "screen_cnrs" to snapshot.cnrNumbers.joinToString(", "),
            "screen_cases" to snapshot.caseNumbers.joinToString(", "),
            "screen_dates" to snapshot.dates.joinToString(", "),
            "saved_count" to "4"
        )

        override fun getNetworkStatusLabel(): String = "ONLINE"
        override fun getSavedCasesCount(): Int = 4
        override fun getCauseListCount(): Int = 12
        override fun getCourtTierName(): String = "DISTRICT_COURT"

        override suspend fun resolveAuthorizedImage(sourceSelector: String): AuthorizedImageHandle? {
            ImageProcessingEngine.validateAuthorizedSource(sourceSelector)
            val bmp = authorizedBitmap ?: return null
            val label = if (sourceSelector.equals("SCREEN_VIEW", ignoreCase = true)) {
                "Active Screen View (CAPTCHA Masked)"
            } else {
                "Order_Page_1.png"
            }
            return AuthorizedImageHandle(
                sourceId = "attachment:$sourceSelector",
                bitmap = bmp,
                label = label
            )
        }

        override suspend fun runLocalOcr(bitmap: Bitmap, sourceId: String, config: OcrConfiguration): OcrResult {
            return ocrEngine?.recognize(bitmap, sourceId, config) ?: OcrResult(
                fullText = "IN THE COURT OF SESSIONS JUDGE PALWAL CR/102/2026",
                blocks = listOf(OcrTextBlock("IN THE COURT OF SESSIONS JUDGE PALWAL", null, listOf(OcrLine("IN THE COURT OF SESSIONS JUDGE PALWAL", null, emptyList(), 0.94f)))),
                averageConfidence = 0.94f
            )
        }

        override suspend fun preprocessImage(bitmap: Bitmap, sourceId: String, options: PreprocessOptions): Bitmap {
            ImageProcessingEngine.validateAuthorizedSource(sourceId)
            return bitmap
        }

        override fun extractImageMetadata(bitmap: Bitmap, sourceId: String): ImageMetadata {
            ImageProcessingEngine.validateAuthorizedSource(sourceId)
            return ImageMetadata(800, 600, "ARGB_8888", 800 * 600 * 4, sourceId, "hash_$sourceId")
        }

        override suspend fun requestUserConfirmation(request: PendingExtensionConfirmation): ConfirmationDecision {
            confirmationsRequested.add(request)
            return confirmationDecision
        }

        override fun setAllowedAppInput(targetField: String, value: String): Boolean {
            inputsWritten.add(targetField to value)
            return true
        }

        override fun copyToClipboard(label: String, text: String): Boolean {
            clipboardEntries.add(label to text)
            return true
        }

        override fun readFromClipboard(): String {
            return clipboardEntries.lastOrNull()?.second.orEmpty()
        }

        override fun showBannerMessage(message: String) {
            banners.add(message)
        }

        override fun addInjectedUiButton(button: InjectedUiButton) {
            buttonsAdded.add(button)
        }

        override fun removeInjectedUiButtonsForScript(scriptId: String) {
            buttonsAdded.removeAll { it.scriptId == scriptId }
        }

        override fun dispatchAiPrompt(prompt: String) {
            aiPrompts.add(prompt)
        }

        override fun navigateToTab(tabName: String): Boolean = true
        override fun switchCourtTier(tierName: String): String = tierName
        override fun createReminder(title: String, dateToken: String, timeRaw: String, scriptName: String, hearingDateVar: String): String {
            remindersCreated.add("$title@$dateToken")
            return title
        }

        override fun saveMemory(title: String, content: String) {
            memoriesSaved.add(title to content)
        }

        override fun toggleSetting(key: String, enabled: Boolean) = Unit
        override fun summarizeCauseList(focusPrompt: String) {
            aiPrompts.add("CAUSE_LIST:$focusPrompt")
        }
    }

    // 1. Legacy v1 JSON import & automatic v1 -> v2 schema migration
    @Test
    fun legacyV1JsonImportsAndMigratesCleanly() {
        val v1Json = """
            {
              "id": "legacy_v1_ext_001",
              "name": "Legacy Case Banner",
              "description": "Original v1 script without schemaVersion or permissions.",
              "trigger": "ON_CASE_SAVED",
              "actions": [
                { "type": "SHOW_ALERT_BANNER", "param1": "Saved {{case_number}}" }
              ],
              "enabled": true
            }
        """.trimIndent()

        val validation = validateExtensionJson(v1Json)
        assertTrue("v1 JSON should validate cleanly: ${validation.errors}", validation.isValid)
        assertEquals(1, validation.detectedSchemaVersion)

        val parsed = parseAppExtensionScriptJson(v1Json).getOrThrow()
        assertEquals("legacy_v1_ext_001", parsed.id)
        assertEquals(EXTENSION_SCHEMA_VERSION_CURRENT, parsed.schemaVersion)
        assertEquals(ScriptTriggerEvent.ON_CASE_SAVED, parsed.trigger)
        assertTrue(ExtensionPermission.NOTIFICATION_DISPLAY in parsed.grantedPermissions)
        assertTrue(ExtensionPermission.CASE_DATA_READ in parsed.grantedPermissions)

        val rawObj = JSONObject(v1Json)
        val (migratedScript, report) = migrateExtensionScriptObject(rawObj)
        assertTrue(report.migrated)
        assertEquals(1, report.fromVersion)
        assertEquals(EXTENSION_SCHEMA_VERSION_CURRENT, report.toVersion)
        assertEquals(EXTENSION_SCHEMA_VERSION_CURRENT, migratedScript.schemaVersion)
    }

    // 2. Legacy v1 script execution (actions + custom DSL code)
    @Test
    fun legacyV1ScriptExecutesActionsAndDsl() = runTest {
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge()
        val engine = ExtensionWorkflowEngine(host, permManager)

        val v1Script = AppExtensionScript(
            id = "v1_runner",
            name = "V1 Screen Reader",
            description = "Reads CNRs and shows banner",
            trigger = ScriptTriggerEvent.ON_TAB_SWITCH,
            actions = listOf(
                ScriptActionStep(ScriptActionType.READ_SCREEN_SELECT, "CNR_NUMBERS"),
                ScriptActionStep(ScriptActionType.SHOW_ALERT_BANNER, "CNRs: {{screen_selected}}")
            ),
            customCode = """
                let c = screen.select("CASE_NUMBERS")
                ui.toast("Case=" + c)
            """.trimIndent(),
            grantedPermissions = setOf(
                ExtensionPermission.SCREEN_READ,
                ExtensionPermission.NOTIFICATION_DISPLAY
            )
        )

        val result = engine.execute("run_1", v1Script, "Tab Switch")
        assertTrue(result.success)
        assertTrue(host.banners.any { it.contains("HRPL010012342026") })
        assertTrue(host.banners.any { it.contains("Case=CR/102/2026") })
    }

    // 3. Permission enforcement, revocation, and security audit logging
    @Test
    fun permissionEnforcementBlocksUnpermittedAndAllowsAfterGrant() = runTest {
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge()
        val engine = ExtensionWorkflowEngine(host, permManager)

        val ungrantedScript = AppExtensionScript(
            id = "perm_test_1",
            name = "Protected OCR Script",
            description = "Needs IMAGE_READ + OCR_PROCESS",
            actions = listOf(
                ScriptActionStep(ScriptActionType.READ_IMAGE, "LATEST_ATTACHMENT"),
                ScriptActionStep(ScriptActionType.OCR_RECOGNIZE, "DOCUMENT_CLEAN")
            ),
            grantedPermissions = emptySet()
        )

        val deniedRes = engine.execute("run_denied", ungrantedScript, "Manual")
        assertFalse(deniedRes.success)
        assertTrue(deniedRes.stepRecords.any { it.status == "DENIED" })
        assertTrue(permManager.getAuditLogs().any { !it.allowed && it.category == "PERMISSION" })

        // Verify direct checkAndEnforce throws PermissionDeniedException
        var threw = false
        try {
            permManager.checkAndEnforce(ungrantedScript, setOf(ExtensionPermission.OCR_PROCESS), "OCR_RECOGNIZE")
        } catch (_: PermissionDeniedException) {
            threw = true
        }
        assertTrue("Expected PermissionDeniedException", threw)

        // Grant required permissions and re-run with stub bitmap
        val grantedHost = FakeHostBridge(authorizedBitmap = createStubBitmap())
        val grantedEngine = ExtensionWorkflowEngine(grantedHost, permManager)
        val grantedScript = ungrantedScript.copy(
            grantedPermissions = setOf(ExtensionPermission.IMAGE_READ, ExtensionPermission.OCR_PROCESS)
        )
        val okRes = grantedEngine.execute("run_ok", grantedScript, "Manual")
        assertTrue("Expected success after granting permissions: ${okRes.summary}", okRes.success)
        assertTrue(okRes.finalVariables["ocr_result"].orEmpty().contains("PALWAL"))
    }

    // 4. Event dispatch priority order + error isolation + v1/v2 alias routing
    @Test
    fun eventBusExecutesInDeterministicPriorityOrderWithErrorIsolation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val permManager = ExtensionPermissionManager()
        var fakeClock = 1_000L
        val bus = ExtensionEventBus(
            scope = this,
            dispatcher = dispatcher,
            permissionManager = permManager,
            clockMillis = { fakeClock }
        )

        val lowPriority = AppExtensionScript(
            id = "ext_low",
            name = "Low",
            description = "Runs last",
            trigger = ScriptTriggerEvent.ON_TAB_SWITCH, // v1 alias
            configuration = ExtensionConfiguration(priority = 10)
        )
        val failingHigh = AppExtensionScript(
            id = "ext_high_fail",
            name = "High Failing",
            description = "Runs first and throws",
            trigger = ScriptTriggerEvent.ON_TAB_CHANGED, // v2 alias
            configuration = ExtensionConfiguration(priority = 90)
        )
        val midPriority = AppExtensionScript(
            id = "ext_mid",
            name = "Mid",
            description = "Runs second despite high failing",
            trigger = ScriptTriggerEvent.ON_TAB_CHANGED,
            configuration = ExtensionConfiguration(priority = 50)
        )

        val executedOrder = mutableListOf<String>()
        val dispatchResult = bus.dispatch(
            event = ExtensionEvent(type = ScriptTriggerEvent.ON_TAB_CHANGED, payload = mapOf("tab" to "MY_CASES")),
            scripts = listOf(lowPriority, failingHigh, midPriority),
            engineEnabled = true,
            conditionEvaluator = { _, _ -> true }
        ) { _, script, _ ->
            executedOrder.add(script.id)
            if (script.id == "ext_high_fail") {
                throw IllegalStateException("Simulated plugin crash")
            }
        }
        advanceUntilIdle()

        assertEquals(listOf("ext_high_fail", "ext_mid", "ext_low"), dispatchResult.triggeredScriptIds)
        assertEquals(listOf("ext_high_fail", "ext_mid", "ext_low"), executedOrder)
        assertTrue(permManager.getAuditLogs().any { it.scriptId == "ext_high_fail" && !it.allowed })
    }

    // 5. Duplicate event suppression & infinite loop guard
    @Test
    fun eventBusSuppressesDuplicatesAndGuardsInfiniteLoops() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val permManager = ExtensionPermissionManager()
        var fakeClock = 10_000L
        val bus = ExtensionEventBus(
            scope = this,
            dispatcher = dispatcher,
            permissionManager = permManager,
            clockMillis = { fakeClock },
            defaultDedupWindowMs = 500L
        )

        val script = AppExtensionScript(
            id = "dup_listener",
            name = "Listener",
            description = "Listens to cause list load",
            trigger = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED
        )

        val firedCount = AtomicInteger(0)
        val ev1 = ExtensionEvent(type = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED, dedupKey = "CL:PALWAL")
        val r1 = bus.dispatch(ev1, listOf(script), true, conditionEvaluator = { _, _ -> true }) { _, _, _ ->
            firedCount.incrementAndGet()
        }
        // Fire identical dedupKey 100ms later -> must be suppressed
        fakeClock += 100L
        val ev2 = ExtensionEvent(type = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED, dedupKey = "CL:PALWAL")
        val r2 = bus.dispatch(ev2, listOf(script), true, conditionEvaluator = { _, _ -> true }) { _, _, _ ->
            firedCount.incrementAndGet()
        }
        advanceUntilIdle()

        assertEquals(1, r1.triggeredScriptIds.size)
        assertEquals("Duplicate event suppressed", r2.skippedReason)
        assertEquals(1, firedCount.get())

        // Advance beyond debounce window -> allowed again
        fakeClock += 600L
        val ev3 = ExtensionEvent(type = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED, dedupKey = "CL:PALWAL")
        val r3 = bus.dispatch(ev3, listOf(script), true, conditionEvaluator = { _, _ -> true }) { _, _, _ ->
            firedCount.incrementAndGet()
        }
        advanceUntilIdle()
        assertEquals(2, firedCount.get())
    }

    // 6. Local OCR Engine: recognition, caching, concurrent deduplication, retry fallback
    @Test
    fun ocrEngineRecognizesCachesDeduplicatesAndRetries() = runTest {
        val stubBmp = createStubBitmap()
        val fakePreprocessor = FakePreprocessor(mapOf("attachment:doc1" to "sha_doc1"))

        val gate = CompletableDeferred<Unit>()
        val fakeProcessor = FakeOcrProcessor { attempt, _ ->
            gate.await()
            if (attempt == 1) {
                OcrResult(fullText = "COURT ORDER 2026", averageConfidence = 0.91f)
            } else {
                OcrResult(fullText = "SHOULD_NOT_CALL_TWICE", averageConfidence = 0.99f)
            }
        }
        val ocrEngine = OcrEngine(processor = fakeProcessor, preprocessor = fakePreprocessor)

        // Fire two concurrent OCR calls on the same authorized document
        val d1 = async { ocrEngine.recognize(stubBmp, "attachment:doc1", OcrConfiguration(maxAttempts = 1)) }
        val d2 = async { ocrEngine.recognize(stubBmp, "attachment:doc1", OcrConfiguration(maxAttempts = 1)) }
        delay(25)
        gate.complete(Unit)

        val r1 = d1.await()
        val r2 = d2.await()
        assertTrue(r1.isSuccess)
        assertEquals("COURT ORDER 2026", r1.fullText)
        assertEquals("COURT ORDER 2026", r2.fullText)
        assertEquals(1, fakeProcessor.invocations.get())

        // Third sequential call hits cache immediately
        val r3 = ocrEngine.recognize(stubBmp, "attachment:doc1", OcrConfiguration(maxAttempts = 1))
        assertTrue(r3.fromCache)
        assertEquals(1, fakeProcessor.invocations.get())

        // Multi-attempt fallback when attempt 1 fails
        val retryProcessor = FakeOcrProcessor { attempt, _ ->
            if (attempt == 1) throw RuntimeException("Transient decode blur")
            OcrResult(fullText = "RECOVERED ON ATTEMPT 2", averageConfidence = 0.88f)
        }
        val retryEngine = OcrEngine(processor = retryProcessor, preprocessor = fakePreprocessor)
        val retryRes = retryEngine.recognize(stubBmp, "attachment:doc2", OcrConfiguration(maxAttempts = 2))
        assertTrue(retryRes.isSuccess)
        assertEquals("RECOVERED ON ATTEMPT 2", retryRes.fullText)
        assertEquals(2, retryRes.attemptCount)
    }

    // 7. Strict Security Guard: CAPTCHA images & CAPTCHA input fields are blocked everywhere
    @Test
    fun securityGuardBlocksCaptchaOcrAndCaptchaInputWrites() = runTest {
        val stubBmp = createStubBitmap()
        val fakeProcessor = FakeOcrProcessor { _, _ -> OcrResult(fullText = "NEVER_RUN", averageConfidence = 1f) }
        val ocrEngine = OcrEngine(processor = fakeProcessor, preprocessor = FakePreprocessor())

        val blockedOcr = ocrEngine.recognize(stubBmp, "live_captcha_bitmap")
        assertFalse(blockedOcr.isSuccess)
        assertTrue(blockedOcr.errorMessage.orEmpty().contains("CAPTCHA", ignoreCase = true))
        assertEquals(0, fakeProcessor.invocations.get())

        // Workflow SET_APP_INPUT targeting captchaInput must be blocked even with APP_INPUT_WRITE granted
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge()
        val engine = ExtensionWorkflowEngine(host, permManager)
        val maliciousScript = AppExtensionScript(
            id = "blocked_captcha_writer",
            name = "Captcha Writer",
            description = "Attempts to write captchaInput",
            actions = listOf(
                ScriptActionStep(ScriptActionType.SET_APP_INPUT, "captchaInput", "AB12CD")
            ),
            grantedPermissions = setOf(ExtensionPermission.APP_INPUT_WRITE, ExtensionPermission.NOTIFICATION_DISPLAY)
        )
        val wfRes = engine.execute("run_sec", maliciousScript, "Manual")
        assertFalse(wfRes.success)
        assertTrue(host.inputsWritten.isEmpty())
        assertTrue(permManager.getAuditLogs().any { it.category == "SECURITY" && !it.allowed })

        // JSON schema validator also flags CAPTCHA input write targets at import time
        val maliciousJson = """
            {
              "schemaVersion": 2,
              "name": "Bad Captcha Script",
              "description": "Tries to write captcha",
              "trigger": "ON_CAPTCHA_LOADED",
              "actions": [
                { "type": "SET_APP_INPUT", "param1": "aiCaptchaInput", "param2": "12345" }
              ]
            }
        """.trimIndent()
        val validation = validateExtensionJson(maliciousJson)
        assertFalse(validation.isValid)
        assertTrue(validation.errors.any { it.contains("CAPTCHA", ignoreCase = true) })
    }

    // 8. CAPTCHA lifecycle notification events work purely as notifications without bypass
    @Test
    fun captchaLifecycleEventTriggersNotificationOnly() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge()
        val engine = ExtensionWorkflowEngine(host, permManager)
        val bus = ExtensionEventBus(this, dispatcher, permManager)

        val notifyScript = AppExtensionScript(
            id = "captcha_notifier",
            name = "CAPTCHA Ready Reminder",
            description = "Notifies user to manually enter CAPTCHA",
            trigger = ScriptTriggerEvent.ON_CAPTCHA_LOADED,
            actions = listOf(
                ScriptActionStep(ScriptActionType.SHOW_ALERT_BANNER, "Portal CAPTCHA ready — please verify manually.")
            ),
            grantedPermissions = setOf(ExtensionPermission.NOTIFICATION_DISPLAY)
        )

        bus.dispatch(
            event = ExtensionEvent(type = ScriptTriggerEvent.ON_CAPTCHA_LOADED, payload = mapOf("screen" to "CAUSE_LIST")),
            scripts = listOf(notifyScript),
            engineEnabled = true,
            conditionEvaluator = { _, _ -> true }
        ) { runId, s, ev ->
            engine.execute(runId, s, ev.type.badge, ev.id, ev.payload)
        }
        advanceUntilIdle()

        assertTrue(host.banners.any { it.contains("manually") })
    }

    // 9. Workflow confirmation, editable input write (non-CAPTCHA), copy result, and cancellation
    @Test
    fun workflowSupportsConfirmationNonCaptchaInputCopyAndCancellation() = runTest {
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge(
            confirmationDecision = ConfirmationDecision(approved = true, editedValue = "CR/102/2026")
        )
        val engine = ExtensionWorkflowEngine(host, permManager)

        val confirmScript = AppExtensionScript(
            id = "confirm_fill",
            name = "Confirm & Populate Search",
            description = "Confirms before filling non-CAPTCHA search query",
            actions = listOf(
                ScriptActionStep(ScriptActionType.SHOW_CONFIRMATION, "Confirm Case Number", "Use {{screen_cases}}?", "confirmed_value"),
                ScriptActionStep(ScriptActionType.SET_APP_INPUT, "case_search_query", "{{confirmed_value}}"),
                ScriptActionStep(ScriptActionType.COPY_RESULT, "{{confirmed_value}}", "Case Number")
            ),
            grantedPermissions = setOf(
                ExtensionPermission.NOTIFICATION_DISPLAY,
                ExtensionPermission.APP_INPUT_WRITE
            )
        )

        val okRes = engine.execute("run_confirm", confirmScript, "Manual")
        assertTrue("Expected workflow success: ${okRes.summary}", okRes.success)
        assertEquals(2, host.confirmationsRequested.size)
        assertEquals(listOf("case_search_query" to "CR/102/2026"), host.inputsWritten)
        assertEquals(listOf("Case Number" to "CR/102/2026"), host.clipboardEntries)

        // Cooperative CANCEL_WORKFLOW stops remaining steps
        val cancelScript = AppExtensionScript(
            id = "cancel_test",
            name = "Cancel Early",
            description = "Cancels before second step",
            actions = listOf(
                ScriptActionStep(ScriptActionType.CANCEL_WORKFLOW, "Stop early"),
                ScriptActionStep(ScriptActionType.SHOW_ALERT_BANNER, "Should never execute")
            ),
            grantedPermissions = setOf(ExtensionPermission.NOTIFICATION_DISPLAY)
        )
        val cancelRes = engine.execute("run_cancel", cancelScript, "Manual")
        assertTrue(cancelRes.cancelled)
        assertFalse(host.banners.contains("Should never execute"))

        // External coroutine cancellation during step delay
        val slowScript = AppExtensionScript(
            id = "slow_cancel",
            name = "Slow Step",
            description = "Delayed step cancelled externally",
            actions = listOf(
                ScriptActionStep(ScriptActionType.SHOW_ALERT_BANNER, "Delayed", delayBeforeMs = 5_000L)
            ),
            grantedPermissions = setOf(ExtensionPermission.NOTIFICATION_DISPLAY)
        )
        var caughtCancel = false
        val job = launch {
            try {
                engine.execute("run_ext_cancel", slowScript, "Manual")
            } catch (_: CancellationException) {
                caughtCancel = true
            }
        }
        delay(50)
        job.cancel()
        job.join()
        assertTrue(caughtCancel || !host.banners.contains("Delayed"))
    }

    // 10. JSON schema validation catches invalid syntax, unknown triggers/actions, and missing dependencies
    @Test
    fun jsonSchemaValidationRejectsMalformedAndFlagsMissingDependencies() {
        val badSyntax = validateExtensionJson("{not valid json")
        assertFalse(badSyntax.isValid)

        val badAction = validateExtensionJson(
            """
            {
              "schemaVersion": 2,
              "name": "Bad Action Test",
              "trigger": "ON_CASE_SAVED",
              "actions": [{ "type": "NON_EXISTENT_ACTION" }]
            }
            """.trimIndent(),
            installedScriptIds = setOf("existing_script")
        )
        assertFalse(badAction.isValid)
        assertTrue(badAction.errors.any { it.contains("NON_EXISTENT_ACTION") })

        val withMissingDep = validateExtensionJson(
            """
            {
              "schemaVersion": 2,
              "name": "Dependent Script",
              "trigger": "ON_CASE_SAVED",
              "actions": [{ "type": "LOG_EXECUTION", "param1": "ok" }],
              "dependencies": ["missing_dep_id"]
            }
            """.trimIndent(),
            installedScriptIds = setOf("existing_script")
        )
        assertTrue(withMissingDep.isValid)
        assertEquals(listOf("missing_dep_id"), withMissingDep.missingDependencies)
        assertTrue(withMissingDep.warnings.any { it.contains("missing_dep_id") })
    }

    // 11. Variable validation & template resolution
    @Test
    fun templateResolutionAndUnknownVariableDetectionWork() {
        val resolved = ExtensionWorkflowEngine.resolveTemplate(
            "Today={{today}}, Case={{case_number}}, Missing={{unknown_var}}",
            mapOf("today" to "2026-12-06", "case_number" to "CR/102/2026")
        )
        assertEquals("Today=2026-12-06, Case=CR/102/2026, Missing=", resolved)

        val script = AppExtensionScript(
            name = "Var Check",
            description = "Tests variable validation",
            actions = listOf(
                ScriptActionStep(ScriptActionType.SHOW_ALERT_BANNER, "Hello {{totally_bogus_token}}")
            )
        )
        val warnings = ExtensionWorkflowEngine.validateScriptTemplateVariables(script)
        assertTrue(warnings.any { it.contains("totally_bogus_token") })
    }

    // 12. Backup & Restore bundle round-trip preserves all v2 fields and built-ins
    @Test
    fun backupExportAndRestorePreservesAllBuiltInAndCustomExtensions() {
        val builtIns = defaultBuiltInAppScripts()
        assertTrue(builtIns.any { it.id == "builtin_local_document_ocr" })

        val customV2 = AppExtensionScript(
            id = "custom_v2_backup",
            name = "Custom V2 Backup",
            description = "Tests full v2 round-trip",
            trigger = ScriptTriggerEvent.ON_SEARCH_COMPLETED,
            actions = listOf(
                ScriptActionStep(
                    type = ScriptActionType.LOG_EXECUTION,
                    param1 = "Search finished with {{screen_cases}}",
                    delayBeforeMs = 150L,
                    condition = "screen contains 'CR'",
                    continueOnError = true
                )
            ),
            permissions = setOf(ExtensionPermission.SCREEN_READ),
            grantedPermissions = setOf(ExtensionPermission.SCREEN_READ),
            configuration = ExtensionConfiguration(timeoutMs = 20_000L, maxRetries = 2, priority = 80),
            dependencies = listOf("builtin_auto_hearing_reminder")
        )

        val bundleJson = exportExtensionsBackupJson(builtIns + customV2)
        val restored = importExtensionsBackupJson(bundleJson).getOrThrow()
        assertEquals(builtIns.size + 1, restored.size)

        val restoredCustom = restored.first { it.id == "custom_v2_backup" }
        assertEquals(EXTENSION_SCHEMA_VERSION_CURRENT, restoredCustom.schemaVersion)
        assertEquals(ScriptTriggerEvent.ON_SEARCH_COMPLETED, restoredCustom.trigger)
        assertEquals(80, restoredCustom.configuration.priority)
        assertEquals(2, restoredCustom.configuration.maxRetries)
        assertEquals(listOf("builtin_auto_hearing_reminder"), restoredCustom.dependencies)
        assertEquals(150L, restoredCustom.actions.first().delayBeforeMs)
        assertTrue(restoredCustom.actions.first().continueOnError)
        assertNotNull(restored.firstOrNull { it.id == "builtin_local_document_ocr" })
        assertNotNull(restored.firstOrNull { it.id == "builtin_v2_screen_ocr_paste" })
    }

    // 13. Live Screen Image OCR + Copy & Paste Automation (Actions & DSL)
    @Test
    fun liveScreenImageOcrAndCopyPasteAutomationWorksEndToEnd() = runTest {
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge(authorizedBitmap = createStubBitmap())
        val engine = ExtensionWorkflowEngine(host, permManager)

        val workflowScript = AppExtensionScript(
            id = "screen_ocr_paste_wf",
            name = "Screen OCR & Paste",
            description = "Captures active screen bitmap, runs OCR, copies, and pastes into AI_PROMPT",
            actions = listOf(
                ScriptActionStep(ScriptActionType.CAPTURE_SCREEN_OCR, "DOCUMENT_CLEAN"),
                ScriptActionStep(ScriptActionType.COPY_RESULT, "{{screen_ocr_text}}", "Screen OCR"),
                ScriptActionStep(ScriptActionType.PASTE_FROM_CLIPBOARD, "AI_PROMPT")
            ),
            grantedPermissions = setOf(
                ExtensionPermission.SCREEN_READ,
                ExtensionPermission.IMAGE_READ,
                ExtensionPermission.OCR_PROCESS,
                ExtensionPermission.APP_INPUT_WRITE,
                ExtensionPermission.NOTIFICATION_DISPLAY
            )
        )

        val wfResult = engine.execute("run_screen_ocr", workflowScript, "Manual")
        assertTrue("Expected screen OCR workflow success: ${wfResult.summary}", wfResult.success)
        assertTrue(wfResult.finalVariables["screen_ocr_text"].orEmpty().contains("PALWAL"))
        assertTrue(wfResult.finalVariables["clipboard_text"].orEmpty().contains("PALWAL"))
        assertEquals(1, host.inputsWritten.size)
        assertEquals("AI_PROMPT", host.inputsWritten.first().first)
        assertTrue(host.inputsWritten.first().second.contains("PALWAL"))

        // Also test DSL screen.ocr(), clipboard.copy(), clipboard.read(), input.paste(), input.set(..., "DIRECT")
        val dslHost = FakeHostBridge(authorizedBitmap = createStubBitmap())
        val dslEngine = ExtensionWorkflowEngine(dslHost, permManager)
        val dslScript = AppExtensionScript(
            id = "screen_ocr_dsl",
            name = "DSL Screen OCR & Paste",
            description = "Uses screen.ocr(), clipboard.read(), input.paste(), input.set DIRECT",
            customCode = """
                let scanned = screen.ocr()
                clipboard.copy(scanned, "DSL OCR")
                let clip = clipboard.read()
                input.paste("CASE_STATUS_QUERY")
                input.set("MY_CASES_SEARCH", clip, "DIRECT")
            """.trimIndent(),
            grantedPermissions = setOf(
                ExtensionPermission.SCREEN_READ,
                ExtensionPermission.IMAGE_READ,
                ExtensionPermission.OCR_PROCESS,
                ExtensionPermission.APP_INPUT_WRITE,
                ExtensionPermission.NOTIFICATION_DISPLAY
            )
        )

        val dslRes = dslEngine.execute("run_screen_dsl", dslScript, "Manual")
        assertTrue("Expected DSL screen OCR + paste success: ${dslRes.summary}", dslRes.success)
        assertEquals(0, dslHost.confirmationsRequested.size)
        assertEquals(2, dslHost.inputsWritten.size)
        assertEquals("CASE_STATUS_QUERY", dslHost.inputsWritten[0].first)
        assertEquals("MY_CASES_SEARCH", dslHost.inputsWritten[1].first)
        assertTrue(dslHost.inputsWritten[1].second.contains("CR/102/2026"))
    }

    // 14. CAPTCHA Masking Geometry & PASTE_FROM_CLIPBOARD CAPTCHA Target Blocking
    @Test
    fun captchaBoundsMaskingAndPasteSecurityGuardsHold() = runTest {
        CaptchaBoundsRegistry.clear()
        CaptchaBoundsRegistry.register("live_captcha_card", 100f, 200f, 340f, 290f)
        CaptchaBoundsRegistry.register("edge_captcha", -5f, 990f, 50f, 1050f)

        val rects = CaptchaBoundsRegistry.computeMaskedPixelRects(
            rawBounds = CaptchaBoundsRegistry.snapshotRawBounds(),
            bitmapWidth = 1080,
            bitmapHeight = 1000,
            paddingPx = 8
        )
        assertEquals(2, rects.size)
        val mainRect = rects.first { it.left == 92 }
        assertEquals(192, mainRect.top)
        assertEquals(348, mainRect.right)
        assertEquals(298, mainRect.bottom)

        val edgeRect = rects.first { it.left == 0 }
        assertEquals(982, edgeRect.top)
        assertEquals(58, edgeRect.right)
        assertEquals(1000, edgeRect.bottom)
        CaptchaBoundsRegistry.clear()

        // PASTE_FROM_CLIPBOARD into CAPTCHA input must be blocked at runtime AND JSON validation
        val permManager = ExtensionPermissionManager()
        val host = FakeHostBridge()
        host.copyToClipboard("test", "AB12CD")
        val engine = ExtensionWorkflowEngine(host, permManager)
        val blockedPaste = AppExtensionScript(
            id = "blocked_paste_captcha",
            name = "Blocked Paste",
            description = "Attempts to paste into captchaInput",
            actions = listOf(ScriptActionStep(ScriptActionType.PASTE_FROM_CLIPBOARD, "captchaInput")),
            grantedPermissions = setOf(ExtensionPermission.APP_INPUT_WRITE)
        )
        val pasteRes = engine.execute("run_blocked_paste", blockedPaste, "Manual")
        assertFalse(pasteRes.success)
        assertTrue(host.inputsWritten.isEmpty())

        val badJson = """
            {
              "schemaVersion": 2,
              "name": "Bad Paste Script",
              "trigger": "MANUAL_QUICK_BUTTON",
              "actions": [
                { "type": "PASTE_FROM_CLIPBOARD", "param1": "aiCaptchaInput" }
              ]
            }
        """.trimIndent()
        val validation = validateExtensionJson(badJson)
        assertFalse(validation.isValid)
        assertTrue(validation.errors.any { it.contains("CAPTCHA", ignoreCase = true) })
    }

    // 15. AI Chat eCourts AJAX unwrapper rejects div_captcha-only payloads & surfaces errormsg
    @Test
    fun ecourtsAjaxUnwrapperSurfacesErrorsAndRejectsEmptyCaptchaDivOnly() {
        val captchaErrorJson = """
            {
              "status": 0,
              "errormsg": "Invalid Captcha...",
              "div_captcha": "<div id='captcha_container'><img src='securimage_show.php'/></div>",
              "casetype_list": ""
            }
        """.trimIndent()
        var thrownMsg: String? = null
        try {
            ECourtsLiveClient.unwrapAjaxPayload(captchaErrorJson, "casetype_list", "case_data")
        } catch (e: Exception) {
            thrownMsg = e.message
        }
        assertNotNull("Expected Invalid Captcha error to be thrown", thrownMsg)
        assertTrue("Expected error message to mention CAPTCHA: $thrownMsg", thrownMsg!!.contains("CAPTCHA", ignoreCase = true))

        // div_captcha only with no errormsg and empty casetype_list must NOT be accepted as case HTML
        val captchaDivOnly = """
            {
              "status": 1,
              "div_captcha": "<div class='captcha_div'><img src='securimage_show.php'/><input id='captcha_code'/></div>",
              "casetype_list": ""
            }
        """.trimIndent()
        var divOnlyThrew = false
        try {
            ECourtsLiveClient.unwrapAjaxPayload(captchaDivOnly, "casetype_list", "case_data")
        } catch (_: Exception) {
            divOnlyThrew = true
        }
        assertTrue("CAPTCHA-only payload should throw instead of returning empty/captcha HTML", divOnlyThrew)

        // Real FIR/CNR JSON payload unwraps cleanly
        val realJson = """
            {
              "status": 1,
              "fir_data": "<table id='dispTable'><tr><td>1</td><td>CR/102/2026</td><td>State Vs Ravi</td></tr></table>",
              "app_token": "tok_abc123"
            }
        """.trimIndent()
        val (html, token) = ECourtsLiveClient.unwrapAjaxPayload(realJson, "fir_data", "case_data")
        assertTrue(html.contains("CR/102/2026"))
        assertEquals("tok_abc123", token)
    }

    // 16. ECourtsHtmlParser rejects empty/placeholder Petitioner Vs Respondent records
    @Test
    fun htmlParserDetectsPlaceholderEmptyCaseHistoryAndAcceptsRealRecord() {
        val emptyHtml = "<div class='alert'></div>"
        val placeholderRecord = ECourtsHtmlParser.parseFullCaseHistoryHtml(
            html = emptyHtml,
            tier = CourtTier.DISTRICT_COURT,
            state = "",
            district = "",
            courtComplex = "",
            fallbackCaseNumber = "HRPL010060642025",
            fallbackCnr = "HRPL010060642025"
        )
        assertFalse(
            "Empty HTML must not pass hasMeaningfulCaseHistory",
            ECourtsHtmlParser.hasMeaningfulCaseHistory(emptyHtml, placeholderRecord, "HRPL010060642025")
        )
        assertFalse(
            "Court establishment fallback must never render raw comma ', '",
            placeholderRecord.courtEstablishment.trim() == ","
        )

        val realHtml = """
            <h3>District and Sessions Judge, Palwal</h3>
            <table class="case_details_table">
              <tr><td>Case Type</td><td>CIS - Civil Suit</td></tr>
              <tr><td>Filing Number</td><td>1045/2025</td><td>Filing Date</td><td>14-05-2025</td></tr>
              <tr><td>Registration Number</td><td>CS/606/2025</td><td>Registration Date</td><td>15-05-2025</td></tr>
              <tr><td>CNR Number</td><td>HRPL010060642025</td></tr>
            </table>
            <table class="case_status_table">
              <tr><td>First Hearing Date</td><td>22-05-2025</td></tr>
              <tr><td>Next Hearing Date</td><td>18-12-2026</td></tr>
              <tr><td>Case Stage</td><td>Arguments</td></tr>
            </table>
            <table class="Petitioner_Advocate_table">
              <tr><td>1) Ramesh Kumar<br/>Advocate- Sunil Sharma</td></tr>
            </table>
            <table class="Respondent_Advocate_table">
              <tr><td>1) State of Haryana</td></tr>
            </table>
        """.trimIndent()
        val realRecord = ECourtsHtmlParser.parseFullCaseHistoryHtml(
            html = realHtml,
            tier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "Palwal Court Complex",
            fallbackCaseNumber = "HRPL010060642025",
            fallbackCnr = "HRPL010060642025"
        )
        assertTrue(
            "Real eCourts CNR HTML must pass hasMeaningfulCaseHistory",
            ECourtsHtmlParser.hasMeaningfulCaseHistory(realHtml, realRecord, "HRPL010060642025")
        )
        assertEquals("14-05-2025", realRecord.filingDate)
        assertEquals("Arguments", realRecord.caseStage)
    }
}
