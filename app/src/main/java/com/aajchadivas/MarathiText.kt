package com.aajchadivas

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** All Marathi wording, both spoken and shown. No Android dependencies, so it is unit tested. */
object MarathiText {
    private val WEEKDAYS =
        listOf("सोमवार", "मंगळवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार", "रविवार")
    private val MONTHS = listOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर",
    )
    private val LUNAR_MONTHS = listOf(
        "चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ", "श्रावण", "भाद्रपद",
        "आश्विन", "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन",
    )
    private val TITHIS = listOf(
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पंचमी", "षष्ठी", "सप्तमी",
        "अष्टमी", "नवमी", "दशमी", "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी",
    )

    // Spelled out so every speech engine reads dates in Marathi.
    private val NUMBERS = listOf(
        "एक", "दोन", "तीन", "चार", "पाच", "सहा", "सात", "आठ", "नऊ", "दहा", "अकरा",
        "बारा", "तेरा", "चौदा", "पंधरा", "सोळा", "सतरा", "अठरा", "एकोणीस", "वीस", "एकवीस",
        "बावीस", "तेवीस", "चोवीस", "पंचवीस", "सव्वीस", "सत्तावीस", "अठ्ठावीस", "एकोणतीस",
        "तीस", "एकतीस",
    )

    fun digits(value: Any) =
        value.toString().map { if (it in '0'..'9') '०' + (it - '0') else it }.joinToString("")

    fun weekday(d: LocalDate) = WEEKDAYS[d.dayOfWeek.value - 1]
    fun month(d: LocalDate) = MONTHS[d.monthValue - 1]
    fun shownDate(d: LocalDate) = "${weekday(d)}, ${digits(d.dayOfMonth)} ${month(d)}"
    private fun spokenDate(d: LocalDate) =
        "${weekday(d)}, ${NUMBERS[d.dayOfMonth - 1]} ${month(d)}"

    fun lunarMonth(i: DayInfo) = (if (i.adhik) "अधिक " else "") + LUNAR_MONTHS[i.month]
    fun paksha(i: DayInfo) = if (i.tithi < 15) "शुक्ल पक्ष" else "कृष्ण पक्ष"
    fun tithi(i: DayInfo) = when (i.tithi) {
        14 -> "पौर्णिमा"
        29 -> "अमावास्या"
        else -> TITHIS[i.tithi % 15]
    }

    private fun partOfDay(t: LocalTime) = when (t.hour) {
        in 4..11 -> "सकाळी"
        in 12..15 -> "दुपारी"
        in 16..19 -> "संध्याकाळी"
        else -> "रात्री"
    }

    fun shownTime(t: LocalTime): String {
        val hour = (t.hour + 11) % 12 + 1
        return "${partOfDay(t)} ${digits(hour)}:${digits("%02d".format(t.minute))}"
    }

    /** The tithi changes part-way through the day, so say when. */
    fun tithiUntil(date: LocalDate, end: LocalDateTime): String {
        val day = when {
            end.toLocalDate() == date -> "आज"
            end.toLocalDate() == date.plusDays(1) -> "उद्या"
            else -> shownDate(end.toLocalDate())
        }
        return "$day ${shownTime(end.toLocalTime())} पर्यंत"
    }

    fun greeting(hour: Int) = when (hour) {
        in 4..11 -> "शुभ सकाळ"
        in 12..15 -> "शुभ दुपार"
        else -> "शुभ संध्याकाळ"
    }

    private fun joined(names: List<String>) = names.joinToString(" आणि ")

    /** One sentence for tomorrow, honouring the reminder settings, or null if there is nothing to say. */
    fun reminder(day: CalendarDay, ekadashi: Boolean, festivals: Boolean): String? {
        val names = listOfNotNull(day.tomorrowEkadashi.takeIf { ekadashi }) +
            if (festivals) day.tomorrowFestivals else emptyList()
        return if (names.isEmpty()) null else "उद्या ${joined(names)} आहे."
    }

    /** What is spoken: greeting, weekday and date, then today's festival or Ekadashi if there is one. */
    fun announcement(day: CalendarDay, hour: Int): List<String> = buildList {
        add("${greeting(hour)}!")
        add("आज ${spokenDate(day.date)} आहे.")
        val today = listOfNotNull(day.ekadashi) + day.festivals
        if (today.isNotEmpty()) add("आज ${joined(today)} आहे.")
    }
}
