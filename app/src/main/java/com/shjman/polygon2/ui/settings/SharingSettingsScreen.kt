package com.shjman.polygon2.ui.settings

import android.content.Context
import android.content.Intent
import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shjman.polygon2.data.TrustedUser
import com.shjman.polygon2.ui.BackTopBar
import com.shjman.polygon2.ui.InitialAvatar
import com.shjman.polygon2.ui.KEY_SHARED_DOCUMENT_PATH
import com.shjman.polygon2.ui.TextInputDialog
import org.koin.androidx.compose.koinViewModel

@Composable
fun SharingSettingsScreen(popBackStack: () -> Unit) {
    val context = LocalContext.current
    val viewModel = koinViewModel<SharingSettingViewModel>()
    val trustedUsers by viewModel.trustedUsers.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.inviteDocumentPath.collect { context.sendInviteLink(it) }
    }

    SharingSettingsScreenContent(
        trustedUsers = trustedUsers,
        onBackClick = popBackStack,
        onSendInviteLinkClick = viewModel::onSendInviteLinkClicked,
        onAddTrustedUser = viewModel::addTrustedUser,
    )
}

private fun Context.sendInviteLink(documentPath: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, "https://shjman/spendings?$KEY_SHARED_DOCUMENT_PATH=$documentPath")
        type = "text/plain"
    }
    startActivity(Intent.createChooser(sendIntent, "Send invite link"))
}

// правила Firestore сравнивают email посимвольно, а Google отдаёт его строчными буквами
private fun String.normalizedEmail() = trim().lowercase()

@Composable
private fun SharingSettingsScreenContent(
    trustedUsers: List<TrustedUser>?,
    onBackClick: () -> Unit,
    onSendInviteLinkClick: () -> Unit,
    onAddTrustedUser: (String) -> Unit,
) {
    var isAdding by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = "Sharing", onBackClick = onBackClick)
        Text(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            text = "1. Add the person's email\n2. They sign in to the app\n3. Send them the link",
        )
        Text(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            text = "People with access",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                trustedUsers == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                trustedUsers.isEmpty() -> Text(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    text = "Nobody yet",
                )

                else -> LazyColumn {
                    items(trustedUsers, key = { it.email }) {
                        ListItem(
                            leadingContent = { InitialAvatar(it.email) },
                            headlineContent = { Text(it.email) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(modifier = Modifier.fillMaxWidth(), onClick = onSendInviteLinkClick) {
                Text("Send invite link")
            }
            OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { isAdding = true }) {
                Text("Add person")
            }
        }
    }

    if (isAdding) {
        TextInputDialog(
            title = "Add person",
            label = "Email",
            hint = "They will see and edit your spendings.",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isValid = { Patterns.EMAIL_ADDRESS.matcher(it.normalizedEmail()).matches() },
            onConfirm = { onAddTrustedUser(it.normalizedEmail()) },
            onDismiss = { isAdding = false },
        )
    }
}
