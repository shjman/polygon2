package com.shjman.polygon2.data

import com.google.firebase.firestore.DocumentSnapshot

/** id прежней «empty category»: старые расходы без категории ссылаются на него */
const val UNKNOWN_CATEGORY_ID = "id of the empty category"
private const val UNKNOWN_CATEGORY_NAME = "unknown"

/** archived — удалённая: в выборе не показывается, расходы в истории остаются под её названием */
data class Category(val id: String, val name: String = "", val archived: Boolean = false) {
    companion object {
        /** для расходов, чья категория не найдена; документа в базе у неё нет */
        fun unknown() = Category(
            id = UNKNOWN_CATEGORY_ID,
            name = UNKNOWN_CATEGORY_NAME,
        )
    }
}

fun DocumentSnapshot.toCategory() = Category(
    id = id,
    name = get("name") as? String ?: UNKNOWN_CATEGORY_NAME,
    archived = get("archived") as? Boolean ?: false,
)
