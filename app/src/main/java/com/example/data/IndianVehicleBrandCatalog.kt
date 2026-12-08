package com.example.data

data class IndianVehicleBrandEntry(
    val brand: String,
    val badgeCode: String,
    val vehicleTypes: Set<VehicleType>,
    val models: List<String>
)

data class DrivingSchoolChecklistItem(
    val title: String,
    val detail: String,
    val formCode: String
)

object IndianVehicleBrandCatalog {

    val brands: List<IndianVehicleBrandEntry> = listOf(
        IndianVehicleBrandEntry(
            brand = "Maruti Suzuki",
            badgeCode = "MS",
            vehicleTypes = setOf(VehicleType.CAR, VehicleType.COMMERCIAL),
            models = listOf("Swift", "Baleno", "Wagon R", "Alto K10", "Dzire", "Brezza", "Ertiga", "Fronx", "Grand Vitara", "Jimny", "Celerio", "Ignis", "Eeco", "XL6", "Ciaz")
        ),
        IndianVehicleBrandEntry(
            brand = "Hyundai",
            badgeCode = "HY",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("Creta", "Venue", "i20", "Grand i10 Nios", "Exter", "Verna", "Aura", "Alcazar", "Tucson", "Ioniq 5")
        ),
        IndianVehicleBrandEntry(
            brand = "Tata Motors",
            badgeCode = "TA",
            vehicleTypes = setOf(VehicleType.CAR, VehicleType.COMMERCIAL),
            models = listOf("Nexon", "Punch", "Tiago", "Altroz", "Harrier", "Safari", "Tigor", "Curvv", "Nexon EV", "Punch EV", "Tiago EV", "Ace Gold", "Intra V30")
        ),
        IndianVehicleBrandEntry(
            brand = "Mahindra",
            badgeCode = "MH",
            vehicleTypes = setOf(VehicleType.CAR, VehicleType.COMMERCIAL),
            models = listOf("Scorpio-N", "Scorpio Classic", "XUV700", "XUV 3XO", "Thar", "Thar Roxx", "Bolero", "Bolero Neo", "XUV400 EV", "BE 6", "XEV 9e")
        ),
        IndianVehicleBrandEntry(
            brand = "Toyota",
            badgeCode = "TY",
            vehicleTypes = setOf(VehicleType.CAR, VehicleType.COMMERCIAL),
            models = listOf("Innova Crysta", "Innova Hycross", "Fortuner", "Urban Cruiser Hyryder", "Glanza", "Taisor", "Rumion", "Hilux", "Camry")
        ),
        IndianVehicleBrandEntry(
            brand = "Honda",
            badgeCode = "HD",
            vehicleTypes = setOf(VehicleType.CAR, VehicleType.BIKE, VehicleType.SCOOTER),
            models = listOf("Activa 6G", "Activa 125", "Dio", "SP 125", "Shine 125", "Unicorn", "CB350 H'ness", "Hornet 2.0", "City", "Amaze", "Elevate")
        ),
        IndianVehicleBrandEntry(
            brand = "TVS",
            badgeCode = "TVS",
            vehicleTypes = setOf(VehicleType.BIKE, VehicleType.SCOOTER),
            models = listOf("iQube Electric", "iQube SmartXonnect", "Jupiter 110", "Jupiter 125", "NTORQ 125", "Apache RTR 160", "Apache RTR 200", "Raider 125", "Sport", "Radeon", "Ronin", "XL100")
        ),
        IndianVehicleBrandEntry(
            brand = "Hero MotoCorp",
            badgeCode = "HM",
            vehicleTypes = setOf(VehicleType.BIKE, VehicleType.SCOOTER),
            models = listOf("Splendor Plus", "Super Splendor", "HF Deluxe", "Passion Plus", "Glamour", "Xtreme 125R", "Xtreme 160R", "Xpulse 200 4V", "Destini 125", "Pleasure Plus", "Vida V1")
        ),
        IndianVehicleBrandEntry(
            brand = "Bajaj",
            badgeCode = "BJ",
            vehicleTypes = setOf(VehicleType.BIKE, VehicleType.SCOOTER, VehicleType.COMMERCIAL),
            models = listOf("Pulsar 125", "Pulsar 150", "Pulsar N160", "Pulsar NS200", "Platina 100", "CT 110X", "Avenger 160", "Dominar 400", "Chetak Electric", "Freedom 125 CNG", "RE Auto")
        ),
        IndianVehicleBrandEntry(
            brand = "Royal Enfield",
            badgeCode = "RE",
            vehicleTypes = setOf(VehicleType.BIKE),
            models = listOf("Classic 350", "Bullet 350", "Hunter 350", "Meteor 350", "Himalayan 450", "Interceptor 650", "Continental GT 650", "Super Meteor 650", "Guerrilla 450")
        ),
        IndianVehicleBrandEntry(
            brand = "KIA",
            badgeCode = "KIA",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("Seltos", "Sonet", "Carens", "Syros", "Carnival", "EV6")
        ),
        IndianVehicleBrandEntry(
            brand = "Suzuki",
            badgeCode = "SZ",
            vehicleTypes = setOf(VehicleType.BIKE, VehicleType.SCOOTER),
            models = listOf("Access 125", "Burgman Street", "Avenis 125", "Gixxer 155", "Gixxer SF 250", "V-Strom SX")
        ),
        IndianVehicleBrandEntry(
            brand = "Yamaha",
            badgeCode = "YM",
            vehicleTypes = setOf(VehicleType.BIKE, VehicleType.SCOOTER),
            models = listOf("FZ-S FI", "MT-15 V2", "R15 V4", "Fascino 125", "RayZR 125", "Aerox 155")
        ),
        IndianVehicleBrandEntry(
            brand = "Renault",
            badgeCode = "RN",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("Kwid", "Triber", "Kiger")
        ),
        IndianVehicleBrandEntry(
            brand = "MG Motor",
            badgeCode = "MG",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("Hector", "Astor", "Comet EV", "Windsor EV", "ZS EV", "Gloster")
        ),
        IndianVehicleBrandEntry(
            brand = "Skoda",
            badgeCode = "SK",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("Slavia", "Kushaq", "Kylaq", "Kodiaq")
        ),
        IndianVehicleBrandEntry(
            brand = "Volkswagen",
            badgeCode = "VW",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("Virtus", "Taigun", "Tiguan")
        ),
        IndianVehicleBrandEntry(
            brand = "Ather Energy",
            badgeCode = "AE",
            vehicleTypes = setOf(VehicleType.SCOOTER),
            models = listOf("450X", "450S", "450 Apex", "Rizta S", "Rizta Z")
        ),
        IndianVehicleBrandEntry(
            brand = "Ola Electric",
            badgeCode = "OLA",
            vehicleTypes = setOf(VehicleType.SCOOTER, VehicleType.BIKE),
            models = listOf("S1 Pro", "S1 Air", "S1 X", "Roadster X")
        ),
        IndianVehicleBrandEntry(
            brand = "Ashok Leyland",
            badgeCode = "AL",
            vehicleTypes = setOf(VehicleType.COMMERCIAL),
            models = listOf("Dost+", "Bada Dost", "Partner", "Ecomet", "AVTR")
        ),
        IndianVehicleBrandEntry(
            brand = "BMW",
            badgeCode = "BMW",
            vehicleTypes = setOf(VehicleType.CAR, VehicleType.BIKE),
            models = listOf("3 Series", "5 Series", "X1", "X3", "X5", "G 310 R", "G 310 GS")
        ),
        IndianVehicleBrandEntry(
            brand = "Mercedes-Benz",
            badgeCode = "MB",
            vehicleTypes = setOf(VehicleType.CAR),
            models = listOf("A-Class", "C-Class", "E-Class", "GLA", "GLC", "GLE")
        )
    )

