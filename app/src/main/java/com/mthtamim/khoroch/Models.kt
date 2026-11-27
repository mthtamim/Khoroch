package com.mthtamim.khoroch

import org.json.JSONArray
import org.json.JSONObject

fun jsonToLongMap(obj: JSONObject?): Map<String, Long> {
    val out = mutableMapOf<String, Long>()
    if (obj == null) {
        return out
    }
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        out[k] = obj.optLong(k, 0L)
    }
    return out
}

fun longMapToJson(map: Map<String, Long>): JSONObject {
    val obj = JSONObject()
    for ((k, v) in map) {
        obj.put(k, v)
    }
    return obj
}

fun jsonToIntMap(obj: JSONObject?): Map<String, Int> {
    val out = mutableMapOf<String, Int>()
    if (obj == null) {
        return out
    }
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        out[k] = obj.optInt(k, 0)
    }
    return out
}

fun intMapToJson(map: Map<String, Int>): JSONObject {
    val obj = JSONObject()
    for ((k, v) in map) {
        obj.put(k, v)
    }
    return obj
}

fun stringListToJson(list: List<String>): JSONArray {
    val arr = JSONArray()
    for (s in list) {
        arr.put(s)
    }
    return arr
}

fun jsonToStringList(arr: JSONArray?): List<String> {
    val out = mutableListOf<String>()
    if (arr == null) {
        return out
    }
    for (i in 0 until arr.length()) {
        out.add(arr.optString(i, ""))
    }
    return out
}

data class Transaction(
    val id: String,
    val type: String, // "expense" or "income"
    val amount: Long,
    val category: String,
    val method: String,
    val tags: List<String>,
    val date: Long,
    val note: String
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("type", type)
        o.put("amount", amount)
        o.put("category", category)
        o.put("method", method)
        o.put("tags", stringListToJson(tags))
        o.put("date", date)
        o.put("note", note)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Transaction {
            return Transaction(
                id = o.optString("id", newId()),
                type = o.optString("type", "expense"),
                amount = o.optLong("amount", 0L),
                category = o.optString("category", "অন্যান্য"),
                method = o.optString("method", "ক্যাশ"),
                tags = jsonToStringList(o.optJSONArray("tags")),
                date = o.optLong("date", System.currentTimeMillis()),
                note = o.optString("note", "")
            )
        }
    }
}

data class Budget(
    val id: String,
    val category: String, // OVERALL_BUDGET_CATEGORY for the overall budget
    val amount: Long,
    val month: String // yyyy-MM
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("category", category)
        o.put("amount", amount)
        o.put("month", month)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Budget {
            return Budget(
                id = o.optString("id", newId()),
                category = o.optString("category", OVERALL_BUDGET_CATEGORY),
                amount = o.optLong("amount", 0L),
                month = o.optString("month", Dates.monthKey(System.currentTimeMillis()))
            )
        }
    }
}

data class Goal(
    val id: String,
    val name: String,
    val target: Long,
    val saved: Long
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("name", name)
        o.put("target", target)
        o.put("saved", saved)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Goal {
            return Goal(
                id = o.optString("id", newId()),
                name = o.optString("name", ""),
                target = o.optLong("target", 0L),
                saved = o.optLong("saved", 0L)
            )
        }
    }
}

data class Debt(
    val id: String,
    val person: String,
    val amount: Long,
    val direction: String, // "owes_me" or "i_owe"
    val note: String,
    val date: Long,
    val settled: Boolean
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("person", person)
        o.put("amount", amount)
        o.put("direction", direction)
        o.put("note", note)
        o.put("date", date)
        o.put("settled", settled)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Debt {
            return Debt(
                id = o.optString("id", newId()),
                person = o.optString("person", ""),
                amount = o.optLong("amount", 0L),
                direction = o.optString("direction", "owes_me"),
                note = o.optString("note", ""),
                date = o.optLong("date", System.currentTimeMillis()),
                settled = o.optBoolean("settled", false)
            )
        }
    }
}

data class Recurring(
    val id: String,
    val title: String,
    val type: String, // "expense" or "income"
    val amount: Long,
    val category: String,
    val method: String,
    val period: String, // "daily", "weekly", "monthly"
    val nextDue: Long,
    val active: Boolean
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("title", title)
        o.put("type", type)
        o.put("amount", amount)
        o.put("category", category)
        o.put("method", method)
        o.put("period", period)
        o.put("nextDue", nextDue)
        o.put("active", active)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Recurring {
            return Recurring(
                id = o.optString("id", newId()),
                title = o.optString("title", ""),
                type = o.optString("type", "expense"),
                amount = o.optLong("amount", 0L),
                category = o.optString("category", "অন্যান্য"),
                method = o.optString("method", "ক্যাশ"),
                period = o.optString("period", "monthly"),
                nextDue = o.optLong("nextDue", System.currentTimeMillis()),
                active = o.optBoolean("active", true)
            )
        }
    }
}

