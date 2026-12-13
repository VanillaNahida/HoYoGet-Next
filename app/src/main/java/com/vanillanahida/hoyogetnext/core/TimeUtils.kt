package com.vanillanahida.hoyogetnext.core

import java.util.Calendar

/** 两个时间戳是否落在同一个自然日（本地时区）；[a] 为 0 表示从未记录。 */
fun isSameDay(a: Long, b: Long): Boolean {
    if (a <= 0L) return false
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}
