package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class CourtTier(val label: String, val shortLabel: String, val syncPriority: Int) {
    DISTRICT_COURT("DISTRICT COURT", "DISTRICT", 1),
    SUPREME_COURT("SUPREME COURT", "SUPREME", 2),
    HIGH_COURT("HIGH COURT", "HIGH", 3);

    companion object {
        val SYNC_PRIORITY_ORDER: List<CourtTier> = listOf(
            DISTRICT_COURT,
            SUPREME_COURT,
            HIGH_COURT
        )
    }
}

enum class SyncBadgeTone {
    SYNCING,
    SYNCED,
    WARNING,
    ERROR
}

data class SyncBadgeState(
    val tone: SyncBadgeTone,
    val label: String,
    val isRetryable: Boolean
)

fun resolveSyncBadgeState(
    isSyncing: Boolean,
    liveSyncError: String?,
    lastSyncedTime: String?,
    requireCourtRoster: Boolean = false,
    hasSelectedComplex: Boolean = false,
    selectableCourtCount: Int = 0,
    isSyncPaused: Boolean = false
): SyncBadgeState {
    if (isSyncPaused) {
        return SyncBadgeState(
            tone = SyncBadgeTone.WARNING,
            label = "Sync Paused • Enable in Settings",
            isRetryable = false
        )
    }
    if (isSyncing) {
        return SyncBadgeState(
            tone = SyncBadgeTone.SYNCING,
            label = "Syncing live from eCourts India…",
            isRetryable = false
        )
    }
    if (!liveSyncError.isNullOrBlank()) {
        val label = if (requireCourtRoster && hasSelectedComplex && selectableCourtCount == 0) {
            "Court Names Not Synced • Tap Retry"
        } else {
            "Sync Incomplete • Tap Retry"
        }
        return SyncBadgeState(
            tone = SyncBadgeTone.ERROR,
            label = label,
            isRetryable = true
        )
    }
    if (requireCourtRoster && hasSelectedComplex && selectableCourtCount == 0) {
        return SyncBadgeState(
            tone = SyncBadgeTone.WARNING,
            label = "Court Names Pending • Tap Retry",
            isRetryable = true
        )
    }
    return SyncBadgeState(
        tone = SyncBadgeTone.SYNCED,
        label = if (!lastSyncedTime.isNullOrBlank()) "Live Govt Sync • $lastSyncedTime" else "Live Govt Sync • Ready",
        isRetryable = false
    )
}

enum class CaseStatus(val label: String) {
    PENDING("Pending"),
    DISPOSED("Disposed")
}

enum class CaseStatusFilter(val label: String) {
    PENDING("Pending"),
    DISPOSED("Disposed"),
    BOTH("Both")
}

enum class AdvocateSearchBy(val label: String, val inputLabel: String, val placeholder: String) {
    ADVOCATE_NAME("Advocate Name", "Advocate", "Enter advocate name"),
    BAR_CODE("Bar Code", "Bar Code", "Enter bar code (e.g. P/1420/2018)"),
    DATE_CASE_LIST("Date Case List", "Case List Date", "DD-MM-YYYY")
}

enum class CaveatSearchType(val label: String) {
    ANYWHERE("Anywhere"),
    STARTING_WITH("Starting with"),
    SUBORDINATE_COURT("Subordinate Court"),
    CAVEAT_NUMBER("Caveat Number")
}

enum class FirType(val label: String) {
    I("I"),
    II("II"),
    III("III")
}

