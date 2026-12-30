package com.shjman.polygon2.data

import com.google.firebase.firestore.DocumentSnapshot
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextUInt
import kotlin.random.nextULong
import timber.log.Timber

data class Spending(
    val uuid: String,
    val date: LocalDateTime,
    val category: Category,
    val spentAmount: Int,
    val note: String,
) {
    companion object {
        fun preview() = Spending(
            uuid = UUID.randomUUID().toString(),
            date = LocalDateTime.now().minusMinutes(Random.nextULong(100u).toLong()),
            category = Category.unknown(),
            spentAmount = Random.nextUInt(100u).toInt(),
            note = UUID.randomUUID().toString(),
        )
    }
}

/** местное время без часового пояса; строки сортируются по времени */
private val DATE_STRING_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

fun LocalDateTime.toDateString(): String = format(DATE_STRING_FORMATTER)

/** null — запись без даты или с неразборчивой датой: она не показывается, но и список не роняет */
fun DocumentSnapshot.toSpending(categories: List<Category>): Spending? {
    val dateString = get("date") as? String
    val date = try {
        dateString?.let { LocalDateTime.parse(it, DATE_STRING_FORMATTER) }
    } catch (e: DateTimeParseException) {
        Timber.e(e, "spending $id has unreadable date")
        null
    }
    if (date == null) {
        Timber.e("spending $id is skipped: no valid date")
        return null
    }
    val categoryID = get("categoryID") as? String
    return Spending(
        uuid = id,
        date = date,
        category = categories.firstOrNull { it.id == categoryID } ?: Category.unknown(),
        spentAmount = (get("amount") as? Number)?.toInt() ?: 0,
        note = get("note") as? String ?: "",
    )
}
