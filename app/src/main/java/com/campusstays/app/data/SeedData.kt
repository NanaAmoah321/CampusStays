package com.campusstays.app.data

import com.campusstays.app.R

/**
 * List of supported tertiary institutions and university campuses in Ghana.
 * Used across the app for campus filtering, profile setup, and listing creation.
 */
val UNIVERSITIES = listOf(
    "University of Ghana (Legon)",
    "KNUST (Kumasi)",
    "Academic City University",
    "University of Cape Coast (UCC)",
    "Ashesi University (Berekuso)",
    "UPSA (Accra)",
    "Medical School Campus (Korle Bu)",
)

/**
 * Pre-populated seed accommodations stored in the local Room SQLite database
 * on initial launch so the application has immediate, real-world data to display.
 */
object SeedData {
    val accommodations = listOf(
        // ==========================================
        // Real Hostels for University of Ghana (Legon)
        // ==========================================
        Accommodation(
            name = "Pentagon Hostels (Block A & B)", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Pentagon Link Road, Legon",
            walkMinutes = 5, pricePerYear = 4800, occupancy = "4 in a room",
            description = "The premier student hostel complex at Legon. Features 4-in-a-room and 2-in-a-room setups, high-speed Wi-Fi, study lounges, 24/7 security, and standby generator backup.",
            rating = 4.7, reviewCount = 42,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true,
            caretakerName = "Mr. Ato Owusu", caretakerPhone = "024 123 4567",
            isFeatured = true, isSaved = true, imageColor = 0xFFA67C5B,
            imageRes = R.drawable.pentagon_hostels,
        ),
        Accommodation(
            name = "TF Hostel (Jubilee Hall Annex)", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Pentagon Road, Legon Campus",
            walkMinutes = 7, pricePerYear = 5200, occupancy = "2 in a room",
            description = "Popular student residence close to the lecture halls. Fully furnished 2-person executive rooms with private study desks and shared floor kitchens.",
            rating = 4.6, reviewCount = 31,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true,
            caretakerName = "Mrs. Efua Mensah", caretakerPhone = "024 234 5678",
            isFeatured = true, isSaved = true, imageColor = 0xFFB0806A,
            imageRes = R.drawable.tf_hostel,
        ),
        Accommodation(
            name = "Evandy Hostel Legon", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Pentagon Link Road, Legon",
            walkMinutes = 6, pricePerYear = 5800, occupancy = "2 in a room, own bath",
            description = "Self-contained two-person student rooms with private bathroom, air conditioning options, standby generator and water reservoir storage.",
            rating = 4.8, reviewCount = 27,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasOwnBathroom = true, isFurnished = true,
            caretakerName = "Mr. Kwesi Boateng", caretakerPhone = "024 345 6789",
            imageColor = 0xFF5E7A94,
            imageRes = R.drawable.evandy_hostels_legon,
        ),
        Accommodation(
            name = "Bani Hall Hostel", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Legon Bypass Road",
            walkMinutes = 8, pricePerYear = 4500, occupancy = "3 in a room",
            description = "Quiet and serene student accommodation located along Legon Bypass. Features reading rooms, laundry area, and 24-hour security guards.",
            rating = 4.4, reviewCount = 19,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, isFurnished = true,
            caretakerName = "Madam Akosua Asante", caretakerPhone = "024 456 7890",
            isSaved = true, imageColor = 0xFF8C6B4F,
            imageRes = R.drawable.bani_hall_hostel,
        ),
        Accommodation(
            name = "Empire Hostel", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Pentagon Link Road, Legon",
            walkMinutes = 5, pricePerYear = 5500, occupancy = "2 in a room",
            description = "Modern student hostel located close to Pentagon. Features spacious 2-person and 4-person rooms, high-speed Wi-Fi, study room, 24/7 security, and standby generator backup.",
            rating = 4.8, reviewCount = 26,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Yaw Darko", caretakerPhone = "024 567 8901",
            isFeatured = true, imageColor = 0xFF9A7357,
        ),

        // ==========================================
        // Real Hostels for KNUST (Kumasi)
        // ==========================================
        Accommodation(
            name = "Gaza Hostel (Ayeduase)", type = "Hostel",
            campus = "KNUST (Kumasi)", location = "Ayeduase Gate Road, Kumasi",
            walkMinutes = 5, pricePerYear = 4800, occupancy = "2 in a room",
            description = "Renowned student hostel right near the Ayeduase campus gate. Features high-speed Wi-Fi, study halls, solar backup lighting and water storage tanks.",
            rating = 4.7, reviewCount = 38,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            caretakerName = "Mr. Kwame Osei", caretakerPhone = "024 789 0123",
            isFeatured = true, imageColor = 0xFFB59372,
            imageRes = R.drawable.gaza_hostel,
        ),
        Accommodation(
            name = "Evandy Hostel KNUST", type = "Hostel",
            campus = "KNUST (Kumasi)", location = "Ayeduase New Site, Kumasi",
            walkMinutes = 6, pricePerYear = 5400, occupancy = "2 in a room, own bath",
            description = "Modern student residence offering self-contained rooms, 24-hour security personnel, shared floor kitchens and standby generator.",
            rating = 4.8, reviewCount = 29,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasOwnBathroom = true, hasKitchen = true,
            caretakerName = "Mr. Yaw Appiah", caretakerPhone = "024 890 1234",
            imageColor = 0xFF8A6E62,
            imageRes = R.drawable.evandy_hostel_knust,
        ),
        Accommodation(
            name = "Standard Hostel Kotei", type = "Hostel",
            campus = "KNUST (Kumasi)", location = "Kotei Road, Kumasi",
            walkMinutes = 9, pricePerYear = 4200, occupancy = "3 in a room",
            description = "Affordable student hostel situated in Kotei. Features spacious rooms, outdoor study pavilions, and automated water pumps.",
            rating = 4.4, reviewCount = 22,
            hasWifi = true, hasWater = true, hasSecurity = true, isFurnished = true,
            caretakerName = "Mr. Kojo Mensah", caretakerPhone = "024 999 8877",
            imageColor = 0xFF6F7F8F,
            imageRes = R.drawable.standard_hostel_kotei,
        ),

        // ==========================================
        // Real Hostels for Academic City University
        // ==========================================
        Accommodation(
            name = "Academic City Students Hostel", type = "Hostel",
            campus = "Academic City University", location = "Haatso-Atomic Road, Accra",
            walkMinutes = 4, pricePerYear = 6200, occupancy = "2 in a room",
            description = "Official on-campus style student residence designed for engineering, tech, and business students. High-speed fiber internet, air conditioning, study lounge and 24/7 security.",
            rating = 4.8, reviewCount = 24,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Ibrahim", caretakerPhone = "024 555 1234",
            isFeatured = true, isSaved = true, imageColor = 0xFF5E7A94,
        ),
        Accommodation(
            name = "BB Hostels", type = "Hostel",
            campus = "Academic City University", location = "Cosway Street, Haatso",
            walkMinutes = 5, pricePerYear = 8800, occupancy = "2 in a room, own bath",
            description = "Fully furnished modern hostel with shared floor kitchen, private bathroom, high-speed Wi-Fi and standby generator backup.",
            rating = 4.7, reviewCount = 18,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            hasOwnBathroom = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Akwasi", caretakerPhone = "024 555 5678",
            imageColor = 0xFF9C8470,
            imageRes = R.drawable.bb_hostel,
        ),
        Accommodation(
            name = "360 Hostel", type = "Hostel",
            campus = "Academic City University", location = "Agbogba-Haatso Road, Accra",
            walkMinutes = 6, pricePerYear = 7500, occupancy = "2 in a room",
            description = "Popular student hostel near Academic City University. Offers spacious self-contained 2-person rooms, high-speed fiber Wi-Fi, 24/7 security guard, and standby generator backup.",
            rating = 4.8, reviewCount = 21,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            hasOwnBathroom = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Mensah", caretakerPhone = "024 360 1234",
            isFeatured = true, imageColor = 0xFF5E7A94,
        ),


        // ==========================================
        // Real Hostels for University of Cape Coast (UCC)
        // ==========================================
        Accommodation(
            name = "SSNIT Superannuation Hostel", type = "Hostel",
            campus = "University of Cape Coast (UCC)", location = "UCC Science Campus, Cape Coast",
            walkMinutes = 4, pricePerYear = 4200, occupancy = "2 in a room",
            description = "Major student hostel complex near the UCC Science campus. Features ocean views, high-speed Wi-Fi, study halls, and 24/7 security.",
            rating = 4.6, reviewCount = 28,
            hasWifi = true, hasWater = true, hasSecurity = true, isFurnished = true,
            caretakerName = "Madam Esi Quaye", caretakerPhone = "024 901 2345",
            isFeatured = true, imageColor = 0xFF6F7F8F,
        ),
        Accommodation(
            name = "Valco Hall Annex Hostel", type = "Hostel",
            campus = "University of Cape Coast (UCC)", location = "UCC Main Campus, Cape Coast",
            walkMinutes = 6, pricePerYear = 3800, occupancy = "3 in a room",
            description = "Well-known student residence close to central lecture halls and library. Shared kitchen facilities, reliable water supply, and study room.",
            rating = 4.4, reviewCount = 20,
            hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true,
            caretakerName = "Mr. Kofi Baidoo", caretakerPhone = "024 333 4455",
            imageColor = 0xFF8A6E62,
            imageRes = R.drawable.valco_hall_hostel,
        ),


        // ==========================================
        // Real Hostels for Ashesi University (Berekuso)
        // ==========================================
        Accommodation(
            name = "Ashesi On-Campus Residence", type = "Hostel",
            campus = "Ashesi University (Berekuso)", location = "Berekuso Hill Road",
            walkMinutes = 3, pricePerYear = 11000, occupancy = "2 in a room",
            description = "Official student residence on the Berekuso hilltop. Premium furnished rooms, ultra-fast fiber Wi-Fi, 24/7 solar backup power, and laundry service.",
            rating = 4.9, reviewCount = 35,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasOwnBathroom = true, isFurnished = true,
            caretakerName = "Mr. Kojo Baah", caretakerPhone = "024 012 3456",
            isFeatured = true, imageColor = 0xFF9C8470,
            imageRes = R.drawable.ashesi_residence,
        ),
        Accommodation(
            name = "Dufie Hostel Berekuso", type = "Hostel",
            campus = "Ashesi University (Berekuso)", location = "Berekuso Town Road",
            walkMinutes = 7, pricePerYear = 8500, occupancy = "Single room, own bath",
            description = "Peaceful student accommodation in Berekuso town. Private bathroom, dedicated study desk, backup power generator and quiet environment.",
            rating = 4.7, reviewCount = 18,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasOwnBathroom = true, isFurnished = true,
            caretakerName = "Mrs. Abigail Ofori", caretakerPhone = "024 777 6655",
            imageColor = 0xFF7D8C6A,
            imageRes = R.drawable.dufie_hostel,
        ),

        // ==========================================
        // Real Hostels for UPSA (Accra)
        // ==========================================
        Accommodation(
            name = "UPSA Hostel Complex", type = "Hostel",
            campus = "UPSA (Accra)", location = "UPSA Main Gate Road, Madina",
            walkMinutes = 3, pricePerYear = 5500, occupancy = "2 in a room",
            description = "Modern multi-story student hostel right by the UPSA main gate. Air conditioning, high-speed internet, elevator access, and 24/7 security.",
            rating = 4.8, reviewCount = 32,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasOwnBathroom = true, isFurnished = true,
            caretakerName = "Mr. Emmanuel Mensah", caretakerPhone = "024 888 1122",
            isFeatured = true, imageColor = 0xFF5E7A94,
            imageRes = R.drawable.upsa_hostel,
        ),

        // ==========================================
        // Real Hostels for Medical School (Korle Bu)
        // ==========================================
        Accommodation(
            name = "Korle Bu Medical Student Hostel", type = "Hostel",
            campus = "Medical School Campus (Korle Bu)", location = "Korle Bu Teaching Hospital Road",
            walkMinutes = 4, pricePerYear = 6000, occupancy = "Single room",
            description = "Quiet single rooms tailored for medical students and clinical interns. 24-hour electricity backup, study hall, and proximity to hospital wards.",
            rating = 4.7, reviewCount = 25,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, isFurnished = true,
            caretakerName = "Dr. Samuel Addo", caretakerPhone = "024 444 3322",
            isFeatured = true, imageColor = 0xFF8A6E62,
            imageRes = R.drawable.korle_bu_hostel,
        ),
    )