data class Member(
    val id: String,
    val name: String,
    val role: String, // "super", "manager", "member"
    val room: String,
    val seat: String,
    val code: String, // MM-XXXXXX
    val openingBalance: Long,
    val phone: String,
    val autoOff: Boolean
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("name", name)
        o.put("role", role)
        o.put("room", room)
        o.put("seat", seat)
        o.put("code", code)
        o.put("openingBalance", openingBalance)
        o.put("phone", phone)
        o.put("autoOff", autoOff)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Member {
            return Member(
                id = o.optString("id", newId()),
                name = o.optString("name", ""),
                role = o.optString("role", "member"),
                room = o.optString("room", ""),
                seat = o.optString("seat", ""),
                code = o.optString("code", ""),
                openingBalance = o.optLong("openingBalance", 0L),
                phone = o.optString("phone", ""),
                autoOff = o.optBoolean("autoOff", false)
            )
        }
    }
}

data class MealRecord(
    val id: String,
    val memberId: String,
    val date: String, // yyyy-MM-dd
    val breakfast: Boolean,
    val lunch: Boolean,
    val dinner: Boolean,
    val guestBreakfast: Int,
    val guestLunch: Int,
    val guestDinner: Int
) {
    // Meal weights: breakfast 0.5, lunch 1.0, dinner 1.0, divided by 2.5
    // so one full day is exactly 1.0 meal. Guest meals count the same.
    fun mealValue(): Double {
        var raw = 0.0
        if (breakfast) raw += 0.5
        if (lunch) raw += 1.0
        if (dinner) raw += 1.0
        raw += 0.5 * guestBreakfast
        raw += 1.0 * guestLunch
        raw += 1.0 * guestDinner
        return raw / 2.5
    }

    fun cookCount(): Int {
        var n = 0
        if (breakfast || lunch || dinner) n += 1
        n += guestBreakfast + guestLunch + guestDinner
        return n
    }

    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("memberId", memberId)
        o.put("date", date)
        o.put("breakfast", breakfast)
        o.put("lunch", lunch)
        o.put("dinner", dinner)
        o.put("guestBreakfast", guestBreakfast)
        o.put("guestLunch", guestLunch)
        o.put("guestDinner", guestDinner)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): MealRecord {
            return MealRecord(
                id = o.optString("id", newId()),
                memberId = o.optString("memberId", ""),
                date = o.optString("date", ""),
                breakfast = o.optBoolean("breakfast", false),
                lunch = o.optBoolean("lunch", false),
                dinner = o.optBoolean("dinner", false),
                guestBreakfast = o.optInt("guestBreakfast", 0),
                guestLunch = o.optInt("guestLunch", 0),
                guestDinner = o.optInt("guestDinner", 0)
            )
        }
    }
}

data class BazarRecord(
    val id: String,
    val date: Long,
    val amount: Long,
    val buyerId: String,
    val note: String,
    val status: String // "pending", "approved", "rejected"
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("date", date)
        o.put("amount", amount)
        o.put("buyerId", buyerId)
        o.put("note", note)
        o.put("status", status)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): BazarRecord {
            return BazarRecord(
                id = o.optString("id", newId()),
                date = o.optLong("date", System.currentTimeMillis()),
                amount = o.optLong("amount", 0L),
                buyerId = o.optString("buyerId", ""),
                note = o.optString("note", ""),
                status = o.optString("status", "pending")
            )
        }
    }
}

data class Deposit(
    val id: String,
    val memberId: String,
    val date: Long,
    val amount: Long,
    val method: String,
    val trxId: String
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("memberId", memberId)
        o.put("date", date)
        o.put("amount", amount)
        o.put("method", method)
        o.put("trxId", trxId)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Deposit {
            return Deposit(
                id = o.optString("id", newId()),
                memberId = o.optString("memberId", ""),
                date = o.optLong("date", System.currentTimeMillis()),
                amount = o.optLong("amount", 0L),
                method = o.optString("method", "ক্যাশ"),
                trxId = o.optString("trxId", "")
            )
        }
    }
}

