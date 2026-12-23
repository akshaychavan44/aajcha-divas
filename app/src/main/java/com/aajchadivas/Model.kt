package com.aajchadivas

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Panchang dates are for Maharashtra, whatever the phone's own time zone is. */
val INDIA: ZoneId = ZoneId.of("Asia/Kolkata")

/** [month] 0 = Chaitra; [tithi] 0..14 Shukla, 15..29 Krishna, as at sunrise. */
data class DayInfo(
    val month: Int,
    val adhik: Boolean,
    val tithi: Int,
    val tithiEnd: LocalDateTime,
)

/** Smarta and Bhagwat observance dates; usually the same day. */
data class Ekadashi(val smarta: LocalDate, val bhagwat: LocalDate, val name: String) {
    val isSplit get() = smarta != bhagwat

    /** Name to use on [date], or null if this Ekadashi is not observed then. */
    fun nameOn(date: LocalDate): String? = when {
        date != smarta && date != bhagwat -> null
        !isSplit -> name
        date == smarta -> "$name, स्मार्त"
        else -> "$name, भागवत"
    }
}

data class CalendarDay(
    val date: LocalDate,
    /** Null when the date is outside the bundled calendar. */
    val info: DayInfo?,
    val festivals: List<String>,
    val ekadashi: String?,
    val tomorrowFestivals: List<String>,
    val tomorrowEkadashi: String?,
    val nextEkadashi: Ekadashi?,
)
