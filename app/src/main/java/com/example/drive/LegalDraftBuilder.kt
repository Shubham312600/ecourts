package com.example.drive

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.CaseAdvocateExtras
import com.example.data.LegalDraftTemplate
import com.example.data.SavedCase
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class SavedDraftDocxResult(
    val fileName: String,
    val locationLabel: String,
    val shareUri: Uri
)

/**
 * Generates pre-filled Indian courtroom legal drafts (.docx & editable plain text)
 * and formatted WhatsApp client hearing updates.
 */
object LegalDraftBuilder {

    private val displayDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

    fun buildTemplateText(
        template: LegalDraftTemplate,
        savedCase: SavedCase?,
        extras: CaseAdvocateExtras? = null,
        customFacts: String = "",
        advocateNameOverride: String = ""
    ): String {
        val today = LocalDate.now().format(displayDateFmt)
        val courtName = buildString {
            val complex = savedCase?.courtComplex?.takeIf { it.isNotBlank() }
            val hall = savedCase?.courtHall?.takeIf { it.isNotBlank() }
            val district = savedCase?.district?.takeIf { it.isNotBlank() }
            val state = savedCase?.state?.takeIf { it.isNotBlank() }
            when {
                hall != null && district != null -> append("THE HON'BLE COURT OF $hall, $district${state?.let { ", $it" }.orEmpty()}")
                complex != null -> append("THE HON'BLE $complex${district?.let { ", $it" }.orEmpty()}")
                district != null -> append("THE HON'BLE DISTRICT COURT, $district${state?.let { ", $it" }.orEmpty()}")
                else -> append("THE HON'BLE COURT OF COMPETENT JURISDICTION")
            }
        }
        val caseNo = savedCase?.caseNumber?.takeIf { it.isNotBlank() } ?: "[CASE NUMBER / YEAR]"
        val cnr = savedCase?.cnrNumber?.takeIf { it.isNotBlank() } ?: "[16-DIGIT CNR NUMBER]"
        val petitioner = savedCase?.petitioner?.takeIf { it.isNotBlank() }
            ?: savedCase?.title?.substringBefore(" Vs ", "")?.takeIf { it.isNotBlank() }
            ?: "[PETITIONER / PLAINTIFF / COMPLAINANT NAME]"
        val respondent = savedCase?.respondent?.takeIf { it.isNotBlank() }
            ?: savedCase?.title?.substringAfter(" Vs ", "")?.takeIf { it.isNotBlank() }
            ?: "[RESPONDENT / DEFENDANT / ACCUSED NAME]"
        val advocate = advocateNameOverride.trim().ifBlank {
            savedCase?.advocate?.takeIf { it.isNotBlank() } ?: "[ADVOCATE NAME & ENROLMENT NO.]"
        }
        val nextHearing = savedCase?.nextHearingDate?.takeIf { it.isNotBlank() } ?: "[NEXT HEARING DATE]"
        val stage = savedCase?.stage?.takeIf { it.isNotBlank() } ?: "Arguments / Necessary Orders"
        val acts = savedCase?.actSection?.takeIf { it.isNotBlank() } ?: "[RELEVANT ACT & SECTION]"
        val factsBlock = customFacts.trim().ifBlank {
            savedCase?.notes?.takeIf { it.isNotBlank() }
                ?: "[Insert brief material facts, dates, and specific grounds here]"
        }

        return when (template) {
            LegalDraftTemplate.VAKALATNAMA -> """
IN $courtName

Case No.: $caseNo
CNR No.: $cnr

IN THE MATTER OF:
$petitioner                                     ... Petitioner / Plaintiff / Complainant
                    VERSUS
$respondent                                     ... Respondent / Defendant / Accused

VAKALATNAMA

KNOW ALL to whom these presents shall come that I/We, ${extras?.clientName?.takeIf { it.isNotBlank() } ?: petitioner}, the undersigned party in the above-noted matter, do hereby appoint and retain:

Advocate: $advocate

to act, appear, and plead on my/our behalf in the above-mentioned case, to sign, verify, and present pleadings, applications, affidavits, vakalatnamas, compromise deeds, withdraw or deposit moneys, obtain certified copies, and do all other lawful acts necessary for the conduct of the case.

I/We hereby agree to ratify and confirm all acts done by the said Advocate on my/our behalf and undertake to pay the agreed professional fees and court expenses.

IN WITNESS WHEREOF I/We have set my/our hand to this Vakalatnama on this $today.

Accepted & Filed by:
__________________________                      __________________________
Advocate: $advocate                             Client / Executant Signature
Enrolment No.: [BAR ENROLMENT]                  Phone: ${extras?.clientPhone?.takeIf { it.isNotBlank() } ?: "[PHONE]"}
            """.trimIndent()

            LegalDraftTemplate.ADJOURNMENT_APPLICATION -> """
IN $courtName

Case No.: $caseNo
CNR No.: $cnr
Fixed for: $nextHearing  |  Stage: $stage

$petitioner                                     ... Petitioner / Plaintiff
                    VERSUS
$respondent                                     ... Respondent / Defendant

APPLICATION FOR SHORT ADJOURNMENT

MOST RESPECTFULLY SHOWETH:

1. That the above-titled matter is listed before this Hon'ble Court on $nextHearing for "$stage".

2. That due to bona fide and unavoidable circumstances — $factsBlock — the Applicant / undersigned Counsel is unable to proceed effectively on the date fixed.

3. That the present request for a short adjournment is bona fide, made in the interest of justice, and shall not cause prejudice to the opposite party.

PRAYER:
It is therefore most respectfully prayed that this Hon'ble Court may graciously be pleased to adjourn the matter to a short convenient date in the interest of justice.

Place: ${savedCase?.district?.takeIf { it.isNotBlank() } ?: "[CITY]"}
Date: $today

Through Counsel:
$advocate
Counsel for Applicant
            """.trimIndent()

            LegalDraftTemplate.LEGAL_NOTICE -> """
REGISTERED A.D. / SPEED POST / EMAIL / WHATSAPP
LEGAL DEMAND NOTICE

Date: $today

TO,
$respondent
[Complete Postal Address / Email]

SUBJECT: Legal Notice on behalf of my client $petitioner regarding Case / Matter $caseNo ($acts).

Sir / Madam,

Under instructions from and on behalf of my client, ${extras?.clientName?.takeIf { it.isNotBlank() } ?: petitioner}, I hereby serve upon you the following Legal Notice:

1. BACKGROUND & FACTS:
$factsBlock

2. LEGAL LIABILITY:
Your acts and omissions constitute a clear breach of legal obligations attracting civil and/or criminal consequences under $acts.

3. DEMAND & STATUTORY PERIOD:
You are hereby called upon to comply with my client's lawful demand and settle the claim within 15 (fifteen) days from the receipt of this Legal Notice, failing which my client shall be constrained to initiate appropriate civil/criminal proceedings before the competent Court of Law entirely at your risk, cost, and consequences.

A copy of this Notice is retained in my office for record and further legal action.

Yours faithfully,
$advocate
Advocate for ${extras?.clientName?.takeIf { it.isNotBlank() } ?: petitioner}
            """.trimIndent()

            LegalDraftTemplate.BAIL_APPLICATION -> """
IN $courtName

Case / Bail Application No.: $caseNo
CNR No.: $cnr
FIR / Crime Details: ${savedCase?.firNumber?.takeIf { it.isNotBlank() } ?: "[FIR NO. / YEAR / POLICE STATION]"}
Under Sections: $acts

$petitioner                                     ... Applicant / Accused
                    VERSUS
$respondent                                     ... State / Complainant

APPLICATION FOR GRANT OF REGULAR / ANTICIPATORY BAIL
(Under Section 480 / 482 / 483 of the Bharatiya Nagarik Suraksha Sanhita, 2023)

MOST RESPECTFULLY SHOWETH:

1. That the Applicant is a law-abiding citizen with deep roots in society and has been falsely implicated in the present matter.

2. BRIEF FACTS & GROUNDS FOR BAIL:
$factsBlock

3. That the Applicant undertakes to cooperate fully with the investigation/trial, appear on every date of hearing, and not tamper with evidence or influence any prosecution witness.

4. That no fruitful purpose shall be served by keeping the Applicant in custody, and the Applicant is ready and willing to furnish sound solvent surety to the satisfaction of this Hon'ble Court.

PRAYER:
It is therefore most respectfully prayed that this Hon'ble Court may kindly be pleased to enlarge the Applicant on bail on such terms and conditions as this Hon'ble Court deems fit and proper in the interest of justice.

Place: ${savedCase?.district?.takeIf { it.isNotBlank() } ?: "[CITY]"}
Date: $today

Submitted by:
$advocate
Counsel for the Applicant / Accused
            """.trimIndent()

            LegalDraftTemplate.CASE_SYNOPSIS -> """
CASE SYNOPSIS & LIST OF DATES

Court: $courtName
Case No.: $caseNo  |  CNR: $cnr
Title: $petitioner Vs $respondent
Acts & Sections: $acts
Current Stage: $stage  |  Next Hearing: $nextHearing
Counsel: $advocate

1. SHORT SYNOPSIS:
$factsBlock

2. CHRONOLOGICAL LIST OF DATES & EVENTS:
- [Filing Date] : Institution / Filing of the present proceeding.
- [Last Hearing] : Prior court direction / interim order passed.
- $nextHearing : Listed for "$stage".

3. KEY LEGAL ISSUES & SUBMISSIONS:
- Issue 1: Maintainability and territorial/pecuniary jurisdiction.
- Issue 2: Documentary evidence & statutory compliance under $acts.
- Relief Sought: [Specify primary & interim relief prayed for].

Prepared on $today via eCourts AI v2.0.
            """.trimIndent()

            LegalDraftTemplate.CLIENT_STATUS_MEMO -> {
                val feeSummary = if (extras != null && (extras.totalBilledInr > 0 || extras.totalReceivedInr > 0 || extras.totalExpensesInr > 0)) {
                    "\n\nFEE & EXPENSE SUMMARY:\n- Total Billed: ₹${extras.totalBilledInr.toLong()}\n- Court Expenses: ₹${extras.totalExpensesInr.toLong()}\n- Received: ₹${extras.totalReceivedInr.toLong()}\n- Balance Due: ₹${extras.balanceDueInr.toLong()}"
                } else ""
                """
CLIENT CASE STATUS REPORT

Date: $today
Client: ${extras?.clientName?.takeIf { it.isNotBlank() } ?: petitioner}
Case Title: $petitioner Vs $respondent
Case Number: $caseNo  |  CNR: $cnr
Court: $courtName
Current Stage: $stage
Next Date of Hearing: $nextHearing

PROCEEDINGS & UPDATE:
$factsBlock

NEXT ACTION REQUIRED FROM CLIENT:
- Please confirm availability and bring any pending original documents prior to $nextHearing.$feeSummary

Regards,
$advocate
                """.trimIndent()
            }
        }
    }

