package com.example.network

import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.AppTab
import com.example.data.CaseSearchMode
import com.example.data.DrawerDestination
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EVehicleResponseParserTest {

    @Test
    fun parseChallanRowsJson_rejectsCalendarDatepickerJunkAndKeepsRealChallans() {
        val calendarHeaders = JSONArray(listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"))
        val challanHeaders = JSONArray(
            listOf("Challan No", "Violator Name", "Challan Date", "Offence", "Amount", "Status", "Place")
        )
        val rows = JSONArray().apply {
            // Calendar datepicker weekday row & day numbers (must be rejected)
            put(
                JSONObject()
                    .put("headers", calendarHeaders)
                    .put("cells", JSONArray(listOf("1", "2", "3", "4", "5", "6", "7")))
            )
            put(
                JSONObject()
                    .put("headers", JSONArray())
                    .put("cells", JSONArray(listOf("15", "16", "17", "18", "19", "20", "21")))
            )
            // Genuine Parivahan challan row (must be kept)
            put(
                JSONObject()
                    .put("headers", challanHeaders)
                    .put(
                        "cells",
                        JSONArray(
                            listOf(
                                "HR3025091844210",
                                "RAHUL SHARMA",
                                "18-09-2025",
                                "Overspeeding",
                                "Rs. 2,000",
                                "Pending",
                                "NH-19 Palwal"
                            )
                        )
                    )
            )
            // Paid challan row (must be kept with isPending=false)
            put(
                JSONObject()
                    .put("headers", challanHeaders)
                    .put(
                        "cells",
                        JSONArray(
                            listOf(
                                "HR3024011000123",
                                "RAHUL SHARMA",
                                "10-01-2024",
                                "Without Helmet",
                                "1000",
                                "Disposed / Paid",
                                "Sector 12"
                            )
                        )
                    )
            )
        }

        val parsed = EVehicleResponseParser.parseChallanRowsJson(
            rowsArr = rows,
            fallbackPlate = "HR30AB1234",
            sourcePortal = "Parivahan e-Challan"
        )

        assertEquals(2, parsed.size)
        assertEquals("HR3025091844210", parsed[0].challanNumber)
        assertEquals(2000, parsed[0].fineAmountInr)
        assertTrue(parsed[0].isPending)

        assertEquals("HR3024011000123", parsed[1].challanNumber)
        assertFalse(parsed[1].isPending)
    }

    @Test
    fun parseVahanRcFields_extractsStructuredRcRecord() {
        val fieldsJson = JSONObject()
            .put("Owner Name", "R*H*L S*A*M*")
            .put("Maker / Model", "MARUTI SUZUKI SWIFT ZXI")
            .put("Vehicle Class", "Motor Car(LMV)")
            .put("Fuel", "PETROL")
            .put("Registering Authority", "PALWAL RTO, HARYANA")
            .put("Registration Date", "12-Mar-2021")
            .put("Fitness/REGN Upto", "11-Mar-2036")
            .put("Insurance Upto", "10-Mar-2027")
            .put("PUCC Upto", "05-Oct-2026")
            .put("RC Status", "ACTIVE")

        val rc = EVehicleResponseParser.parseVahanRcFields(
            fieldsObj = fieldsJson,
            cleanPlate = "HR30AB1234"
        )

        assertEquals("HR30AB1234", rc.registrationNumber)
        assertEquals("MARUTI SUZUKI SWIFT ZXI", rc.makerModel)
        assertEquals("PETROL", rc.fuelType)
        assertEquals("10-Mar-2027", rc.insuranceValidUpto)
        assertEquals("05-Oct-2026", rc.puccValidUpto)
    }

    @Test
    fun parsePuccAndSarathiFields_extractValidRecordsAndHandleEmptyObjects() {
        val emptyPucc = EVehicleResponseParser.parsePuccFields(JSONObject(), "HR30AB1234")
        assertTrue(emptyPucc.certificateNumber.isBlank())
        assertTrue(emptyPucc.validUpto.isBlank())

        val emptyDl = EVehicleResponseParser.parseSarathiDlFields(JSONObject(), "HR3020190012345", "01-01-1995")
        assertTrue(emptyDl.holderName.isBlank())
        assertTrue(emptyDl.nonTransportValidUpto.isBlank())

        val pucc = EVehicleResponseParser.parsePuccFields(
            fieldsObj = JSONObject()
                .put("PUCC Certificate No", "HR0300012345678")
                .put("Test Date", "05-Apr-2026")
                .put("Valid Upto", "04-Oct-2026")
                .put("Fuel Type", "Petrol"),
            cleanPlate = "HR30AB1234"
        )
        assertEquals("HR0300012345678", pucc.certificateNumber)
        assertEquals("04-Oct-2026", pucc.validUpto)

        val dl = EVehicleResponseParser.parseSarathiDlFields(
            fieldsObj = JSONObject()
                .put("Holder Name", "AMIT KUMAR")
                .put("Status", "ACTIVE")
                .put("Non-Transport Valid To", "14-Aug-2038")
                .put("COV", "LMV, MCWG"),
            cleanDl = "HR3020190012345",
            dobDdMmYyyy = "01-01-1995"
        )
        assertEquals("AMIT KUMAR", dl.holderName)
        assertEquals("14-Aug-2038", dl.nonTransportValidUpto)
    }

    @Test
    fun classifyPortalMessage_identifiesCaptchaChassisOtpAndNoRecords() {
        val captcha = EVehicleResponseParser.classifyPortalMessage("Invalid Captcha code entered")
        assertEquals(PortalAlertKind.INVALID_CAPTCHA, captcha.kind)
        assertTrue(captcha.needsFreshCaptcha)

        val chassis = EVehicleResponseParser.classifyPortalMessage("Please enter last 5 digits of Chassis Number")
        assertEquals(PortalAlertKind.CHASSIS_REQUIRED, chassis.kind)
        assertTrue(chassis.needsFreshCaptcha)

        val otp = EVehicleResponseParser.classifyPortalMessage("Please enter OTP sent to registered mobile")
        assertEquals(PortalAlertKind.OTP_REQUIRED, otp.kind)

        val empty = EVehicleResponseParser.classifyPortalMessage("No Challan Details Found for this vehicle")
        assertEquals(PortalAlertKind.NOT_FOUND, empty.kind)
        assertFalse(empty.needsFreshCaptcha)
    }

    @Test
    fun minimalModeToggle_andAntiLockoutSafeguardsWorkCleanly() {
        val initial = AppCustomizationConfig(
            quickActionChipsEnabled = true,
            showAiJudgeBanner = true,
            judicialAnimationsEnabled = true
        )
        val minimal = AppCustomizationEngine.setMinimalMode(initial, enabled = true)
        assertTrue(minimal.minimalModeEnabled)
        assertFalse(minimal.quickActionChipsEnabled)
        assertFalse(minimal.showAiJudgeBanner)

        val restored = AppCustomizationEngine.setMinimalMode(minimal, enabled = false)
        assertFalse(restored.minimalModeEnabled)
        assertTrue(restored.quickActionChipsEnabled)
        assertTrue(restored.showAiJudgeBanner)

        // Anti-lockout: Settings cannot be hidden
        val attemptedHideSettings = AppCustomizationEngine.setDrawerItemVisible(
            restored,
            DrawerDestination.SETTINGS,
            visible = false
        )
        assertTrue(DrawerDestination.SETTINGS in AppCustomizationEngine.visibleDrawerItems(attemptedHideSettings))

        // Anti-lockout: Cannot hide all main tabs
        var cfg = restored
        AppTab.entries.forEach { tab ->
            cfg = AppCustomizationEngine.setTabEnabled(cfg, tab, enabled = false)
        }
        assertTrue(AppCustomizationEngine.visibleTabs(cfg).isNotEmpty())

        // Anti-lockout: Cannot hide all search modes
        var searchCfg = restored
        CaseSearchMode.entries.forEach { mode ->
            searchCfg = AppCustomizationEngine.setSearchModeEnabled(searchCfg, mode, enabled = false)
        }
        assertTrue(AppCustomizationEngine.visibleSearchModes(searchCfg).isNotEmpty())
    }

    @Test
    fun parseChallanJsonPayload_extractsNestedParivahanAjaxChallans() {
        val ajaxPayload = """
            {
              "status": 200,
              "results": [
                {
                  "challan_no": "HR3026040199881",
                  "vehicle_no": "HR30AG8437",
                  "accused_name": "VIKAS YADAV",
                  "challan_date_time": "01-04-2026 11:20",
                  "offence_name": "Signal Jumping",
                  "amount": 1000,
                  "challan_status": "Pending",
                  "challan_place": "Palwal Chowk"
                },
                {
                  "challan_no": "HR3025011200044",
                  "vehicle_no": "HR30AG8437",
                  "accused_name": "VIKAS YADAV",
                  "challan_date_time": "12-01-2025 09:05",
                  "offence_name": "Without Helmet",
                  "amount": "500",
                  "challan_status": "Disposed",
                  "challan_place": "Agra Chowk"
                }
              ]
            }
        """.trimIndent()

        val parsed = EVehicleResponseParser.parseChallanJsonPayload(
            rawJson = ajaxPayload,
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Parivahan e-Challan"
        )
        assertEquals(2, parsed.size)
        assertEquals("HR3026040199881", parsed[0].challanNumber)
        assertEquals(1000, parsed[0].fineAmountInr)
        assertTrue(parsed[0].isPending)
        assertEquals("HR3025011200044", parsed[1].challanNumber)
        assertFalse(parsed[1].isPending)
    }

    @Test
    fun parseInteractivePortalPayload_syncsLiveRcAndZeroChallanStates() {
        val rcPayload = JSONObject()
            .put(
                "fields",
                JSONObject()
                    .put("Owner Name", "S*N*E*P K*M*R")
                    .put("Maker / Model", "TVS IQUBE ELECTRIC SMARTXONNECT")
                    .put("Vehicle Class", "M-Cycle/Scooter(2WN)")
                    .put("Fuel", "ELECTRIC(BOV)")
                    .put("Insurance Company", "GoDigit General Insurance Ltd.")
                    .put("Insurance Upto", "24-Mar-2031")
                    .put("RC Status", "ACTIVE")
            )
            .put("rows", JSONArray())
            .put("xhrResponses", JSONArray())
            .put("bodyText", "TVS IQUBE ELECTRIC SMARTXONNECT ACTIVE")
            .toString()

        val rcRes = EVehicleResponseParser.parseInteractivePortalPayload(
            service = com.example.data.NativeVehicleServiceTab.VAHAN_RC,
            payloadJson = rcPayload,
            fallbackPlate = "HR30AG8437"
        )
        assertTrue(rcRes.ok)
        assertEquals("TVS IQUBE ELECTRIC SMARTXONNECT", rcRes.rcRecord?.makerModel)
        assertEquals("GoDigit General Insurance Ltd.", rcRes.rcRecord?.insuranceCompany)

        val zeroChallanPayload = JSONObject()
            .put("fields", JSONObject())
            .put("rows", JSONArray())
            .put("xhrPayloads", JSONArray())
            .put("bodyText", "Challan Details Not Found for HR30AG8437")
            .toString()

        val zeroRes = EVehicleResponseParser.parseInteractivePortalPayload(
            service = com.example.data.NativeVehicleServiceTab.ECHALLAN,
            payloadJson = zeroChallanPayload,
            fallbackPlate = "HR30AG8437"
        )
        assertTrue(zeroRes.ok)
        assertTrue(zeroRes.challans.isEmpty())
    }

    @Test
    fun indianVehicleBrandCatalog_filtersBrandsAndModelsForCarsAndTwoWheelers() {
        val tvsMatches = com.example.data.IndianVehicleBrandCatalog.filterBrands(
            vehicleType = com.example.data.VehicleType.SCOOTER,
            query = "iQube"
        )
        assertTrue(tvsMatches.any { it.brand.equals("TVS", ignoreCase = true) })

        val marutiMatches = com.example.data.IndianVehicleBrandCatalog.filterBrands(
            vehicleType = com.example.data.VehicleType.CAR,
            query = "Maruti"
        )
        assertTrue(marutiMatches.isNotEmpty())
        assertTrue(marutiMatches.first().models.any { it.contains("Swift", ignoreCase = true) })
    }

    @Test
    fun mapStateCodeToVirtualCourtState_detectsIndianStatesFromPlatePrefix() {
        assertEquals("Haryana", EVehicleResponseParser.mapStateCodeToVirtualCourtState("HR30AG8437"))
        assertEquals("Delhi", EVehicleResponseParser.mapStateCodeToVirtualCourtState("DL01AB1234"))
        assertEquals("Uttar Pradesh", EVehicleResponseParser.mapStateCodeToVirtualCourtState("UP16CD9999"))
        assertEquals("Maharashtra", EVehicleResponseParser.mapStateCodeToVirtualCourtState("MH12EF5678"))
        assertEquals("Karnataka", EVehicleResponseParser.mapStateCodeToVirtualCourtState("KA05GH4321"))
        assertEquals("Gujarat", EVehicleResponseParser.mapStateCodeToVirtualCourtState("GJ01JK1111"))
    }

    @Test
    fun inspectChallanXhrPayloads_surfacesInvalidCaptchaOtpChassisAndNotFoundInsteadOfSilentEmpty() {
        val invalidCaptchaXhr = listOf("""{"status":"failed","message":"Invalid Captcha entered"}""")
        val capRes = EVehicleResponseParser.inspectChallanXhrPayloads(
            payloads = invalidCaptchaXhr,
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Parivahan e-Challan"
        )
        assertTrue(capRes.invalidCaptcha)
        assertTrue(capRes.challans.isEmpty())
        assertTrue(capRes.errorMessage?.contains("Invalid Captcha", ignoreCase = true) == true)

        val notFoundXhr = listOf("""{"status":200,"results":[],"message":"Challan Not Found"}""")
        val nfRes = EVehicleResponseParser.inspectChallanXhrPayloads(
            payloads = notFoundXhr,
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Haryana Virtual Traffic Court"
        )
        assertTrue(nfRes.confirmedNoRecord)
        assertFalse(nfRes.invalidCaptcha)
        assertTrue(nfRes.challans.isEmpty())

        val otpXhr = listOf("""{"status":401,"msg":"Please enter OTP sent to registered mobile number"}""")
        val otpRes = EVehicleResponseParser.inspectChallanXhrPayloads(
            payloads = otpXhr,
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Parivahan e-Challan"
        )
        assertTrue(otpRes.otpRequired)

        val chassisXhr = listOf("""{"status":"error","error":"Last 5 digits of Chassis Number required"}""")
        val chRes = EVehicleResponseParser.inspectChallanXhrPayloads(
            payloads = chassisXhr,
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Parivahan e-Challan"
        )
        assertTrue(chRes.chassisRequired)
    }

    @Test
    fun inspectChallanXhrPayloads_parsesVirtualCourtHtmlFragmentAndExtendedJsonAliases() {
        val virtualCourtHtml = """
            <table class="table table-bordered">
              <thead>
                <tr><th>Challan No</th><th>Party Name</th><th>Challan Date</th><th>Offence</th><th>Proposed Fine</th><th>Status</th><th>Court Name</th></tr>
              </thead>
              <tbody>
                <tr>
                  <td>HR2026040112345</td>
                  <td>AMIT SHARMA</td>
                  <td>01-04-2026</td>
                  <td>Over Speeding Sec 183 MV Act</td>
                  <td>Rs. 2000</td>
                  <td>Pending</td>
                  <td>Virtual Court Haryana Traffic</td>
                </tr>
              </tbody>
            </table>
        """.trimIndent()

        val htmlInspection = EVehicleResponseParser.inspectChallanXhrPayloads(
            payloads = listOf(virtualCourtHtml),
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Haryana Virtual Traffic Court"
        )
        assertEquals(1, htmlInspection.challans.size)
        assertEquals("HR2026040112345", htmlInspection.challans[0].challanNumber)
        assertEquals(2000, htmlInspection.challans[0].fineAmountInr)
        assertTrue(htmlInspection.challans[0].isPending)

        val vcJson = """
            {
              "data": [
                {
                  "cnr": "VC-HR-99001122",
                  "veh_no": "HR30AG8437",
                  "party_name": "AMIT SHARMA",
                  "date_of_challan": "02-05-2026",
                  "offenses": "Red Light Jump",
                  "proposed_fine": 1000,
                  "status": "Pending in Court"
                }
              ]
            }
        """.trimIndent()
        val jsonInspection = EVehicleResponseParser.inspectChallanXhrPayloads(
            payloads = listOf(vcJson),
            fallbackPlate = "HR30AG8437",
            sourcePortal = "Haryana Virtual Traffic Court"
        )
        assertEquals(1, jsonInspection.challans.size)
        assertEquals("VC-HR-99001122", jsonInspection.challans[0].challanNumber)
        assertEquals(1000, jsonInspection.challans[0].fineAmountInr)
        assertEquals("Red Light Jump", jsonInspection.challans[0].offence)
    }

    @Test
    fun normalizeLast5ChassisInput_preservesShortTypingAndExtractsTailOfFullVin() {
        assertEquals("A12", EVehicleResponseParser.normalizeLast5ChassisInput("a12"))
        assertEquals("98765", EVehicleResponseParser.normalizeLast5ChassisInput("MA3FJEB1S0098765"))
        assertEquals("4K9Z2", EVehicleResponseParser.normalizeLast5ChassisInput("  mal-bb51bl-4k9z2  "))
        assertEquals("", EVehicleResponseParser.normalizeLast5ChassisInput("---"))
    }

    @Test
    fun mergePortalChallans_preservesOtherPortalRecordsAndClearsStaleSamePortalRecords() {
        val vcChallan = com.example.data.LiveChallanRecord(
            challanNumber = "HRVC20260001",
            vehicleNumber = "HR30G2624",
            fineAmountInr = 2000,
            isPending = true,
            sourcePortal = "Haryana Virtual Traffic Court"
        )
        val parivahanChallan = com.example.data.LiveChallanRecord(
            challanNumber = "HRPV20260002",
            vehicleNumber = "HR30G2624",
            fineAmountInr = 500,
            isPending = true,
            sourcePortal = "Parivahan e-Challan"
        )

        // Checking Parivahan returns 0 -> Virtual Court challan must still be preserved!
        val afterParivahanZero = EVehicleResponseParser.mergePortalChallans(
            existing = listOf(vcChallan, parivahanChallan),
            incoming = emptyList(),
            sourcePortalKey = "parivahan"
        )
        assertEquals(1, afterParivahanZero.size)
        assertEquals("HRVC20260001", afterParivahanZero[0].challanNumber)

        // Checking Virtual Court returns 0 -> Virtual Court challan is cleared while Parivahan stays!
        val afterVcZero = EVehicleResponseParser.mergePortalChallans(
            existing = listOf(vcChallan, parivahanChallan),
            incoming = emptyList(),
            sourcePortalKey = "virtual"
        )
        assertEquals(1, afterVcZero.size)
        assertEquals("HRPV20260002", afterVcZero[0].challanNumber)

        // Fresh Virtual Court challan updates Virtual Court while keeping Parivahan
        val freshVc = vcChallan.copy(challanNumber = "HRVC20260099", fineAmountInr = 1500)
        val afterVcFresh = EVehicleResponseParser.mergePortalChallans(
            existing = listOf(vcChallan, parivahanChallan),
            incoming = listOf(freshVc),
            sourcePortalKey = "virtual"
        )
        assertEquals(2, afterVcFresh.size)
        assertTrue(afterVcFresh.any { it.challanNumber == "HRVC20260099" })
        assertTrue(afterVcFresh.any { it.challanNumber == "HRPV20260002" })
        assertFalse(afterVcFresh.any { it.challanNumber == "HRVC20260001" })
    }

    @Test
    fun isMeaningfulChallanXhrPayload_ignoresUnrelatedTokensAndAcceptsRealResponses() {
        assertFalse(EVehicleResponseParser.isMeaningfulChallanXhrPayload("""{"status":"ok","token":"abc123"}"""))
        assertFalse(EVehicleResponseParser.isMeaningfulChallanXhrPayload("   "))
        assertFalse(EVehicleResponseParser.isMeaningfulChallanXhrPayload("ok"))

        assertTrue(EVehicleResponseParser.isMeaningfulChallanXhrPayload("""{"status":"error","message":"Invalid Captcha"}"""))
        assertTrue(EVehicleResponseParser.isMeaningfulChallanXhrPayload("""{"results":[],"message":"No record found"}"""))
        assertTrue(EVehicleResponseParser.isMeaningfulChallanXhrPayload("""{"challan_no":"HR302601","amount":1000}"""))
        assertTrue(EVehicleResponseParser.isMeaningfulChallanXhrPayload("<table><tr><td>Challan No</td></tr></table>"))
        assertTrue(EVehicleResponseParser.isMeaningfulChallanXhrPayload("""{"msg":"Please enter OTP"}"""))
    }

    @Test
    fun virtualCourtStateSearchTerms_includesOfficialAliases() {
        assertTrue(EVehicleResponseParser.virtualCourtStateSearchTerms("Haryana").contains("haryana"))
        val delhiTerms = EVehicleResponseParser.virtualCourtStateSearchTerms("Delhi")
        assertTrue(delhiTerms.contains("delhi"))
        assertTrue(delhiTerms.contains("nct"))

        val odishaTerms = EVehicleResponseParser.virtualCourtStateSearchTerms("Odisha")
        assertTrue(odishaTerms.contains("odisha"))
        assertTrue(odishaTerms.contains("orissa"))

        val jkTerms = EVehicleResponseParser.virtualCourtStateSearchTerms("Jammu and Kashmir")
        assertTrue(jkTerms.contains("jammu"))
    }
}