enum class PreTrialType(val label: String) {
    REMAND("Remand"),
    BAIL("Bail"),
    APPLICATION("Application")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppTab(val label: String) {
    AI("AI Assistant"),
    CASE_STATUS("Case Status"),
    CAUSE_LIST("Cause List"),
    MY_CASES("My Cases")
}

enum class CaseSearchMode(
    val title: String,
    val formTitle: String,
    val subtitle: String,
    val primaryHint: String
) {
    CASE_NUMBER("Case Number", "Search by Case Number", "Case type, number & year", "Enter case number"),
    PARTY_NAME("Party Name", "Search by Party Name", "Petitioner or respondent name", "Enter party name"),
    FILING_NUMBER("Filing Number", "Search by Filing Number", "Registration or filing no.", "Enter filing number"),
    FIR_NUMBER("FIR Number", "Search by FIR Number", "Police station & FIR no.", "Enter FIR number"),
    ADVOCATE("Advocate", "Search by Advocate", "Advocate, Bar Code or Date", "Enter advocate name"),
    ACT("Act", "Search by Act Type", "Statute, Act & Section", "Search Act"),
    CASE_TYPE("Case Type", "Search by Case Type", "Live court case types", "Select Case Type"),
    CAVEAT("Caveat", "Caveat Search", "Caveator, caveatee or no.", "Enter caveator name"),
    PRE_TRIAL_APPLICATION("Pre Trial Application", "Pre Trial Application", "Remand, Bail or Application", "Enter FIR number"),
    CNR_NUMBER("CNR Number", "Search by CNR Number", "16-character eCourts CNR", "e.g., HRPL010105672026")
}

enum class CauseListType(val label: String) {
    CIVIL("CIVIL"),
    CRIMINAL("CRIMINAL")
}

enum class MyCasesSubView {
    CALENDAR,
    MY_CASES
}

enum class MyCasesGroupBy {
    DATE_WISE,
    DISTRICT_WISE
}

enum class DrawerDestination(val title: String) {
    SHORTCUT_MANAGER("Smart Shortcuts"),
    AI_MEMORY("Gemini Brain Memory"),
    APP_SCRIPTS("Scripts & Extensions"),
    LAW_CONVERTER("Law Converter (IPC↔BNS)"),
    LEGAL_DRAFTING("Legal Drafting (.docx)"),
    LIMITATION_CALCULATOR("Limitation Calculator"),
    IMPORT("Import"),
    EXPORT("Export"),
    SETTINGS("Settings"),
    PERSONALIZE("Personalize"),
    COURT_COMPLEX_LOCATOR("Court Complex Locator"),
    HELP("Help"),
    PRIVACY_POLICY("Privacy Policy"),
    DISCLAIMER("Disclaimer"),
    CONTACT_US("Contact Us"),
    MORE("More")
}

enum class LivePortalSection(val label: String, val url: String) {
    CASE_STATUS("Case Status", "https://services.ecourts.gov.in/ecourtindia_v6/?p=casestatus/index"),
    CAUSE_LIST("Cause List", "https://services.ecourts.gov.in/ecourtindia_v6/?p=cause_list/index"),
    COURT_ORDERS("Court Orders", "https://services.ecourts.gov.in/ecourtindia_v6/?p=courtorder/index"),
    HIGH_COURT("High Court", "https://hcservices.ecourts.gov.in/hcservices/"),
    SUPREME_COURT("Supreme Court", "https://www.sci.gov.in/case-status-case-no/"),
    SUPREME_COURT_CAUSE_LIST("SC Cause List", "https://www.sci.gov.in/cause-list/"),
    OFFICIAL_HOME("eCourts India", "https://services.ecourts.gov.in/ecourtindia_v6/")
}

data class LivePortalRequest(
    val section: LivePortalSection,
    val url: String = section.url,
    val title: String = "Official eCourts Portal — ${section.label}",
    val queryHint: String? = null
)

/**
 * Live dropdown option fetched directly from official eCourts India servers.
 */
data class ECourtsOption(
    val code: String,
    val label: String,
    val isHeader: Boolean = false
)

/**
 * Parameters extracted from official eCourts `viewHistory(...)` links so tapping any
 * live Cause List or Case Status row loads the real 9-section Case History from eCourts.
 */
data class LiveCaseHistoryArgs(
    val tier: CourtTier,
    val stateCode: String,
    val distCode: String,
    val courtComplexCode: String,
    val courtCode: String,
    val caseNo: String,
    val cino: String,
    val hideParty: String = "",
    val searchFlag: String = "CScaseNumber",
    val searchBy: String = "",
    val nationalCourtCode: String = "",
    val rawOnClickJs: String? = null
)

fun parseCourtTier(raw: String?): CourtTier {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return CourtTier.DISTRICT_COURT
    CourtTier.entries.firstOrNull { it.name.equals(clean, ignoreCase = true) || it.label.equals(clean, ignoreCase = true) }
        ?.let { return it }
    val upper = clean.uppercase()
    return when {
        upper.contains("SUPREME") || upper == "SC" || upper == "SCI" -> CourtTier.SUPREME_COURT
        upper.contains("HIGH") || upper == "HC" -> CourtTier.HIGH_COURT
        else -> CourtTier.DISTRICT_COURT
    }
}

fun parseCaseStatus(raw: String?): CaseStatus =
    CaseStatus.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: CaseStatus.PENDING

fun parseThemeMode(raw: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: ThemeMode.SYSTEM

@Keep
@IgnoreExtraProperties
data class SavedCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val caseNumber: String = "",
    val title: String = "",
    val courtTier: String = CourtTier.DISTRICT_COURT.name,
    val state: String = "",
    val district: String = "",
    val status: String = CaseStatus.PENDING.name,
    val cnrNumber: String? = null,
    val filingNumber: String? = null,
    val firNumber: String? = null,
    val caseType: String? = null,
    val petitioner: String? = null,
    val respondent: String? = null,
    val advocate: String? = null,
    val actSection: String? = null,
    val courtComplex: String? = null,
    val courtHall: String? = null,
    val judgeName: String? = null,
    val nextHearingDate: String? = null,
    val stage: String? = null,
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val tierEnum: CourtTier get() = parseCourtTier(courtTier)
    val statusEnum: CaseStatus get() = parseCaseStatus(status)
    val parsedNextHearingDate: LocalDate?
        get() = nextHearingDate?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "profile",
    val userId: String = "",
    val defaultCourtTier: String = CourtTier.DISTRICT_COURT.name,
    val defaultState: String? = null,
    val defaultDistrict: String? = null,
    val defaultCourtComplex: String? = null,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val voiceAutoSend: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val tierEnum: CourtTier get() = parseCourtTier(defaultCourtTier)
    val themeEnum: ThemeMode get() = parseThemeMode(themeMode)
}

@Keep
@IgnoreExtraProperties
data class CalendarHoliday(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val reason: String = "",
    val courtScope: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedDate: LocalDate?
        get() = dateIso.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        }
}

