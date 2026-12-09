package com.example.network

import com.example.data.VehiclePortalKind
import com.example.data.VehicleReferenceCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EVehicleRtoApiClientTest {

    // =========================================================================
    // 1. PURE DETERMINISTIC PARSER UNIT TESTS
    // =========================================================================

    @Test
    fun parseVahanXrcJson_extractsFullRtoRcInsuranceAndPucc() {
        val sampleJson = """
            {
              "data": {
                "owner_name": "R**** K****",
                "maker_name": "HERO MOTOCORP LTD",
                "maker_model": "HF DELUXE I3S",
                "vehicle_class": "M-Cycle/Scooter(2WN)",
                "fuel_type": "PETROL",
                "fuel_norms": "BHARAT STAGE VI",
                "reg_date": "18-Sep-2020",
                "fitness_upto": "17-Sep-2035",
                "tax_upto": "LTT",
                "registered_rto": "RTA PALWAL, HARYANA",
                "insurance_company": "GO DIGIT GENERAL INSURANCE LTD",
                "insurance_policy": "D2362XXXXX",
                "insurance_upto": "15-Nov-2026",
                "puc_no": "HR030001223344",
                "puc_upto": "10-May-2027",
                "financer_name": "CASH",
                "rc_status": "ACTIVE",
                "blacklist_status": "NA",
                "ownership": "1st Owner",
                "vehicle_age": "6 years",
                "colour": "BLACK",
                "cubic_capacity": "97.2 cc",
                "chassis_no": "MBLHAW12XXXXX9988",
                "engine_no": "HA11EVLXXXXX4421"
              }
            }
        """.trimIndent()

        val parsed = EVehicleRtoApiClient.parseVahanXrcJson(sampleJson, "HR30S1234")
        assertNotNull(parsed)
        val (rc, pucc) = parsed!!
        assertEquals("HR30S1234", rc.registrationNumber)
        assertEquals("R**** K****", rc.ownerName)
        assertTrue(rc.makerModel.contains("HERO MOTOCORP"))
        assertTrue(rc.makerModel.contains("HF DELUXE"))
        assertEquals("PETROL", rc.fuelType)
        assertEquals("BHARAT STAGE VI", rc.emissionNorms)
        assertEquals("GO DIGIT GENERAL INSURANCE LTD", rc.insuranceCompany)
        assertEquals("D2362XXXXX", rc.insurancePolicyNo)
        assertEquals("15-Nov-2026", rc.insuranceValidUpto)
        assertEquals("1st Owner", rc.ownershipSerial)
        assertEquals("BLACK", rc.colour)
        assertEquals("97.2 cc", rc.cubicCapacity)
        assertEquals("ACTIVE", rc.rcStatus)
        assertNotNull(pucc)
        assertEquals("HR030001223344", pucc!!.certificateNumber)
        assertEquals("10-May-2027", pucc.validUpto)
    }

    @Test
    fun parseVahanXChallanJson_parsesPendingAndDisposedChallans() {
        val sampleJson = """
            {
              "data": {
                "challans": [
                  {
                    "challan_number": "HR154180230415095035",
                    "challan_date": "15-Apr-2023",
                    "offence": "Driving Without Helmet",
                    "amount": 1000,
                    "status": "Pending",
                    "state": "Haryana",
                    "place": "Palwal NH-19"
                  },
                  {
                    "challan_number": "CH46894221028100084",
                    "challan_date": "28-Oct-2021",
                    "offence": "Over Speeding",
                    "amount": 2000,
                    "status": "Disposed",
                    "state": "Chandigarh",
                    "place": "Sector 17"
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = EVehicleRtoApiClient.parseVahanXChallanJson(sampleJson, "HR30G2624")
        assertNotNull(parsed)
        val (list, verified) = parsed!!
        assertTrue(verified)
        assertEquals(2, list.size)
        assertTrue(list[0].isPending)
        assertEquals(1000, list[0].fineAmountInr)
        assertEquals("HR154180230415095035", list[0].challanNumber)
        assertFalse(list[1].isPending)
        assertEquals(2000, list[1].fineAmountInr)
    }

    @Test
    fun parseVahanXChallanJson_marksNotCheckedEmptyResponseAsUnverified() {
        val uncheckedJson = """
            {
              "data": {
                "plate": "HR38AD6441",
                "challans": []
              },
              "meta": {
                "source": "stored",
                "verified": false,
                "reason": "not_checked"
              }
            }
        """.trimIndent()

        val parsed = EVehicleRtoApiClient.parseVahanXChallanJson(uncheckedJson, "HR38AD6441")
        assertNotNull(parsed)
        val (list, verified) = parsed!!
        assertTrue(list.isEmpty())
        assertFalse("VahanX meta.verified=false/not_checked must NEVER report verified=true", verified)
    }

    @Test
    fun parseVehicleInfoGuestChallanJson_parsesOnlineCourtPaidCountAndDeduplicatesOffences() {
        val sampleJson = """
            {
              "meta": {
                "processingStatus": "processed",
                "regNumber": "HR 38 AD 6441"
              },
              "data": [
                {
                  "type": "TITLE_HEADER",
                  "key": "TitleHeader",
                  "data": {
                    "tabs": [
                      { "text": "Pending", "sectionKey": "pending", "tag": { "text": "2" } },
                      { "text": "Paid", "sectionKey": "settlement", "tag": { "text": "1" } }
                    ]
                  }
                },
                {
                  "type": "CHALLAN_LISTING",
                  "key": "ChallanListing",
                  "sectionKey": "pending",
                  "data": {
                    "list": [
                      {
                        "id": "pending_online_section",
                        "lineTitle": { "title": "Pending online challans" },
                        "cardsData": {
                          "items": [
                            {
                              "id": "HR38AD6441_2026-03-21 09:35:54_500",
                              "header": { "label": "Challan #", "value": "#############" },
                              "title": "68. W/o reflex reflectors W/o reflex reflectors",
                              "subTitle": "Issued on 21 Mar, 2026",
                              "description": "AK14, Rajiv Colony, Sector 56, Faridabad",
                              "amount": 500,
                              "infoStrip": { "content": { "text": "Challan may go to court soon" } }
                            }
                          ]
                        }
                      },
                      {
                        "id": "pending_court_section",
                        "lineTitle": { "title": "Pending physical court challans (1)" },
                        "cardsData": {
                          "items": [
                            {
                              "id": "HR38AD6441_2024-10-27 13:11:00_1500",
                              "header": { "label": "Challan #", "value": "#############" },
                              "title": "45. Lane change Lane change",
                              "subTitle": "Issued on 27 Oct, 2024",
                              "description": "80, Neelam Bata Rd, Faridabad",
                              "amount": 1500
                            }
                          ]
                        }
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = EVehicleRtoApiClient.parseVehicleInfoGuestChallanJson(sampleJson, "HR38AD6441")
        assertTrue(parsed.isProcessed)
        assertFalse(parsed.isProcessing)
        assertEquals(1, parsed.paidTabCount)
        assertEquals(2, parsed.challans.size)

        val online = parsed.challans[0]
        assertEquals("68. W/o reflex reflectors", online.offence)
        assertEquals("21 Mar, 2026", online.challanDate)
        assertEquals(500, online.fineAmountInr)
        assertEquals("Pending (Online)", online.status)
        assertFalse("Must replace masked ### with readable ref", online.challanNumber.contains("#"))

        val court = parsed.challans[1]
        assertEquals("45. Lane change", court.offence)
        assertEquals(1500, court.fineAmountInr)
        assertEquals("Pending (Court)", court.status)
        assertTrue(court.courtName.contains("Court", ignoreCase = true))
    }

    @Test
    fun parseVehicleInfoGuestChallanJson_recognizesExplicitZeroPendingState() {
        val zeroJson = """
            {
              "meta": { "processingStatus": "processed", "regNumber": "HR 30 Z 9999" },
              "data": [
                { "type": "TITLE_HEADER", "key": "TitleHeader", "data": { "tabs": [ { "text": "Pending", "sectionKey": "pending" } ] } },
                { "type": "NO_DATA_FOUND", "sectionKey": "pending", "data": { "item": { "title": { "text": "No pending challans found" } } } }
              ]
            }
        """.trimIndent()

        val parsed = EVehicleRtoApiClient.parseVehicleInfoGuestChallanJson(zeroJson, "HR30Z9999")
        assertTrue(parsed.isProcessed)
        assertTrue(parsed.challans.isEmpty())
        assertEquals(0, parsed.paidTabCount)
    }

    @Test
    fun parseGoodReturnsFuelTitle_extractsPriceAndDate() {
        val html = "<title>Petrol Price in Palwal Today (9th Dec, 2026) - Rs. 103.02/L | Goodreturns</title>"
        val parsed = EVehicleRtoApiClient.parseGoodReturnsFuelTitle(html)
        assertNotNull(parsed)
        assertEquals(103.02, parsed!!.first, 0.001)
        assertEquals("9th Dec, 2026", parsed.second)
    }

    // =========================================================================
    // 2. ANTI-DUMMY & OFFICIAL PORTAL URL INTEGRITY REGRESSION TESTS
    // =========================================================================

    @Test
    fun officialPortalUrls_haveNoBroken404SarathiEndpoint() {
        assertFalse(
            "Sarathi DL URL must not use dead 404 parivahan.gov.in/rcdlstatus endpoint",
            VehiclePortalKind.SARATHI_DL.url.contains("rcdlstatus")
        )
        assertTrue(
            "Sarathi DL URL must point to live sarathi.parivahan.gov.in",
            VehiclePortalKind.SARATHI_DL.url.contains("sarathi.parivahan.gov.in")
        )
        assertTrue(
            "FASTag URL must point to live ihmcl.co.in",
            VehiclePortalKind.FASTAG_NHAI.url.contains("ihmcl.co.in")
        )
    }

    @Test
    fun nativeVehicleLiveSheets_hasZeroHardcodedDummyFuelOrManualFakeForms() {
        val candidates = listOf(
            File("src/main/java/com/example/ui/screens/NativeVehicleLiveSheets.kt"),
            File("app/src/main/java/com/example/ui/screens/NativeVehicleLiveSheets.kt")
        )
        val file = candidates.firstOrNull { it.exists() }
        assertNotNull("NativeVehicleLiveSheets.kt must exist", file)
        val text = file!!.readText()
        assertFalse("Dummy INDIA_CITY_FUEL_RATES must be deleted", text.contains("INDIA_CITY_FUEL_RATES"))
        assertFalse("Manual fake challan form must be deleted", text.contains("Record Challan Notice Manually"))
        assertFalse("Manual fake DL form must be deleted", text.contains("Save Driving Licence in Vault Manually"))
    }

    // =========================================================================
    // 3. LIVE ONLINE RTO & FUEL VERIFICATION (RUNS BEFORE APK BUILD!)
    // =========================================================================

    @Test
    fun liveOnlineProbe_HR38AD6441_HR30G2624_andRealRtoAndLivePalwalFuel() = runBlocking {
        // 1) User's live test vehicle HR38AD6441 (must return real RC + all 4 pending challans totaling ₹4,000!)
        val hr38ad6441 = EVehicleRtoApiClient.fetchUnifiedVehicleDossier("HR 38 AD 6441")
        val hr38Pending = hr38ad6441.challans.filter { it.isPending }
        val hr38Fine = hr38Pending.sumOf { it.fineAmountInr }
        println(
            "[LIVE TEST HR38AD6441] isHit=${hr38ad6441.isHit}, rc=${hr38ad6441.rc?.makerModel}, " +
                "challansVerified=${hr38ad6441.challansVerified}, pending=${hr38Pending.size}, " +
                "totalFine=₹$hr38Fine, paidHint=${hr38ad6441.paidChallanCountHint}, status=${hr38ad6441.statusMessage}"
        )
        hr38ad6441.challans.forEach { c ->
            println("  -> ${c.challanNumber} | ${c.challanDate} | ₹${c.fineAmountInr} | ${c.status} | ${c.offence} | ${c.place}")
        }
        assertTrue("HR38AD6441 must be a live RTO hit", hr38ad6441.isHit)
        assertNotNull("HR38AD6441 must return live RC details", hr38ad6441.rc)
        assertTrue("HR38AD6441 challans must be verified", hr38ad6441.challansVerified)
        assertTrue("HR38AD6441 must return at least 4 live pending challans", hr38Pending.size >= 4)
        assertTrue("HR38AD6441 total pending fine must be >= ₹4,000", hr38Fine >= 4000)
        assertTrue("HR38AD6441 challan refs must never contain raw ### masks", hr38ad6441.challans.none { it.challanNumber.contains("###") })

        // 2) Live online verification for HR30G2624 (Palwal bike — must fetch real live pending physical court challan!)
        val decoded = VehicleReferenceCatalog.decodeIndianPlate("HR30G2624")
        assertTrue("HR30G2624 must decode as valid Indian plate", decoded.isValid)
        assertEquals("HR30", decoded.rtoCode)
        assertTrue("HR30 must map to Palwal, Haryana", decoded.rtoOfficeName.contains("Palwal", ignoreCase = true))

        val hr30g2624 = EVehicleRtoApiClient.fetchUnifiedVehicleDossier("HR30G2624")
        println(
            "[LIVE TEST HR30G2624] isHit=${hr30g2624.isHit}, challansVerified=${hr30g2624.challansVerified}, " +
                "challans=${hr30g2624.challans.size}, status=${hr30g2624.statusMessage}"
        )
        assertTrue("HR30G2624 must return live RTO challan hit", hr30g2624.isHit && hr30g2624.challansVerified)
        assertTrue("HR30G2624 must return its live pending challan", hr30g2624.challans.isNotEmpty())

        // 3) Live online verification on full RC+Insurance+Challan record (DL8CAF5030)
        val dl8caf5030 = EVehicleRtoApiClient.fetchUnifiedVehicleDossier("DL8CAF5030")
        println(
            "[LIVE TEST DL8CAF5030] isHit=${dl8caf5030.isHit}, model=${dl8caf5030.rc?.makerModel}, " +
                "insurer=${dl8caf5030.rc?.insuranceCompany}, insValid=${dl8caf5030.rc?.insuranceValidUpto}, " +
                "challans=${dl8caf5030.challans.size}"
        )
        assertTrue("Live RTO API must return verified RC + Insurance + Challans for DL8CAF5030", dl8caf5030.isHit)
        assertNotNull("DL8CAF5030 must return live RC", dl8caf5030.rc)
        assertTrue("DL8CAF5030 must return live insurance expiry", dl8caf5030.rc!!.insuranceValidUpto.isNotBlank())
        assertTrue("DL8CAF5030 must return live verified challans", dl8caf5030.challansVerified && dl8caf5030.challans.isNotEmpty())

        // 4) Live daily Indian fuel prices for Palwal (HR30) + all India
        val fuel = EVehicleRtoApiClient.fetchLiveFuelRates("Palwal")
        val palwalRate = fuel.rates.firstOrNull { it.city.equals("Palwal", ignoreCase = true) }
        println(
            "[LIVE TEST FUEL PALWAL] ok=${fuel.ok}, cities=${fuel.rates.size}, asOf=${fuel.asOfLabel}, " +
                "palwalPetrol=${palwalRate?.petrolInr}, palwalDiesel=${palwalRate?.dieselInr}, source=${fuel.sourceLabel}"
        )
        assertTrue("Live fuel fetch must succeed", fuel.ok)
        assertNotNull("Palwal live fuel rate must be present", palwalRate)
        assertTrue("Palwal live petrol rate must be > ₹80/L", (palwalRate!!.petrolInr ?: 0.0) > 80.0)
        assertTrue("Palwal live diesel rate must be > ₹70/L", (palwalRate.dieselInr ?: 0.0) > 70.0)
    }
}
