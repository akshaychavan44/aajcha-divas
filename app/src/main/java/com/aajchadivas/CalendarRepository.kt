package com.aajchadivas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Reads the calendar bundled in the APK (built by tools/panchang). Fully offline. */
object CalendarRepository {
    private var db: SQLiteDatabase? = null

    @Synchronized
    fun day(context: Context, date: LocalDate): CalendarDay {
        val db = db ?: open(context.applicationContext).also { db = it }
        val tomorrow = date.plusDays(1)
        val around = ekadashis(db, "smarta BETWEEN ? AND ?", date.minusDays(1), tomorrow)
        return CalendarDay(
            date = date,
            info = info(db, date),
            festivals = festivals(db, date),
            ekadashi = around.firstNotNullOfOrNull { it.nameOn(date) },
            tomorrowFestivals = festivals(db, tomorrow),
            tomorrowEkadashi = around.firstNotNullOfOrNull { it.nameOn(tomorrow) },
            nextEkadashi = ekadashis(db, "smarta > ?", date).firstOrNull(),
        )
    }

    private fun info(db: SQLiteDatabase, date: LocalDate): DayInfo? =
        db.rawQuery("SELECT month, adhik, tithi, tithi_end FROM day WHERE date = ?", arrayOf("$date")).use {
            if (!it.moveToFirst()) return null
            DayInfo(it.getInt(0), it.getInt(1) == 1, it.getInt(2), LocalDateTime.parse(it.getString(3)))
        }

    private fun festivals(db: SQLiteDatabase, date: LocalDate): List<String> =
        db.rawQuery("SELECT name FROM festival WHERE date = ?", arrayOf("$date")).use {
            buildList { while (it.moveToNext()) add(it.getString(0)) }
        }

    private fun ekadashis(db: SQLiteDatabase, where: String, vararg args: LocalDate): List<Ekadashi> =
        db.rawQuery(
            "SELECT smarta, bhagwat, name FROM ekadashi WHERE $where ORDER BY smarta LIMIT 3",
            args.map { "$it" }.toTypedArray(),
        ).use {
            buildList {
                while (it.moveToNext()) {
                    add(Ekadashi(LocalDate.parse(it.getString(0)), LocalDate.parse(it.getString(1)), it.getString(2)))
                }
            }
        }

    private fun open(context: Context): SQLiteDatabase {
        // Keyed on install time so an app update always replaces the calendar.
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        val file = File(context.noBackupFilesDir, "panchang-$installed.db")
        if (!file.exists()) {
            context.noBackupFilesDir.listFiles { f -> f.name.startsWith("panchang-") }?.forEach { it.delete() }
            val partial = File(context.noBackupFilesDir, "panchang-partial")
            context.assets.open("panchang.db").use { input -> partial.outputStream().use { input.copyTo(it) } }
            check(partial.renameTo(file)) { "Could not install the calendar database" }
        }
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
    }
}