@Keep
@IgnoreExtraProperties
data class CalendarReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dateIso: String = "",
    val timeText: String = "10:00",
    val notes: String? = null,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val parsedDate: LocalDate?
        get() = dateIso.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        }

    val formattedTime12h: String
        get() = formatReminderTime12h(timeText)
}

fun formatReminderTime12h(rawTime: String): String {
    val cleaned = rawTime.trim()
    if (cleaned.isBlank()) return "10:00 AM"
    val normalized = normalizeReminderTime24h(cleaned)
    val parts = normalized.split(":")
    if (parts.size != 2) return cleaned
    val hour24 = parts[0].toIntOrNull() ?: return cleaned
    val minute = parts[1].toIntOrNull() ?: return cleaned
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(java.util.Locale.US, "%02d:%02d %s", hour12, minute, amPm)
}

fun normalizeReminderTime24h(rawTime: String?): String {
    val text = rawTime?.trim().orEmpty()
    if (text.isBlank()) return "10:00"
    val match = Regex("^(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?$", RegexOption.IGNORE_CASE).find(text)
        ?: return "10:00"
    var hour = match.groupValues[1].toIntOrNull() ?: return "10:00"
    val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
    val amPm = match.groupValues[3].lowercase()
    if (amPm == "pm" && hour in 1..11) hour += 12
    if (amPm == "am" && hour == 12) hour = 0
    hour = hour.coerceIn(0, 23)
    return String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
}

data class GroupedCourtItem(
    val label: String,
    val isHeader: Boolean = false,
    val code: String = ""
)

data class CourtComplexInfo(
    val name: String,
    val state: String,
    val district: String,
    val courtTier: CourtTier,
    val address: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val courtHalls: List<String> = emptyList(),
    val groupedCourts: List<GroupedCourtItem> = courtHalls.map { GroupedCourtItem(it, false) }
)

data class CaseActEntry(
    val actName: String,
    val sections: String
)

data class FirDetails(
    val policeStation: String,
    val firNumber: String,
    val year: String,
    val firType: String = "I"
)

data class HearingHistoryEntry(
    val judge: String,
    val businessDate: String,
    val nextHearingDate: String,
    val purpose: String,
    val proceedingsSummary: String
)

data class CaseTransferEntry(
    val transferDate: String,
    val fromCourtAndJudge: String,
    val toCourtAndJudge: String
)

data class CaseProcessEntry(
    val processId: String,
    val processDate: String,
    val processTitle: String
)

