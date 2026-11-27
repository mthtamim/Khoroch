package com.mthtamim.khoroch

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object Dates {
    val BN_MONTHS = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    val BN_DAYS_SHORT = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহস্পতি", "শুক্র", "শনি")
    val BN_DAYS_FULL = arrayOf(
        "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"
    )

    private val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    private val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun cal(time: Long): Calendar {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        return c
    }

    fun monthKey(time: Long): String {
        return monthKeyFmt.format(cal(time).time)
    }

    fun monthKey(year: Int, month0: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, month0 + 1)
    }

    fun monthTitle(time: Long): String {
        val c = cal(time)
        return BN_MONTHS[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR)
    }

    fun monthTitleOfKey(key: String): String {
        val parts = key.split("-")
        if (parts.size != 2) {
            return key
        }
        val year = parts[0].toIntOrNull() ?: return key
        val month = (parts[1].toIntOrNull() ?: 1) - 1
        if (month !in 0..11) {
            return key
        }
        return BN_MONTHS[month] + " " + year
    }

    fun dayKey(time: Long): String {
        return dayKeyFmt.format(cal(time).time)
    }

    fun dateTitle(time: Long): String {
        val c = cal(time)
        return "" + c.get(Calendar.DAY_OF_MONTH) + " " + BN_MONTHS[c.get(Calendar.MONTH)] +
            " " + c.get(Calendar.YEAR)
    }

    fun dayTitle(time: Long): String {
        val c = cal(time)
        return BN_DAYS_FULL[c.get(Calendar.DAY_OF_WEEK) - 1] + ", " +
            c.get(Calendar.DAY_OF_MONTH) + " " + BN_MONTHS[c.get(Calendar.MONTH)]
    }

    fun startOfDay(time: Long): Long {
        val c = cal(time)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun startOfMonth(time: Long): Long {
        val c = cal(time)
        c.set(Calendar.DAY_OF_MONTH, 1)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun startOfWeek(time: Long): Long {
        val c = cal(time)
        // Week starts on Saturday in Bangladesh.
        var dow = c.get(Calendar.DAY_OF_WEEK)
        var back = 0
        while (dow != Calendar.SATURDAY) {
            back++
            dow--
            if (dow < Calendar.SUNDAY) {
                dow = Calendar.SATURDAY
            }
        }
        c.add(Calendar.DAY_OF_YEAR, -back)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun daysInMonth(year: Int, month0: Int): Int {
        val c = Calendar.getInstance()
        c.set(year, month0, 1)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun addDays(time: Long, n: Int): Long {
        val c = cal(time)
        c.add(Calendar.DAY_OF_YEAR, n)
        return c.timeInMillis
    }

    fun addMonths(time: Long, n: Int): Long {
        val c = cal(time)
        c.add(Calendar.MONTH, n)
        return c.timeInMillis
    }

    fun monthKeyToTime(key: String): Long {
        val parts = key.split("-")
        if (parts.size != 2) {
            return startOfMonth(System.currentTimeMillis())
        }
        val year = parts[0].toIntOrNull() ?: return startOfMonth(System.currentTimeMillis())
        val month = (parts[1].toIntOrNull() ?: 1) - 1
        val c = Calendar.getInstance()
        c.set(year, month, 1, 0, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun dayKeyToTime(key: String): Long {
        return try {
            dayKeyFmt.parse(key)?.time ?: startOfDay(System.currentTimeMillis())
        } catch (e: Exception) {
            startOfDay(System.currentTimeMillis())
        }
    }
}

fun money(amount: Long): String {
    val sign = if (amount < 0) "-" else ""
    return sign + "৳" + String.format(Locale.US, "%,d", abs(amount))
}

fun moneyPlain(amount: Long): String {
    return String.format(Locale.US, "%,d", amount)
}

fun newId(): String {
    return System.currentTimeMillis().toString() + "-" + (1000 + (Math.random() * 9000).toInt())
}

val DEFAULT_CATEGORIES = listOf(
    "খাবার", "যাতায়াত", "পড়াশোনা", "মোবাইল/ইন্টারনেট", "মেস ভাড়া", "চিকিৎসা", "অন্যান্য"
)

// Cash is "ক্যাশ" to tell it apart from Nagad ("নগদ") mobile banking.
val PAYMENT_METHODS = listOf("ক্যাশ", "বিকাশ", "নগদ", "রকেট", "ব্যাংক", "কার্ড")

const val OVERALL_BUDGET_CATEGORY = "সব মিলিয়ে"
