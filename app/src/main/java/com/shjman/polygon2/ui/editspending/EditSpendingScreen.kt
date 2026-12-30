package com.shjman.polygon2.ui.editspending

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.data.Spending
import com.shjman.polygon2.ui.isAcceptableAmountInput
import com.shjman.polygon2.ui.wholeAmount
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSpendingScreen(localDateTimeSpending: LocalDateTime, popBackStack: () -> Unit) {
    val viewModel = koinViewModel<EditSpendingViewModel>()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val spending by viewModel.spending.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.showSpendingUpdated.collect { popBackStack() }
    }
    LaunchedEffect(Unit) {
        // не перечитываем, если уже загружено: иначе пропадут несохранённые правки
        if (viewModel.spending.value == null) viewModel.loadSpending(localDateTimeSpending)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Edit spending") },
            navigationIcon = {
                IconButton(onClick = popBackStack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
        )
        val loadedSpending = spending
        when {
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            loadedSpending == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Could not load the spending")
            }

            else -> EditSpendingForm(
                spending = loadedSpending,
                categories = categories.orEmpty(),
                viewModel = viewModel,
            )
        }
    }
}

@Composable
private fun EditSpendingForm(spending: Spending, categories: List<Category>, viewModel: EditSpendingViewModel) {
    val focusManager = LocalFocusManager.current
    val date = spending.date
    var isDatePickerShown by rememberSaveable { mutableStateOf(false) }
    var isTimePickerShown by rememberSaveable { mutableStateOf(false) }

    if (isDatePickerShown) {
        SpendingDatePicker(
            date = date.toLocalDate(),
            onDismiss = { isDatePickerShown = false },
            onDateSelected = {
                viewModel.onSpendingDateChanged(it.year, it.monthValue, it.dayOfMonth)
                isDatePickerShown = false
            },
        )
    }
    if (isTimePickerShown) {
        SpendingTimePicker(
            time = date,
            onDismiss = { isTimePickerShown = false },
            onTimeSelected = { hour, minute ->
                viewModel.onSpendingTimeChanged(hour, minute)
                isTimePickerShown = false
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // набранное храним как есть: мелочь после запятой видна, но не сохраняется
        var amountInput by rememberSaveable(spending.uuid) {
            mutableStateOf(if (spending.spentAmount == 0) "" else spending.spentAmount.toString())
        }
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = amountInput,
            onValueChange = { text ->
                if (isAcceptableAmountInput(text)) {
                    amountInput = text
                    viewModel.onSpentAmountChanged(wholeAmount(text))
                }
            },
            label = { Text("Amount") },
            suffix = { Text("zł") },
            textStyle = MaterialTheme.typography.headlineMedium,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        CategoryField(
            categories = categories,
            selectedCategory = spending.category,
            onCategorySelected = viewModel::onSelectedCategoryChanged,
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = spending.note,
            onValueChange = viewModel::onNoteChanged,
            label = { Text("Note") },
            maxLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PickerField(
                modifier = Modifier.weight(2f),
                label = "Date",
                value = date.format(DATE_FORMATTER),
                onClick = {
                    focusManager.clearFocus()
                    isDatePickerShown = true
                },
            )
            PickerField(
                modifier = Modifier.weight(1f),
                label = "Time",
                value = date.format(TIME_FORMATTER),
                onClick = {
                    focusManager.clearFocus()
                    isTimePickerShown = true
                },
            )
        }
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(52.dp),
            enabled = spending.spentAmount > 0,
            onClick = {
                focusManager.clearFocus()
                viewModel.onSaveButtonClicked()
            },
        ) {
            Text("Save")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryField(
    categories: List<Category>,
    selectedCategory: Category,
    onCategorySelected: (Category) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = isExpanded,
        onExpandedChange = { isExpanded = it },
    ) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            value = selectedCategory.name,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
        )
        ExposedDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
        ) {
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name) },
                    onClick = {
                        onCategorySelected(category)
                        isExpanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpendingDatePicker(date: LocalDate, onDismiss: () -> Unit, onDateSelected: (LocalDate) -> Unit) {
    // DatePicker считает дни в UTC, поэтому переводим туда и обратно без часового пояса устройства
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onDateSelected(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpendingTimePicker(
    time: LocalDateTime,
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
) {
    val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onTimeSelected(state.hour, state.minute) }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimePicker(state = state) },
    )
}

/** поле только для чтения: по нажатию открывается диалог выбора */
@Composable
private fun PickerField(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
        )
        // само поле забирает нажатия, поэтому перекрываем его
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick),
        )
    }
}
