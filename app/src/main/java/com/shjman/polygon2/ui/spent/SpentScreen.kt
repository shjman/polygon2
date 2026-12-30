package com.shjman.polygon2.ui.spent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.ui.rememberIsKeyboardVisible
import com.shjman.polygon2.ui.wholeAmount
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpentScreen(onOverviewClicked: () -> Unit) {
    val viewModel: SpentViewModel = koinViewModel()
    val amountInput by viewModel.amountInput.collectAsState()
    val note by viewModel.note.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) { viewModel.startObserveCategories() }

    val isKeyboardVisible by rememberIsKeyboardVisible()
    var wasKeyboardVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isKeyboardVisible) {
        if (isKeyboardVisible) {
            wasKeyboardVisible = true
        } else if (wasKeyboardVisible) {
            viewModel.dismissQuickOverview()
        }
    }
    DisposableEffect(Unit) {
        onDispose { if (wasKeyboardVisible) viewModel.dismissQuickOverview() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("New spending") },
            actions = {
                if (isKeyboardVisible && viewModel.isQuickOverviewAvailable) {
                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            onOverviewClicked()
                        },
                    ) { Text("Overview") }
                }
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AmountField(
                value = amountInput,
                onValueChange = viewModel::onAmountChanged,
                shouldOpenKeyboard = viewModel.shouldOpenKeyboard,
                onKeyboardOpened = viewModel::onKeyboardOpened,
            )
            CategoryChips(
                categories = categories,
                selectedCategory = selectedCategory,
                onCategoryClick = viewModel::onCategorySelected,
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = note,
                onValueChange = viewModel::onNoteChanged,
                label = { Text("Note") },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            enabled = wholeAmount(amountInput) > 0 && selectedCategory != null,
            onClick = {
                viewModel.onSaveButtonClicked()
                focusManager.clearFocus()
            },
        ) { Text("Save") }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChips(
    categories: List<Category>?,
    selectedCategory: Category?,
    onCategoryClick: (Category) -> Unit,
) {
    if (categories == null) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    if (categories.isEmpty()) {
        Text("No categories yet. Add one in Settings.")
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { category ->
            val isSelected = category.id == selectedCategory?.id
            FilterChip(
                selected = isSelected,
                onClick = { onCategoryClick(category) },
                label = { Text(category.name) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

private const val KEYBOARD_OPEN_ATTEMPTS = 10
private const val KEYBOARD_RETRY_DELAY_MS = 200L

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    shouldOpenKeyboard: Boolean,
    onKeyboardOpened: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isKeyboardVisible by rememberIsKeyboardVisible()
    LaunchedEffect(Unit) {
        if (!shouldOpenKeyboard) return@LaunchedEffect
        // при холодном старте окно ещё без фокуса, и клавиатура не откроется
        snapshotFlow { windowInfo.isWindowFocused }.first { it }
        // при медленном старте первый запрос теряется, поэтому повторяем, пока клавиатура не появится
        for (attempt in 1..KEYBOARD_OPEN_ATTEMPTS) {
            focusRequester.requestFocus()
            keyboardController?.show()
            delay(KEYBOARD_RETRY_DELAY_MS)
            if (isKeyboardVisible) break
        }
        onKeyboardOpened()
    }
    val textStyle = MaterialTheme.typography.displayMedium.copy(color = MaterialTheme.colorScheme.onSurface)
    BasicTextField(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        decorationBox = { innerTextField ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row {
                    Box(modifier = Modifier.width(IntrinsicSize.Min)) {
                        if (value.isEmpty()) {
                            Text(text = "0", style = textStyle, color = MaterialTheme.colorScheme.outline)
                        }
                        innerTextField()
                    }
                    Text(text = " zł", style = textStyle)
                }
                HorizontalDivider(modifier = Modifier.width(160.dp))
            }
        },
    )
}
