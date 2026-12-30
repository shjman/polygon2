package com.shjman.polygon2.ui.overview

import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 14984 -> "14 984" */
fun Int.formatAmount(): String = String.format(Locale.US, "%,d", this).replace(',', ' ')

fun Int.formatMoney(): String = "${formatAmount()} zł"

private fun formatter(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)

val DAY_FORMATTER: DateTimeFormatter = formatter("EEE, d MMMM")
private val MONTH_TITLE_FORMATTER = formatter("MMMM yyyy")
private val MONTH_SHORT_FORMATTER = formatter("MMM")
private val MONTH_WITH_YEAR_FORMATTER = formatter("MMM yy")

fun YearMonth.title(): String = format(MONTH_TITLE_FORMATTER)

/** год показываем только для месяцев не из текущего года */
fun YearMonth.shortTitle(currentYear: Int): String =
    format(if (year == currentYear) MONTH_SHORT_FORMATTER else MONTH_WITH_YEAR_FORMATTER)