    fun filterBrands(query: String, vehicleType: VehicleType? = null): List<IndianVehicleBrandEntry> {
        val q = query.trim().lowercase()
        return brands.filter { entry ->
            val typeOk = vehicleType == null || entry.vehicleTypes.contains(vehicleType)
            val queryOk = q.isBlank() ||
                entry.brand.lowercase().contains(q) ||
                entry.models.any { it.lowercase().contains(q) }
            typeOk && queryOk
        }
    }

    val drivingSchoolChecklist: List<DrivingSchoolChecklistItem> = listOf(
        DrivingSchoolChecklistItem(
            title = "RTO-Accredited Driving Training Centre (ADTC)",
            detail = "Under MoRTH GSR 394(E), Accredited Driving Training Centres provide simulator + track training. Passing the ADTC test exempts applicants from the RTO practical driving test for LMV/2W.",
            formCode = "Rule 31B–31J CMVR"
        ),
        DrivingSchoolChecklistItem(
            title = "Form 5 — Driving Training Certificate",
            detail = "Mandatory for Transport / Commercial driving licence (HMV/LMV-TR) and recommended for LMV freshers. Verify the school holds a valid RTO licence in Form 11.",
            formCode = "CMV Form 5 & 11"
        ),
        DrivingSchoolChecklistItem(
            title = "Learner Licence (LL) Prerequisite",
            detail = "Apply on Sarathi Parivahan (Form 2) with Aadhaar e-KYC (faceless online LL test in most states). Wait 30 days after LL issue before booking permanent DL test (Form 4).",
            formCode = "Sarathi Form 2 & 4"
        ),
        DrivingSchoolChecklistItem(
            title = "Standard Syllabus & Duration",
            detail = "LMV course: minimum 29 hours over 4 weeks (8 hrs theory + 21 hrs practical). Medium/Heavy vehicle: 38 hours over 6 weeks. Always collect fee receipt & Form 14 attendance record.",
            formCode = "MoRTH Syllabus"
        )
    )
}
