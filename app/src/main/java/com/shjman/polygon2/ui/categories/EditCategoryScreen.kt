package com.shjman.polygon2.ui.categories

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.androidx.compose.koinViewModel

@Composable
fun EditCategoryScreen(popBackStack: () -> Unit) {
    val editCategoryViewModel = koinViewModel<EditCategoryViewModel>()
    val categoryName by editCategoryViewModel.categoryName.collectAsState()
    val isProceedButtonEnabled by editCategoryViewModel.isProceedButtonEnabled.collectAsState()
    val scope: CoroutineScope = rememberCoroutineScope()

    BackHandler { editCategoryViewModel.onBackClicked() }

    LaunchedEffect(Unit) {
        editCategoryViewModel.popBackStack
            .onEach { popBackStack() }
            .launchIn(scope)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            label = { Text(text = "write category") },
            value = categoryName,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (isProceedButtonEnabled) {
                        editCategoryViewModel.onDoneClicked()
                    }
                },
            ),
            shape = RoundedCornerShape(12.dp),
            onValueChange = { editCategoryViewModel.categoryValueChanged(it) },
        )

        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            onClick = { editCategoryViewModel.onDoneClicked() },
            enabled = isProceedButtonEnabled,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black),
        ) {
            Text(
                text = "done",
                color = Color.White,
            )
        }
    }
}
