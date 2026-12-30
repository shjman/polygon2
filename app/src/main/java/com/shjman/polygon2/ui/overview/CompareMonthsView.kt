package com.shjman.polygon2.ui.overview

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.data.Spending
import java.time.YearMonth

private val NAME_COLUMN_WIDTH = 140.dp
private val MONTH_COLUMN_WIDTH = 84.dp
private val ROW_HEIGHT = 44.dp

private class Comparison(
    val months: List<YearMonth>, // от свежего к старому
    val totals: List<Int>,
    val categories: List<Pair<Category, List<Int>>>,
)

private fun compare(spendings: List<Spending>): Comparison {
    val byMonth = spendings.groupBy { YearMonth.from(it.date) }
    val newest = maxOf(YearMonth.now(), byMonth.keys.maxOrNull() ?: YearMonth.now())
    val oldest = byMonth.keys.minOrNull() ?: newest
    val months = generateSequence(newest) { it.minusMonths(1) }.takeWhile { it >= oldest }.toList()

    val categories = spendings
        .groupBy { it.category }
        .map { (category, categorySpendings) ->
            val sums = categorySpendings.groupBy { YearMonth.from(it.date) }
                .mapValues { entry -> entry.value.sumOf { it.spentAmount } }
            category to months.map { sums[it] ?: 0 }
        }
        // сначала по тратам свежего месяца, при равенстве — по сумме за всё время
        .sortedWith(
            compareByDescending<Pair<Category, List<Int>>> { it.second.first() }
                .thenByDescending { it.second.sum() }
        )

    return Comparison(
        months = months,
        totals = months.map { month -> byMonth[month].orEmpty().sumOf { it.spentAmount } },
        categories = categories,
    )
}

/** Категории × месяцы: названия закреплены слева, месяцы листаются вбок */
@Composable
fun CompareMonthsView(
    spendings: List<Spending>,
    modifier: Modifier = Modifier,
) {
    val comparison = remember(spendings) { compare(spendings) }
    val horizontalScroll = rememberScrollState() // общий для шапки и цифр
    val currentYear = YearMonth.now().year

    Column(modifier = modifier.fillMaxSize()) {
        Row {
            NameCell("")
            Row(modifier = Modifier.horizontalScroll(horizontalScroll)) {
                comparison.months.forEach { AmountCell(it.shortTitle(currentYear), isBold = true) }
            }
        }
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Column {
                NameCell("Total", isBold = true)
                comparison.categories.forEach { (category, _) -> NameCell(category.name) }
            }
            Row(modifier = Modifier.horizontalScroll(horizontalScroll)) {
                comparison.months.indices.forEach { index ->
                    Column {
                        AmountCell(comparison.totals[index].formatAmount(), isBold = true)
                        comparison.categories.forEach { (_, amounts) ->
                            val amount = amounts[index]
                            AmountCell(if (amount == 0) "—" else amount.formatAmount())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NameCell(text: String, isBold: Boolean = false) {
    Box(
        modifier = Modifier
            .width(NAME_COLUMN_WIDTH)
            .height(ROW_HEIGHT)
            .padding(start = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else null,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AmountCell(text: String, isBold: Boolean = false) {
    Box(
        modifier = Modifier
            .width(MONTH_COLUMN_WIDTH)
            .height(ROW_HEIGHT)
            .padding(end = 12.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else null,
            maxLines = 1,
        )
    }
}