    fun buildWhatsAppClientUpdate(
        savedCase: SavedCase,
        extras: CaseAdvocateExtras?
    ): String {
        val clientGreeting = extras?.clientName?.takeIf { it.isNotBlank() }?.let { "Dear $it," } ?: "Dear Client,"
        val nextDate = savedCase.nextHearingDate?.takeIf { it.isNotBlank() } ?: "To be announced"
        val stage = savedCase.stage?.takeIf { it.isNotBlank() } ?: savedCase.statusEnum.label
        val court = listOfNotNull(
            savedCase.courtHall?.takeIf { it.isNotBlank() },
            savedCase.courtComplex?.takeIf { it.isNotBlank() },
            "${savedCase.district}, ${savedCase.state}".takeIf { savedCase.district.isNotBlank() }
        ).joinToString(", ")
        val latestNote = extras?.voiceNotes?.firstOrNull()?.let { note ->
            note.aiSummary?.lines()?.firstOrNull { it.isNotBlank() } ?: note.rawTranscript.take(160)
        } ?: savedCase.notes?.take(160)

        return buildString {
            appendLine(clientGreeting)
            appendLine()
            appendLine("⚖️ *Court Hearing Update — eCourts AI*")
            appendLine("*Case:* ${savedCase.title}")
            appendLine("*Case No.:* ${savedCase.caseNumber}")
            if (!savedCase.cnrNumber.isNullOrBlank()) {
                appendLine("*CNR:* ${savedCase.cnrNumber}")
            }
            if (court.isNotBlank()) {
                appendLine("*Court:* $court")
            }
            appendLine("*Next Hearing Date:* $nextDate")
            appendLine("*Stage / Purpose:* $stage")
            if (!latestNote.isNullOrBlank()) {
                appendLine("*Note:* $latestNote")
            }
            if (extras != null && extras.balanceDueInr > 0.0) {
                appendLine("*Pending Fee/Expense Balance:* ₹${extras.balanceDueInr.toLong()}")
            }
            appendLine()
            append("Please stay in touch before the hearing date. — ${savedCase.advocate ?: "Advocate Chamber"}")
        }
    }

    fun exportDraftDocxToDevice(
        context: Context,
        title: String,
        subtitle: String,
        draftBody: String
    ): Result<SavedDraftDocxResult> = runCatching {
        val docxBytes = CaseDocxBuilder.buildGeneralReportDocx(
            title = title,
            subtitle = subtitle,
            bodyText = draftBody
        )
        val safeTitle = title
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "Legal_Draft" }
        val fileName = "${safeTitle}_${LocalDate.now()}.docx"

        // Always keep a FileProvider copy in cache for instant sharing
        val cacheDir = File(context.cacheDir, "drafts").apply { mkdirs() }
        val cacheFile = File(cacheDir, fileName)
        cacheFile.writeBytes(docxBytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        val locationLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, MIME_DOCX)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/eCourts AI Drafts")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(docxBytes) }
                "Downloads / eCourts AI Drafts / $fileName"
            } else {
                "App Cache / $fileName"
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "eCourts AI Drafts"
            ).apply { mkdirs() }
            File(dir, fileName).writeBytes(docxBytes)
            "Downloads / eCourts AI Drafts / $fileName"
        }

        SavedDraftDocxResult(
            fileName = fileName,
            locationLabel = locationLabel,
            shareUri = shareUri
        )
    }
}
