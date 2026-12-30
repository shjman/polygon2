package com.shjman.polygon2.ui.spent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.ui.rememberIsKeyboardVisible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.androidx.compose.koinViewModel

@Composable
fun SpentScreen(
    onOverviewClicked: () -> Unit,
    categoriesState: MutableState<List<Category>?> = remember { mutableStateOf(null) },
    isLoadingUIState: MutableState<Boolean> = remember { mutableStateOf(false) },
    selectedCategory: MutableState<Category?> = remember { mutableStateOf(null) },
    isDropdownMenuExpanded: MutableState<Boolean> = remember { mutableStateOf(false) },
    focusManager: FocusManager = LocalFocusManager.current,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    val viewModel: SpentViewModel = koinViewModel()
    val amountSpent: Int = viewModel.amountSpent.observeAsState(0).value
    val note: String = viewModel.note.observeAsState("").value

    LaunchedEffect(Unit) {
        viewModel.startObserveCategories()
        viewModel.selectedCategoryFlow
            .onEach { selectedCategory.value = it }
            .launchIn(scope)
        viewModel.categoriesFlow
            .onEach { categoriesState.value = it }
            .launchIn(scope)
        viewModel.isLoading
            .onEach { isLoadingUIState.value = it }
            .launchIn(scope)
    }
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
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            InputCategoryView(
                categories = categoriesState.value,
                isDropdownMenuExpanded = isDropdownMenuExpanded,
                onDropdownMenuItemClicked = {
                    viewModel.onSelectedCategoryChanged(it)
                    isDropdownMenuExpanded.value = false
                },
                selectedCategory = selectedCategory.value,
            )
            InputAmountSpendView(
                isLoadingUI = isLoadingUIState,
                amountSpent = amountSpent,
                onSpentValueChanged = { viewModel.onAmountSpentChanged(it.toIntOrNull() ?: 0) },
                shouldOpenKeyboard = viewModel.shouldOpenKeyboard,
                onKeyboardOpened = viewModel::onKeyboardOpened,
            )
            InputNoteView(
                isLoadingUI = isLoadingUIState,
                note = note,
                onNoteChanged = { viewModel.onNoteChanged(it) },
            )
            SaveButton(
                isLoading = isLoadingUIState,
                onSaveAmountClicked = {
                    viewModel.onSaveButtonClicked()
                    focusManager.clearFocus()
                },
            )
        }
        if (isKeyboardVisible && viewModel.isQuickOverviewAvailable) {
            ExtendedFloatingActionButton(
                onClick = {
                    focusManager.clearFocus()
                    onOverviewClicked()
                },
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                Text(text = "overview")
            }
        }
    }
}

@Composable
fun InputCategoryView(
    categories: List<Category>?,
    isDropdownMenuExpanded: MutableState<Boolean>,
    onDropdownMenuItemClicked: (Category) -> Unit,
    selectedCategory: Category?,
) {
    Row(
        modifier = Modifier
            .padding(8.dp)
            .wrapContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "category:",
            modifier = Modifier.padding(4.dp),
        )
        when (categories) {
            null -> {
                Text(
                    text = " is loading...",
                    modifier = Modifier.padding(4.dp),
                )
            }
            else -> {
                Row(
                    modifier = Modifier
                        .clickable { isDropdownMenuExpanded.value = !isDropdownMenuExpanded.value },
                ) {
                    Text(
                        text = selectedCategory?.name ?: "is loading...",
                        modifier = Modifier.padding(4.dp),
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = Icons.Filled.ArrowDropDown.toString(),
                    )
                }
                DropdownMenu(
                    expanded = isDropdownMenuExpanded.value,
                    onDismissRequest = { isDropdownMenuExpanded.value = false },
                ) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            onClick = { onDropdownMenuItemClicked(category) },
                            text = {
                                val isSelected = category == selectedCategory
                                val style = if (isSelected) {
                                    MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                } else {
                                    MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(text = category.name, style = style)
                            },
                        )
                    }
                }
            }
        }
    }
}

private const val KEYBOARD_OPEN_ATTEMPTS = 10
private const val KEYBOARD_RETRY_DELAY_MS = 200L

@Composable
fun InputAmountSpendView(
    isLoadingUI: MutableState<Boolean>,
    amountSpent: Int,
    onSpentValueChanged: (String) -> Unit,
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
    TextField(
        modifier = Modifier.focusRequester(focusRequester),
        value = if (amountSpent == 0) "" else amountSpent.toString(),
        singleLine = true,
        enabled = !isLoadingUI.value,
        onValueChange = onSpentValueChanged,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = { Icon(Icons.Outlined.Face, contentDescription = "trailing icon") },
        placeholder = { Text("enter the amount spent") },
    )
}

@Composable
fun InputNoteView(isLoadingUI: MutableState<Boolean>, note: String, onNoteChanged: (String) -> Unit) {
    TextField(
        value = note,
        onValueChange = onNoteChanged,
        maxLines = 4,
        enabled = !isLoadingUI.value,
        placeholder = { Text("write note") },
    )
}

@Composable
fun SaveButton(isLoading: MutableState<Boolean>, onSaveAmountClicked: () -> Unit) {
    Button(
        onClick = onSaveAmountClicked,
        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
    ) {
        if (isLoading.value) {
            CircularProgressIndicator(color = Color.Green)
        } else {
            Text(text = "save this amount", color = Color.White)
        }
    }
}
