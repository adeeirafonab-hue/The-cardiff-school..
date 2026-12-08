package com.example.data.model

import com.example.R

data class CampusPhoto(
    val id: String,
    val title: String,
    val subtitle: String,
    val drawableRes: Int
)

object SchoolConstants {
    const val SCHOOL_ID = "cardiff_charar_2017"
    const val SCHOOL_NAME = "The Cardiff School"
    const val SCHOOL_LOCATION = "Gulshan Abad, Charar-i-Sharief, Budgam, J&K (191112)"
    const val ESTABLISHED_YEAR = "Established 2017"
    const val OFFICIAL_EMAIL = "admin@thecardiffschool.com"
    const val PHONE_LANDLINE = "01951-253011"
    const val PHONE_MOBILE = "+91-9419025642"
    const val CORE_MISSION =
        "A values-led co-educational institution in the Valley dedicated to nurturing students into confident, capable, and compassionate learners through modern teaching pedagogy and holistic development."
    const val PLATO_QUOTE =
        "“Do not train a child to learn by force or harshness, but direct them to it by what amuses their minds, so that you may be better able to discover with accuracy the peculiar bent of the genius of each.”"
    const val PLATO_ATTRIBUTION = "Guiding Vision — Plato"

    const val PRINCIPAL_NAME = "Dr. Owais Mattoo (MBA, UK)"
    const val PRINCIPAL_ROLE = "Founder, Director & Principal"
    const val PRINCIPAL_BIO =
        "The Cardiff School is the vision and outcome of the extensive educational research and global exposure of its Founder and Director, Dr. Owais Mattoo (MBA, UK). During his higher studies in the United Kingdom and academic travels across more than 15 countries—including the USA, England, Spain, Netherlands, UAE, Oman, Qatar, Ireland, Jordan, Wales, and Turkey—he studied international schooling frameworks to establish a world-class, values-driven learning environment in Charar-i-Sharief in 2017."
    val RESEARCH_COUNTRIES = listOf(
        "United Kingdom", "USA", "England", "Spain", "Netherlands",
        "UAE", "Oman", "Qatar", "Ireland", "Jordan", "Wales", "Turkey"
    )

    const val DEVELOPERS_NAMES = "Mohammad Mannan Mir & Tahira Firdous"
    const val DEVELOPERS_BIO =
        "This complete digital ecosystem for The Cardiff School was conceptualized and built by Mohammad Mannan Mir (Son of Abdul Majid Mir), an alumnus who studied at The Cardiff School up to Class 5, alongside his friend and co-creator Tahira Firdous. Although Mohammad Mannan Mir left the school after 5th grade, his deep fondness for his childhood alma mater, teachers, and school friends inspired him and Tahira Firdous to create this A-to-Z platform as a heartfelt tribute to The Cardiff School community."

    // Stealth Principal Super-Admin Access
    const val DEFAULT_ADMIN_EMAIL = "admin@thecardiffschool.com"
    const val DEVELOPER_ADMIN_EMAIL = "adeeirafonab@gmail.com"
    const val PRINCIPAL_SECURITY_PIN = "201701" // 6-digit Security PIN (Est. 2017)

    // In-App Live Update & GitHub Releases Version Tracking
    val APP_VERSION: String get() = com.example.BuildConfig.VERSION_NAME
    val CURRENT_APP_VERSION_CODE: Long get() = com.example.BuildConfig.VERSION_CODE.toLong()
    val CURRENT_APP_VERSION_NAME: String get() = com.example.BuildConfig.VERSION_NAME

    // Smart Fee Alert Threshold (INR)
    const val FEE_ALERT_THRESHOLD_INR = 3000L

    val CAMPUS_GALLERY = listOf(
        CampusPhoto(
            id = "main_campus",
            title = "Main Campus & Transport",
            subtitle = "School building front facade & dedicated yellow school transport at Gulshan Abad",
            drawableRes = R.drawable.campus_main_transport
        ),
        CampusPhoto(
            id = "academic_block",
            title = "Academic Block",
            subtitle = "Multi-storey bright classrooms and ventilated academic wing",
            drawableRes = R.drawable.campus_academic_block
        ),
        CampusPhoto(
            id = "entrance_courtyard",
            title = "Campus Entrance & Courtyard",
            subtitle = "Welcoming courtyard murals and student drop-off bay",
            drawableRes = R.drawable.campus_entrance_courtyard
        ),
        CampusPhoto(
            id = "valley_panorama",
            title = "Valley Campus Panorama",
            subtitle = "Scenic Charar-i-Sharief valley setting & heritage campus gate",
            drawableRes = R.drawable.campus_valley_panorama
        )
    )

    val SCHOOL_CLASSES = listOf(
        "Nursery", "LKG", "UKG", "Class 1", "Class 2", "Class 3",
        "Class 4", "Class 5", "Class 6", "Class 7", "Class 8", "Class 9", "Class 10"
    )
}
