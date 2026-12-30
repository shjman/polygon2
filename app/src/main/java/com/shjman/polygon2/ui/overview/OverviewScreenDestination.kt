package com.shjman.polygon2.ui.overview

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shjman.polygon2.data.Spending
import java.time.LocalDateTime
import java.time.YearMonth
import org.koin.androidx.compose.koinViewModel

@Composable
fun OverviewScreenDestination(onEditSpendingClicked: (LocalDateTime) -> Unit) {
    val viewModel: OverviewViewModel = koinViewModel()
    val spendings by viewModel.spendingsFlow.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.startObserveSpendings()
    }
    OverviewScreenContent(
        spendings = spendings,
        onEditSpendingClicked = onEditSpendingClicked,
        onRemoveSpendingClicked = viewModel::onRemoveSpendingClicked,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverviewScreenContent(
    spendings: List<Spending>?,
    onEditSpendingClicked: (LocalDateTime) -> Unit,
    onRemoveSpendingClicked: (String) -> Unit,
) {
    var isComparing by rememberSaveable { mutableStateOf(false) }
    // YearMonth строкой, чтобы пережить уход на экран редактирования
    var selectedMonthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var spendingToRemove by remember { mutableStateOf<Spending?>(null) }

    BackHandler(enabled = isComparing) { isComparing = false }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (isComparing) "Compare" else "Overview") },
            navigationIcon = {
                if (isComparing) {
                    IconButton(onClick = { isComparing = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            actions = {
                if (!isComparing) {
                    TextButton(onClick = { isComparing = true }) { Text("Compare") }
                }
            },
        )
        when {
            spendings == null -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            isComparing -> CompareMonthsView(spendings)

            else -> MonthView(
                spendings = spendings,
                month = YearMonth.parse(selectedMonthText),
                onMonthChanged = { selectedMonthText = it.toString() },
                onEditSpendingClicked = onEditSpendingClicked,
                onRemoveSpendingClicked = { spendingToRemove = it },
            )
        }
    }

    spendingToRemove?.let { spending ->
        AlertDialog(
            onDismissRequest = { spendingToRemove = null },
            title = { Text("Delete spending?") },
            text = { Text("${spending.spentAmount.formatMoney()} · ${spending.category.name}\n${spending.note}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveSpendingClicked(spending.uuid)
                        spendingToRemove = null
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { spendingToRemove = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MonthView(
    spendings: List<Spending>,
    month: YearMonth,
    onMonthChanged: (YearMonth) -> Unit,
    onEditSpendingClicked: (LocalDateTime) -> Unit,
    onRemoveSpendingClicked: (Spending) -> Unit,
) {
    val byMonth = remember(spendings) { spendings.groupBy { YearMonth.from(it.date) } }
    val oldest = byMonth.keys.minOrNull() ?: YearMonth.now()
    val newest = maxOf(YearMonth.now(), byMonth.keys.maxOrNull() ?: YearMonth.now())
    val monthSpendings = byMonth[month].orEmpty()
    val days = monthSpendings
        .sortedByDescending { it.date }
        .groupBy { it.date.toLocalDate() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { onMonthChanged(month.minusMonths(1)) }, enabled = month > oldest) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(text = month.title(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onMonthChanged(month.plusMonths(1)) }, enabled = month < newest) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Text(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 12.dp),
            text = monthSpendings.sumOf { it.spentAmount }.formatMoney(),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        HorizontalDivider()
        if (monthSpendings.isEmpty()) {
            Text(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(32.dp),
                text = "No spendings this month",
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                days.entries.forEachIndexed { dayIndex, (day, daySpendings) ->
                    item(key = day.toString()) {
                        // между днями — полоса во всю ширину, чтобы не путать с линиями между расходами
                        if (dayIndex > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(top = 8.dp),
                                thickness = 8.dp,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                        ) {
                            Text(
                                modifier = Modifier.weight(1f),
                                text = day.format(DAY_FORMATTER),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = daySpendings.sumOf { it.spentAmount }.formatAmount(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    itemsIndexed(daySpendings, key = { _, spending -> spending.uuid }) { index, spending ->
                        // разделитель только между расходами: дни уже разделены заголовками
                        if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SpendingItem(
                            spending = spending,
                            onEditClicked = { onEditSpendingClicked(spending.date) },
                            onRemoveClicked = { onRemoveSpendingClicked(spending) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpendingItem(spending: Spending, onEditClicked: () -> Unit, onRemoveClicked: () -> Unit) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onEditClicked,
                    onLongClick = { isMenuExpanded = true },
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                CategoryLabel(spending.category.name)
                if (spending.note.isNotBlank()) {
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = spending.note,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            Text(
                text = spending.spentAmount.formatAmount(),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        DropdownMenu(
            expanded = isMenuExpanded,
            onDismissRequest = { isMenuExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("Edit") },
                onClick = {
                    isMenuExpanded = false
                    onEditClicked()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete") },
                onClick = {
                    isMenuExpanded = false
                    onRemoveClicked()
                },
            )
        }
    }
}

/** плашка, чтобы категорию нельзя было спутать с заметкой */
@Composable
private fun CategoryLabel(name: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            text = name,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
private fun OverviewScreenPreview() {
    OverviewScreenContent(
        spendings = remember { List(5) { Spending.preview() } },
        onEditSpendingClicked = { },
        onRemoveSpendingClicked = { },
    )
}
