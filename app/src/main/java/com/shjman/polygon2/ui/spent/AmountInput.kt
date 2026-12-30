package com.shjman.polygon2.ui.spent

private val AMOUNT_PATTERN = Regex("""\d{0,7}([.,]\d{0,2})?""")

/** что можно набрать в поле суммы; мелочь остаётся на экране, чтобы 12,50 не превратилось в 1250 */
internal fun isAcceptableAmountInput(input: String): Boolean = AMOUNT_PATTERN.matches(input)

/** копеек в приложении нет: сохраняется только целая часть */
internal fun wholeAmount(input: String): Int = input.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
