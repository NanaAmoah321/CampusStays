package com.campusstays.app.data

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
 * on initial launch so the application has immediate, realistic data to display.
 */
object SeedData {
    val accommodations = listOf(
        // ==========================================
        // University of Ghana (Legon) Listings
        // ==========================================
        Accommodation(
            name = "Akuafo Heights Hostel", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Pentagon Link Road",
            walkMinutes = 6, pricePerYear = 4800, occupancy = "4 in a room",
            description = "Four-person student rooms with study desks, high-speed Wi-Fi and a shared floor kitchen. Backup power generator and gated compound.",
            rating = 4.7, reviewCount = 28,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true,
            caretakerName = "Mr. Ato Owusu", caretakerPhone = "024 123 4567",
            isFeatured = true, isSaved = true, imageColor = 0xFFA67C5B,
        ),
        Accommodation(
            name = "Palm Court Apartments", type = "Apartment",
            campus = "University of Ghana (Legon)", location = "Atomic Junction",
            walkMinutes = 10, pricePerYear = 9200, occupancy = "2 bedrooms",
            description = "Self-contained two-bedroom apartment with a private kitchen and bathroom. Ideal for sharing with a classmate.",
            rating = 4.8, reviewCount = 19,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            hasOwnBathroom = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mrs. Efua Mensah", caretakerPhone = "024 234 5678",
            isFeatured = true, isSaved = true, imageColor = 0xFFB0806A,
        ),
        Accommodation(
            name = "Sunrise Student Annex", type = "Room",
            campus = "University of Ghana (Legon)", location = "Legon Night Market Road",
            walkMinutes = 4, pricePerYear = 3600, occupancy = "Single room",
            description = "Quiet single rooms close to the night market and shuttle stop. Shared bathroom on each floor with automated water storage.",
            rating = 4.2, reviewCount = 14,
            hasWater = true, hasSecurity = true, isFurnished = true,
            caretakerName = "Mr. Kwesi Boateng", caretakerPhone = "024 345 6789",
            imageColor = 0xFF5E7A94,
        ),
        Accommodation(
            name = "Baobab Executive Lodge", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "Main Gate Road",
            walkMinutes = 2, pricePerYear = 5400, occupancy = "2 in a room",
            description = "Two-person executive rooms right by the campus main gate. Air-conditioned study room, laundry area and 24-hour security.",
            rating = 4.9, reviewCount = 42,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, isFurnished = true,
            caretakerName = "Madam Akosua Asante", caretakerPhone = "024 456 7890",
            isSaved = true, imageColor = 0xFF8C6B4F,
        ),
        Accommodation(
            name = "Harmattan House", type = "Hostel",
            campus = "University of Ghana (Legon)", location = "University Avenue",
            walkMinutes = 8, pricePerYear = 4200, occupancy = "3 in a room",
            description = "Lively student hostel with a common room, television lounge and a grocery shop downstairs.",
            rating = 4.3, reviewCount = 22,
            hasWifi = true, hasWater = true, hasSecurity = true,
            caretakerName = "Mr. Yaw Darko", caretakerPhone = "024 567 8901",
            isFeatured = true, imageColor = 0xFF9A7357,
        ),
        Accommodation(
            name = "Cedar Quiet Rooms", type = "Room",
            campus = "University of Ghana (Legon)", location = "Okai Close, Okponglo",
            walkMinutes = 12, pricePerYear = 3000, occupancy = "Single room",
            description = "Budget-friendly single rooms in a serene family compound. Highly recommended for focused study.",
            rating = 4.1, reviewCount = 9,
            hasWater = true, hasPower = true,
            caretakerName = "Mrs. Abla Tetteh", caretakerPhone = "024 678 9012",
            imageColor = 0xFF7D8C6A,
        ),

        // ==========================================
        // KNUST (Kumasi) Listings
        // ==========================================
        Accommodation(
            name = "Ayeduase Heights Hostel", type = "Hostel",
            campus = "KNUST (Kumasi)", location = "Ayeduase Gate Road",
            walkMinutes = 5, pricePerYear = 4500, occupancy = "2 in a room",
            description = "Spacious student rooms close to the Ayeduase gate. Includes fast Wi-Fi, laundry facilities and backup solar power.",
            rating = 4.6, reviewCount = 35,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            caretakerName = "Mr. Kwame Osei", caretakerPhone = "024 789 0123",
            isFeatured = true, imageColor = 0xFFB59372,
        ),
        Accommodation(
            name = "Kotei Villa Apartments", type = "Apartment",
            campus = "KNUST (Kumasi)", location = "Kotei New Site",
            walkMinutes = 11, pricePerYear = 8000, occupancy = "Studio",
            description = "Modern self-contained studio apartment with private balcony, fitted kitchenette and standby generator.",
            rating = 4.8, reviewCount = 18,
            hasWifi = true, hasWater = true, hasPower = true, hasOwnBathroom = true, hasKitchen = true,
            caretakerName = "Mr. Yaw Appiah", caretakerPhone = "024 890 1234",
            imageColor = 0xFF8A6E62,
        ),

        // ==========================================
        // Academic City University Listings
        // ==========================================
        Accommodation(
            name = "Academic City Students Hostel", type = "Hostel",
            campus = "Academic City University", location = "Academic City Road",
            walkMinutes = 5, pricePerYear = 6200, occupancy = "2 in a room",
            description = "Modern air-conditioned rooms designed for engineering and tech students. High-speed fiber internet, study lounge and 24/7 security.",
            rating = 4.8, reviewCount = 24,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Ibrahim", caretakerPhone = "024 555 1234",
            isFeatured = true, isSaved = true, imageColor = 0xFF5E7A94,
        ),
        Accommodation(
            name = "Haatso Park Studio Suites", type = "Apartment",
            campus = "Academic City University", location = "Agbogba Junction",
            walkMinutes = 8, pricePerYear = 8800, occupancy = "Studio",
            description = "Fully furnished studio apartment with private kitchenette, ensuite bathroom and generator backup.",
            rating = 4.7, reviewCount = 15,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            hasOwnBathroom = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mrs. Sarah Dankwa", caretakerPhone = "024 555 5678",
            imageColor = 0xFF9C8470,
        ),
        Accommodation(
            name = "BB Hostels", type = "Hostel",
            campus = "Academic City University", location = "Cosway Street",
            walkMinutes = 5, pricePerYear = 8800, occupancy = "2 in a room",
            description = "Fully furnished hostel with shared kitchen, private bathroom and standby generator backup.",
            rating = 4.7, reviewCount = 15,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            hasOwnBathroom = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Akwasi", caretakerPhone = "024 555 5678",
            imageColor = 0xFF9C8470,
        ),

        // ==========================================
        // University of Cape Coast (UCC) Listings
        // ==========================================
        Accommodation(
            name = "Science Hill Residence", type = "Hostel",
            campus = "University of Cape Coast (UCC)", location = "Science Gate",
            walkMinutes = 4, pricePerYear = 3800, occupancy = "3 in a room",
            description = "Overlooking the ocean with cool breezes. Built-in study desks, water storage tanks and study hall.",
            rating = 4.5, reviewCount = 16,
            hasWifi = true, hasWater = true, hasSecurity = true,
            caretakerName = "Madam Esi Quaye", caretakerPhone = "024 901 2345",
            imageColor = 0xFF6F7F8F,
        ),

        // ==========================================
        // Ashesi University (Berekuso) Listings
        // ==========================================
        Accommodation(
            name = "Hilltop Scholars Residence", type = "Apartment",
            campus = "Ashesi University (Berekuso)", location = "Berekuso Hill Road",
            walkMinutes = 7, pricePerYear = 10500, occupancy = "2 bedrooms",
            description = "Premium furnished two-bedroom student apartment with high-speed internet, solar backup power and peaceful environment.",
            rating = 4.9, reviewCount = 21,
            hasWifi = true, hasWater = true, hasPower = true, hasSecurity = true,
            hasOwnBathroom = true, hasKitchen = true, isFurnished = true,
            caretakerName = "Mr. Kojo Baah", caretakerPhone = "024 012 3456",
            isFeatured = true, imageColor = 0xFF9C8470,
        ),
    )
    /**
     * MODIFICATION/ADDITION: Pre-populated seed reviews for initial accommodations.
     * Provides realistic customer feedback out-of-the-box on first startup.
     */
    val reviews = listOf(
        Review(
            accommodationId = 1,
            studentName = "Kwame Mensah",
            rating = 5.0,
            comment = "Great location right near the campus main gate! High-speed Wi-Fi is very reliable for online lectures and research.",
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
            accommodationId = 2,
            studentName = "Kofi Annan",
            rating = 5.0,
            comment = "Spacious 2-bedroom apartment. Highly recommended for final year students who want a quiet study space.",
            createdAt = System.currentTimeMillis() - 86400000L * 5,
        ),
        Review(
            accommodationId = 4,
            studentName = "Ama Serwaa",
            rating = 5.0,
            comment = "Executive rooms with excellent air conditioning and 24/7 security. Truly worth every cedi!",
            createdAt = System.currentTimeMillis() - 86400000L * 7,
        ),
    )
}