data class InterimOrderEntry(
    val orderNumber: Int,
    val orderDate: String,
    val orderTitle: String,
    val orderText: String,
    val presentCounsel: String = "",
    val judgeName: String = "",
    val judgeDesignation: String = "",
    val district: String = "",
    val judgeUid: String = "",
    val stenoCredit: String = "",
    val digitalSignatureName: String = "",
    val digitalSignatureDate: String = "",
    val highlightedDate: String = "",
    val livePdfUrl: String? = null,
    val livePdfParams: Map<String, String> = emptyMap(),
    val livePdfOnClick: String? = null
)

data class CaseHistoryRecord(
    val courtEstablishment: String,
    val filingNumber: String,
    val filingDate: String,
    val registrationNumber: String,
    val registrationDate: String,
    val cnrNumber: String,
    val firstHearingDate: String,
    val nextHearingDate: String,
    val nextHearingDateIso: String,
    val caseStage: String,
    val courtNumberAndJudge: String,
    val lastBusinessDate: String,
    val lastOrderTitle: String,
    val petitioners: List<Pair<String, String>>,
    val respondents: List<Pair<String, String>>,
    val acts: List<CaseActEntry>,
    val firDetails: FirDetails?,
    val history: List<HearingHistoryEntry>,
    val interimOrders: List<InterimOrderEntry>,
    val courtTier: CourtTier,
    val state: String,
    val district: String,
    val courtComplex: String,
    val caseType: String,
    val status: CaseStatus,
    val caveatNumber: String? = null,
    val transfers: List<CaseTransferEntry> = emptyList(),
    val processes: List<CaseProcessEntry> = emptyList()
) {
    val title: String
        get() {
            val pet = petitioners.firstOrNull()?.first ?: "Petitioner"
            val resp = respondents.firstOrNull()?.first ?: "Respondent"
            return "$pet Vs $resp"
        }

    fun toSavedCase(userId: String, notes: String? = null): SavedCase = SavedCase(
        userId = userId,
        caseNumber = registrationNumber,
        title = title,
        courtTier = courtTier.name,
        state = state,
        district = district,
        status = status.name,
        cnrNumber = cnrNumber,
        filingNumber = filingNumber,
        firNumber = firDetails?.let { "FIR ${it.firNumber}/${it.year} - PS ${it.policeStation}" },
        caseType = caseType,
        petitioner = petitioners.firstOrNull()?.first,
        respondent = respondents.firstOrNull()?.first,
        advocate = petitioners.firstOrNull()?.second?.takeIf { it.isNotBlank() }
            ?: respondents.firstOrNull()?.second?.takeIf { it.isNotBlank() },
        actSection = acts.joinToString("; ") { "${it.actName} (${it.sections})" }.takeIf { it.isNotBlank() },
        courtComplex = courtComplex,
        courtHall = courtNumberAndJudge,
        judgeName = courtNumberAndJudge,
        nextHearingDate = nextHearingDateIso.takeIf { it.isNotBlank() },
        stage = caseStage,
        notes = notes
    )
}

data class CaseStatusSearchParams(
    val mode: CaseSearchMode,
    val courtTier: CourtTier,
    val state: String,
    val district: String,
    val courtComplex: String = "",
    val query: String = "",
    val year: String = "",
    val caseType: String = "",
    val statusFilter: CaseStatusFilter = CaseStatusFilter.PENDING,
    val policeStation: String = "",
    val firType: FirType = FirType.I,
    val preTrialType: PreTrialType = PreTrialType.REMAND,
    val advocateSearchBy: AdvocateSearchBy = AdvocateSearchBy.ADVOCATE_NAME,
    val advocateDateIso: String = "",
    val actName: String = "",
    val underSection: String = "",
    val caveatSearchType: CaveatSearchType = CaveatSearchType.ANYWHERE,
    val caveatee: String = ""
)

data class DirectoryCaseRecord(
    val cnrNumber: String,
    val caseNumber: String,
    val filingNumber: String,
    val firNumber: String?,
    val caseType: String,
    val title: String,
    val petitioner: String,
    val respondent: String,
    val advocate: String,
    val actSection: String,
    val courtTier: CourtTier,
    val state: String,
    val district: String,
    val courtComplex: String,
    val courtHall: String,
    val judgeName: String,
    val nextHearingDate: String,
    val stage: String,
    val status: CaseStatus,
    val caveatNumber: String? = null,
    val filingDate: String = "",
    val registrationDate: String = "",
    val policeStation: String? = null,
    val firYear: String? = null,
    val firType: String? = null,
    val preTrialType: PreTrialType? = null,
    val advocateBarCode: String? = null,
    val respondentAdvocate: String = "",
    val courtEstablishment: String = "",
    val acts: List<CaseActEntry> = emptyList(),
    val history: List<HearingHistoryEntry> = emptyList(),
    val interimOrders: List<InterimOrderEntry> = emptyList(),
    val liveHistoryArgs: LiveCaseHistoryArgs? = null
)

