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
    fun liveOnlineProbe_HR30G2624_andRealRtoAndLivePalwalFuel() = runBlocking {
        // 1) Decode HR30G2624 RTO office
        val decoded = VehicleReferenceCatalog.decodeIndianPlate("HR30G2624")
        assertTrue("HR30G2624 must decode as valid Indian plate", decoded.isValid)
        assertEquals("HR30", decoded.rtoCode)
        assertTrue("HR30 must map to Palwal, Haryana", decoded.rtoOfficeName.contains("Palwal", ignoreCase = true))

        // 2) Live online Tier-1 probe specifically for HR30G2624
        val hr30g2624 = EVehicleRtoApiClient.fetchUnifiedVehicleDossier("HR30G2624")
        println(
            "[LIVE TEST HR30G2624] isHit=${hr30g2624.isHit}, needsOfficialPortalCaptcha=${hr30g2624.needsOfficialPortalCaptcha}, " +
                "rc=${hr30g2624.rc?.makerModel}, insurance=${hr30g2624.rc?.insuranceValidUpto}, " +
                "challans=${hr30g2624.challans.size}, status=${hr30g2624.statusMessage}"
        )
        // Must NEVER fabricate dummy data: either a genuine RTO hit OR clean fallback to official MoRTH/Virtual Court CAPTCHA!
        assertTrue(
            "HR30G2624 must either return live RTO data or request direct official MoRTH/Virtual Court CAPTCHA",
            hr30g2624.isHit || hr30g2624.needsOfficialPortalCaptcha
        )
        if (!hr30g2624.isHit) {
            assertTrue("No dummy challans on miss", hr30g2624.challans.isEmpty())
            assertTrue("No dummy RC on miss", hr30g2624.rc == null)
        }

        // 3) Live online verification on Palwal HR30 bike (HR30S1234) & full RC+Insurance+Challan record (DL8CAF5030)
        val hr30s1234 = EVehicleRtoApiClient.fetchUnifiedVehicleDossier("HR30S1234")
        println(
            "[LIVE TEST HR30S1234] isHit=${hr30s1234.isHit}, model=${hr30s1234.rc?.makerModel}, " +
                "rto=${hr30s1234.rc?.rtoOffice}, fuel=${hr30s1234.rc?.fuelType}"
        )
        assertTrue("Live RTO API must return verified Palwal record for HR30S1234", hr30s1234.isHit && hr30s1234.rc != null)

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
