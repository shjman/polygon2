package com.shjman.polygon2.ui.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.shjman.polygon2.data.Category
import com.shjman.polygon2.ui.BackTopBar
import com.shjman.polygon2.ui.TextInputDialog
import org.koin.androidx.compose.koinViewModel

@Composable
fun CategoriesScreen(popBackStack: () -> Unit) {
    val viewModel = koinViewModel<CategoriesViewModel>()
    val categories by viewModel.categories.collectAsState()

    CategoriesScreenContent(
        categories = categories,
        onBackClick = popBackStack,
        onAddCategory = viewModel::addCategory,
    )
}

@Composable
private fun CategoriesScreenContent(
    categories: List<Category>?,
    onBackClick: () -> Unit,
    onAddCategory: (String) -> Unit,
) {
    var isAdding by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = "Categories", onBackClick = onBackClick)
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                categories == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                categories.isEmpty() -> Text(
                    modifier = Modifier.align(Alignment.Center),
                    text = "No categories yet",
                )

                // снизу место, чтобы кнопка не закрывала последнюю строку
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(categories, key = { it.id }) {
                        ListItem(headlineContent = { Text(it.name) })
                        HorizontalDivider()
                    }
                }
            }
            if (categories != null) {
                ExtendedFloatingActionButton(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    onClick = { isAdding = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add") },
                )
            }
        }
    }

    if (isAdding) {
        // переименовать и удалить категорию нельзя, поэтому дубли не пропускаем
        val takenNames = (categories.orEmpty() + Category.unknown()).map { it.name.trim().lowercase() }
        TextInputDialog(
            title = "New category",
            label = "Name",
            hint = "It can't be renamed or deleted later.",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            isValid = { it.isNotBlank() && it.trim().lowercase() !in takenNames },
            onConfirm = onAddCategory,
            onDismiss = { isAdding = false },
        )
    }
}