data class CauseListEntry(
    val serialNo: Int,
    val caseNumber: String,
    val cnrNumber: String,
    val title: String,
    val petitioner: String,
    val respondent: String,
    val advocate: String,
    val stage: String,
    val courtHall: String,
    val judgeName: String,
    val listType: CauseListType,
    val date: String,
    val state: String,
    val district: String,
    val courtComplex: String,
    val courtTier: CourtTier,
    val judgeDesignation: String = "",
    val stageGroup: String = stage,
    val caseType: String = "",
    val nextDateUnderCaseNo: String = "",
    val respondentAdvocate: String = "",
    val liveHistoryArgs: LiveCaseHistoryArgs? = null
)

data class ExecutedAction(
    val toolName: String,
    val label: String,
    val detail: String,
    val targetTab: AppTab? = null
)

data class AiOrderOfferItem(
    val orderNumber: Int,
    val orderDate: String,
    val orderTitle: String
)

data class AiOrderExplanationCard(
    val cnrNumber: String,
    val caseNumber: String,
    val caseTitle: String,
    val courtEstablishment: String,
    val nextHearingDate: String,
    val orderNumber: Int,
    val orderDate: String,
    val orderTitle: String,
    val isOfficialPdf: Boolean,
    val savedPdfFileName: String? = null,
    val savedPdfLocation: String? = null,
    val savedPdfUriString: String? = null,
    val allOrders: List<AiOrderOfferItem> = emptyList()
)

data class ActiveOrderViewerState(
    val record: CaseHistoryRecord,
    val order: InterimOrderEntry,
    val cacheKey: String,
    val isLoading: Boolean = true,
    val pdfBytes: ByteArray? = null,
    val isOfficialPdf: Boolean = false,
    val fileName: String = "",
    val shareUriString: String? = null,
    val downloadedLocation: String? = null,
    val isDownloading: Boolean = false,
    val errorMessage: String? = null,
    val openedFromCaseHistory: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ActiveOrderViewerState) return false
        return record == other.record &&
            order == other.order &&
            cacheKey == other.cacheKey &&
            isLoading == other.isLoading &&
            (pdfBytes?.size ?: -1) == (other.pdfBytes?.size ?: -1) &&
            isOfficialPdf == other.isOfficialPdf &&
            fileName == other.fileName &&
            shareUriString == other.shareUriString &&
            downloadedLocation == other.downloadedLocation &&
            isDownloading == other.isDownloading &&
            errorMessage == other.errorMessage &&
            openedFromCaseHistory == other.openedFromCaseHistory
    }

    override fun hashCode(): Int {
        var result = record.hashCode()
        result = 31 * result + order.hashCode()
        result = 31 * result + cacheKey.hashCode()
        result = 31 * result + isLoading.hashCode()
        result = 31 * result + (pdfBytes?.size ?: 0)
        result = 31 * result + isOfficialPdf.hashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + (shareUriString?.hashCode() ?: 0)
        result = 31 * result + (downloadedLocation?.hashCode() ?: 0)
        result = 31 * result + isDownloading.hashCode()
        result = 31 * result + (errorMessage?.hashCode() ?: 0)
        result = 31 * result + openedFromCaseHistory.hashCode()
        return result
    }
}

enum class AiLookupStep {
    AWAITING_COURT_CONFIRMATION,
    SYNCING_DROPDOWNS,
    AWAITING_CAPTCHA
}

enum class AiSessionSyncState {
    IDLE,
    SYNCING_SESSION,
    READY,
    RECOVERING_SESSION
}