data class UtilityBill(
    val id: String,
    val title: String,
    val date: Long,
    val amount: Long,
    val splitType: String, // "equal" or "custom"
    val shares: Map<String, Long> // memberId -> amount
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("title", title)
        o.put("date", date)
        o.put("amount", amount)
        o.put("splitType", splitType)
        o.put("shares", longMapToJson(shares))
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): UtilityBill {
            return UtilityBill(
                id = o.optString("id", newId()),
                title = o.optString("title", ""),
                date = o.optLong("date", System.currentTimeMillis()),
                amount = o.optLong("amount", 0L),
                splitType = o.optString("splitType", "equal"),
                shares = jsonToLongMap(o.optJSONObject("shares"))
            )
        }
    }
}

data class DutyRecord(
    val id: String,
    val date: String, // yyyy-MM-dd
    val memberId: String,
    val done: Boolean
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("date", date)
        o.put("memberId", memberId)
        o.put("done", done)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): DutyRecord {
            return DutyRecord(
                id = o.optString("id", newId()),
                date = o.optString("date", ""),
                memberId = o.optString("memberId", ""),
                done = o.optBoolean("done", false)
            )
        }
    }
}

data class SwapRequest(
    val id: String,
    val fromMemberId: String,
    val toMemberId: String,
    val date: String, // yyyy-MM-dd
    val status: String // "pending", "approved", "rejected"
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("fromMemberId", fromMemberId)
        o.put("toMemberId", toMemberId)
        o.put("date", date)
        o.put("status", status)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): SwapRequest {
            return SwapRequest(
                id = o.optString("id", newId()),
                fromMemberId = o.optString("fromMemberId", ""),
                toMemberId = o.optString("toMemberId", ""),
                date = o.optString("date", ""),
                status = o.optString("status", "pending")
            )
        }
    }
}

data class Poll(
    val id: String,
    val question: String,
    val options: List<String>,
    val votes: Map<String, Int>, // option text -> count
    val active: Boolean
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("question", question)
        o.put("options", stringListToJson(options))
        o.put("votes", intMapToJson(votes))
        o.put("active", active)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Poll {
            return Poll(
                id = o.optString("id", newId()),
                question = o.optString("question", ""),
                options = jsonToStringList(o.optJSONArray("options")),
                votes = jsonToIntMap(o.optJSONObject("votes")),
                active = o.optBoolean("active", true)
            )
        }
    }
}

data class Complaint(
    val id: String,
    val text: String,
    val date: Long
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("text", text)
        o.put("date", date)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Complaint {
            return Complaint(
                id = o.optString("id", newId()),
                text = o.optString("text", ""),
                date = o.optLong("date", System.currentTimeMillis())
            )
        }
    }
}

data class Notice(
    val id: String,
    val title: String,
    val body: String,
    val date: Long
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("title", title)
        o.put("body", body)
        o.put("date", date)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Notice {
            return Notice(
                id = o.optString("id", newId()),
                title = o.optString("title", ""),
                body = o.optString("body", ""),
                date = o.optLong("date", System.currentTimeMillis())
            )
        }
    }
}

data class EmergencyContact(
    val id: String,
    val name: String,
    val phone: String,
    val role: String
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("name", name)
        o.put("phone", phone)
        o.put("role", role)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): EmergencyContact {
            return EmergencyContact(
                id = o.optString("id", newId()),
                name = o.optString("name", ""),
                phone = o.optString("phone", ""),
                role = o.optString("role", "")
            )
        }
    }
}

data class MonthClose(
    val id: String,
    val month: String, // yyyy-MM
    val closedAt: Long,
    val balances: Map<String, Long>, // memberId -> final balance
    val totalBazar: Long,
    val totalMeals: Double
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("month", month)
        o.put("closedAt", closedAt)
        o.put("balances", longMapToJson(balances))
        o.put("totalBazar", totalBazar)
        o.put("totalMeals", totalMeals)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): MonthClose {
            return MonthClose(
                id = o.optString("id", newId()),
                month = o.optString("month", ""),
                closedAt = o.optLong("closedAt", System.currentTimeMillis()),
                balances = jsonToLongMap(o.optJSONObject("balances")),
                totalBazar = o.optLong("totalBazar", 0L),
                totalMeals = o.optDouble("totalMeals", 0.0)
            )
        }
    }
}

data class AuditEntry(
    val id: String,
    val date: Long,
    val text: String
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("date", date)
        o.put("text", text)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): AuditEntry {
            return AuditEntry(
                id = o.optString("id", newId()),
                date = o.optLong("date", System.currentTimeMillis()),
                text = o.optString("text", "")
            )
        }
    }
}