    /**
     * Pre-populated seed reviews for initial accommodations.
     * Provides realistic customer feedback out-of-the-box on first startup.
     */
    val reviews = listOf(
        Review(
            accommodationId = 1,
            studentName = "Kwame Mensah",
            rating = 5.0,
            comment = "Pentagon Hostels is hands down the best place at Legon! Super close to lectures and the Wi-Fi is great.",
            createdAt = System.currentTimeMillis() - 86400000L * 3,
        ),
        Review(
            accommodationId = 1,
            studentName = "Abena Osei",
            rating = 4.5,
            comment = "Very clean compound and polite caretaker. Backup generator came in handy during recent power outages.",
            createdAt = System.currentTimeMillis() - 86400000L * 10,
        ),
        Review(
            accommodationId = 6,
            studentName = "Kofi Annan",
            rating = 5.0,
            comment = "Gaza Hostel at KNUST is amazing! Walking to Ayeduase gate takes less than 5 minutes.",
            createdAt = System.currentTimeMillis() - 86400000L * 5,
        ),
        Review(
            accommodationId = 8,
            studentName = "Ama Serwaa",
            rating = 5.0,
            comment = "Academic City Students Hostel has top-tier internet speed and great air conditioning for engineering projects.",
            createdAt = System.currentTimeMillis() - 86400000L * 7,
        ),
    )
}