data class AiPendingCaseLookup(
    val messageId: String,
    val mode: CaseSearchMode,
    val courtTier: CourtTier = CourtTier.DISTRICT_COURT,
    val step: AiLookupStep = AiLookupStep.AWAITING_CAPTCHA,
    val syncState: AiSessionSyncState = AiSessionSyncState.IDLE,
    val syncStatusLabel: String = "",
    val query: String = "",
    val year: String = LocalDate.now().year.toString(),
    val caseType: String = "",
    val caseTypeCode: String = "",
    val policeStation: String = "",
    val policeStationCode: String = "",
    val actName: String = "",
    val actCode: String = "",
    val underSection: String = "",
    val statusFilter: CaseStatusFilter = CaseStatusFilter.PENDING,
    val firType: FirType = FirType.I,
    val preTrialType: PreTrialType = PreTrialType.REMAND,
    val advocateSearchBy: AdvocateSearchBy = AdvocateSearchBy.ADVOCATE_NAME,
    val advocateDateDisplay: String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
    val caveatSearchType: CaveatSearchType = CaveatSearchType.ANYWHERE,
    val caveateeText: String = "",
    val wantsOrderExplanation: Boolean = true,
    val requestedOrderHint: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class AiCaseSearchResultsCard(
    val modeTitle: String,
    val summaryText: String,
    val courtLabel: String,
    val records: List<DirectoryCaseRecord>
)

data class AiPendingCnrLookup(
    val messageId: String,
    val cnrNumber: String,
    val courtTier: CourtTier = CourtTier.DISTRICT_COURT,
    val requestedOrderHint: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

enum class AiAttachmentKind(val badge: String) {
    PDF("PDF"),
    IMAGE("IMG"),
    SPREADSHEET("XLS"),
    DOCUMENT("DOC")
}

data class AiChatAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val kind: AiAttachmentKind,
    val sizeBytes: Long,
    val uriString: String = "",
    val pageCount: Int = 0
) {
    val sizeLabel: String
        get() = when {
            sizeBytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f))
            sizeBytes >= 1024L -> "${sizeBytes / 1024L} KB"
            else -> "$sizeBytes B"
        }
}

data class AiDriveUploadedFile(
    val fileName: String,
    val badge: String,
    val webViewLink: String,
    val localShareUri: String? = null
)

data class AiDriveUploadCard(
    val folderName: String,
    val folderPath: String,
    val folderWebUrl: String,
    val uploadedFiles: List<AiDriveUploadedFile> = emptyList(),
    val wasFolderRenamed: Boolean = false,
    val previousFolderName: String? = null,
    val isLocalVault: Boolean = false,
    val isOAuth403Recovery: Boolean = false,
    val recoveryReason: String? = null,
    val shareFileUris: List<String> = emptyList(),
    val recoveryJobKey: String? = null
)

