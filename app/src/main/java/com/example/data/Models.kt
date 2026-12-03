package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class CourtTier(val label: String) {
    DISTRICT_COURT("DISTRICT COURT"),
    HIGH_COURT("HIGH COURT")
}

enum class CaseStatus(val label: String) {
    PENDING("Pending"),
    DISPOSED("Disposed")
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
    val subtitle: String,
    val primaryHint: String
) {
    CASE_NUMBER("Case Number", "Case type, number & year", "e.g., CS/142/2026 or 142"),
    PARTY_NAME("Party Name", "Petitioner or respondent name", "e.g., Sharma or State"),
    FILING_NUMBER("Filing Number", "Registration or filing no.", "e.g., FIL/2026/0891"),
    FIR_NUMBER("FIR Number", "Police station & FIR no.", "e.g., FIR 118/2026"),
    ADVOCATE("Advocate", "Advocate name or bar code", "e.g., Adv. Meera Nair"),
    ACT("Act", "Statute, Act & Section", "e.g., IPC 420 / BNS 318"),
    CASE_TYPE("Case Type", "Civil Suit, Writ, Bail, etc.", "e.g., Writ Petition"),
    CAVEAT("Caveat", "Caveator or caveat number", "e.g., CAV/44/2026"),
    CNR_NUMBER("CNR Number", "16-character eCourts CNR", "e.g., DLCT010045122026")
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

fun parseCourtTier(raw: String?): CourtTier =
    CourtTier.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: CourtTier.DISTRICT_COURT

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

data class CourtComplexInfo(
    val name: String,
    val state: String,
    val district: String,
    val courtTier: CourtTier,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val courtHalls: List<String>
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
    val caveatNumber: String? = null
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
    val courtTier: CourtTier
)

data class ExecutedAction(
    val toolName: String,
    val label: String,
    val detail: String,
    val targetTab: AppTab? = null
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actions: List<ExecutedAction> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
