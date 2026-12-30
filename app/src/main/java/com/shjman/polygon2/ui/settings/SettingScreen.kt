package com.shjman.polygon2.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingScreen(
    navigateToCategoriesScreen: () -> Unit,
    navigateToSharingSettingsScreen: () -> Unit,
    navigateToUnauthorizedScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<SettingViewModel>()
    val isLoading by viewModel.isLoading.collectAsState()
    val isUserObserveSomebody by viewModel.isUserObserveSomebody.collectAsState()
    val userData by viewModel.userData.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.signOutCompleted.collect { navigateToUnauthorizedScreen() }
    }

    SettingScreenContent(
        modifier = modifier,
        isLoading = isLoading,
        userName = userData?.displayName,
        userEmail = userData?.email,
        isUserObserveSomebody = isUserObserveSomebody,
        onCategoriesClick = navigateToCategoriesScreen,
        onSharingClick = navigateToSharingSettingsScreen,
        onDisconnectConfirmed = viewModel::onStopObserveSharedDatabaseClicked,
        onSignOutConfirmed = viewModel::onSignOutClicked,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingScreenContent(
    isLoading: Boolean,
    userName: String?,
    userEmail: String?,
    isUserObserveSomebody: Boolean?,
    onCategoriesClick: () -> Unit,
    onSharingClick: () -> Unit,
    onDisconnectConfirmed: () -> Unit,
    onSignOutConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isConfirmingSignOut by rememberSaveable { mutableStateOf(false) }
    var isConfirmingDisconnect by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Settings") })
        if (isLoading || isUserObserveSomebody == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Account(name = userName, email = userEmail)
                HorizontalDivider()
                NavigationItem(
                    icon = Icons.Outlined.Category,
                    title = "Categories",
                    description = "View and add categories",
                    onClick = onCategoriesClick,
                )
                if (isUserObserveSomebody) {
                    SharedDatabaseItem(onDisconnectClick = { isConfirmingDisconnect = true })
                } else {
                    NavigationItem(
                        icon = Icons.Outlined.Share,
                        title = "Sharing",
                        description = "Share your database",
                        onClick = onSharingClick,
                    )
                }
                HorizontalDivider()
                ListItem(
                    modifier = Modifier.clickable { isConfirmingSignOut = true },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
                    headlineContent = { Text("Sign out") },
                )
            }
        }
    }

    if (isConfirmingSignOut) {
        ConfirmationDialog(
            title = "Sign out?",
            // выход стирает путь к чужой базе, без ссылки-приглашения к ней не вернуться
            text = if (isUserObserveSomebody == true) {
                "You will be disconnected from the shared database. To reconnect you will need the invite link again."
            } else {
                "You will need to sign in with Google again."
            },
            confirmText = "Sign out",
            onConfirm = onSignOutConfirmed,
            onDismiss = { isConfirmingSignOut = false },
        )
    }
    if (isConfirmingDisconnect) {
        ConfirmationDialog(
            title = "Disconnect?",
            text = "You will switch back to your own data. To reconnect you will need the invite link again.",
            confirmText = "Disconnect",
            onConfirm = onDisconnectConfirmed,
            onDismiss = { isConfirmingDisconnect = false },
        )
    }
}

@Composable
private fun Account(name: String?, email: String?) {
    val title = name?.takeIf { it.isNotBlank() } ?: email.orEmpty()
    ListItem(
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title.take(1).uppercase(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        headlineContent = { Text(title) },
        supportingContent = email?.takeIf { it != title }?.let { { Text(it) } },
    )
}

@Composable
private fun NavigationItem(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
    )
}

@Composable
private fun SharedDatabaseItem(onDisconnectClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(Icons.Outlined.SyncAlt, contentDescription = null) },
        headlineContent = { Text("Shared database") },
        supportingContent = {
            Column {
                Text("You're using someone else's data")
                OutlinedButton(
                    modifier = Modifier.padding(top = 8.dp),
                    onClick = onDisconnectClick,
                ) { Text("Disconnect") }
            }
        },
    )
}

@Composable
private fun ConfirmationDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