data class DriveConnectionState(
    val isConnected: Boolean = false,
    val accountEmail: String? = null,
    val rootFolderName: String = "eCourts AI",
    val rootFolderWebUrl: String? = null,
    val isAuthorizing: Boolean = false,
    val isUploading: Boolean = false,
    val lastSyncSummary: String? = null,
    val errorMessage: String? = null,
    val needsOAuthTestUserFix: Boolean = false,
    val vaultTreeUri: String? = null,
    val vaultFolderLabel: String = "Downloads / eCourts AI"
) {
    val isBusy: Boolean
        get() = isAuthorizing || isUploading
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actions: List<ExecutedAction> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val orderCard: AiOrderExplanationCard? = null,
    val searchResultsCard: AiCaseSearchResultsCard? = null,
    val driveCard: AiDriveUploadCard? = null,
    val vehicleCard: AiVehicleCardData? = null,
    val attachments: List<AiChatAttachment> = emptyList(),
    val pendingCnrLookupCnr: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiChatSession(
    val id: String,
    val userId: String = "",
    val title: String = "New AI Chat",
    val preview: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val messages: List<AiChatMessage> = emptyList()
) {
    val userMessageCount: Int
        get() = messages.count { it.isUser }

    val totalMessageCount: Int
        get() = messages.count { it.id != "welcome" }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// ═══════════════════════════════════════════════════════════════════════════════
// eCOURTS AI v2.0 — ADVOCATE PRODUCTIVITY MODELS
// ═══════════════════════════════════════════════════════════════════════════════

enum class FeeEntryType(val label: String) {
    FEE_BILLED("Fee Billed"),
    PAYMENT_RECEIVED("Payment Received"),
    COURT_EXPENSE("Court Expense")
}

data class CaseFeeEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val dateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val description: String = "",
    val amountInr: Double = 0.0,
    val type: FeeEntryType = FeeEntryType.FEE_BILLED,
    val paymentMode: String = ""
)

data class CaseVoiceNote(
    val id: String = java.util.UUID.randomUUID().toString(),
    val hearingDateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val rawTranscript: String = "",
    val aiSummary: String? = null
)

data class CaseAdvocateExtras(
    val caseId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val clientEmail: String = "",
    val agreedFeeInr: Double = 0.0,
    val feeEntries: List<CaseFeeEntry> = emptyList(),
    val voiceNotes: List<CaseVoiceNote> = emptyList(),
    val lastKnownHearingDate: String? = null,
    val lastKnownStage: String? = null,
    val lastKnownOrderCount: Int = 0,
    val hasUnreadChangeAlert: Boolean = false,
    val changeAlertSummary: String? = null,
    val lastCheckedAtMillis: Long = 0L
) {
    val totalBilledInr: Double
        get() = feeEntries.filter { it.type == FeeEntryType.FEE_BILLED }.sumOf { it.amountInr }
            .let { billed -> if (billed <= 0.0 && agreedFeeInr > 0.0) agreedFeeInr else billed }

    val totalReceivedInr: Double
        get() = feeEntries.filter { it.type == FeeEntryType.PAYMENT_RECEIVED }.sumOf { it.amountInr }

    val totalExpensesInr: Double
        get() = feeEntries.filter { it.type == FeeEntryType.COURT_EXPENSE }.sumOf { it.amountInr }

    val balanceDueInr: Double
        get() = (totalBilledInr + totalExpensesInr - totalReceivedInr).coerceAtLeast(0.0)
}

data class AutoHearingAlarmConfig(
    val enabled: Boolean = true,
    val eveningBeforeEnabled: Boolean = true,
    val eveningBeforeTime: String = "20:00",
    val morningOfEnabled: Boolean = true,
    val morningOfTime: String = "08:30"
)

data class WidgetQuickScriptItem(
    val id: String,
    val name: String,
    val iconTag: String = "bolt",
    val isBuiltInFallback: Boolean = false,
    val fallbackAction: String = ""
)

data class WidgetDocketSnapshot(
    val updatedDateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val todaysHearingsCount: Int = 0,
    val pendingRemindersCount: Int = 0,
    val totalSavedCasesCount: Int = 0,
    val nextHearingTitle: String = "",
    val nextHearingSubtitle: String = "",
    val nextReminderTitle: String = "",
    val nextReminderTimeLabel: String = "",
    val upcomingHearings: List<CachedHearingAlarmTarget> = emptyList(),
    val savedCasesSummary: List<CachedHearingAlarmTarget> = emptyList(),
    val quickScripts: List<WidgetQuickScriptItem> = emptyList()
)

data class CachedHearingAlarmTarget(
    val caseId: String,
    val caseNumber: String,
    val title: String,
    val nextHearingDateIso: String,
    val courtHall: String = "",
    val stage: String = "",
    val cnrNumber: String = "",
    val status: String = "PENDING",
    val hasUnreadChangeAlert: Boolean = false
)

enum class LegalDraftTemplate(
    val title: String,
    val subtitle: String,
    val shortBadge: String
) {
    VAKALATNAMA(
        title = "Vakalatnama",
        subtitle = "Advocate appearance & authority memo",
        shortBadge = "VAKALAT"
    ),
    ADJOURNMENT_APPLICATION(
        title = "Adjournment Application",
        subtitle = "Prayer for short date / personal exemption",
        shortBadge = "ADJOURN"
    ),
    LEGAL_NOTICE(
        title = "Legal Demand Notice",
        subtitle = "Statutory notice u/s 80 CPC / 138 NI Act / Civil",
        shortBadge = "NOTICE"
    ),
    BAIL_APPLICATION(
        title = "Bail Application",
        subtitle = "Regular or Anticipatory Bail u/s 480/482/483 BNSS",
        shortBadge = "BAIL"
    ),
    CASE_SYNOPSIS(
        title = "Case Synopsis & List of Dates",
        subtitle = "Chronological brief for arguments & hearings",
        shortBadge = "SYNOPSIS"
    ),
    CLIENT_STATUS_MEMO(
        title = "Client Case Status Report",
        subtitle = "Formal client update with stage, fees & next steps",
        shortBadge = "MEMO"
    )
}
