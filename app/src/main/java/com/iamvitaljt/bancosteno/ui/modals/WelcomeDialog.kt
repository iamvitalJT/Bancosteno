package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun WelcomeDialog(
    hasLastFile: Boolean,
    showNextTime: Boolean,
    errorMessage: String? = null,
    onOpenLastFile: () -> Unit,
    onCreateNewFile: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onToggleShowNextTime: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.welcome_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (hasLastFile) {
                    OutlinedButton(
                        onClick = onOpenLastFile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painter = painterResource(id = LucideIcons.History), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.welcome_open_last))
                    }
                }

                Button(
                    onClick = onCreateNewFile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(id = LucideIcons.Plus), contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.welcome_create_new))
                }

                OutlinedButton(
                    onClick = onOpenFilePicker,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(id = LucideIcons.FolderOpen), contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.welcome_open_file))
                }

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri("https://drive.google.com/")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(id = LucideIcons.FileText), contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.welcome_user_manual))
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = showNextTime,
                        onCheckedChange = onToggleShowNextTime
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.welcome_show_next_time),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.close))
            }
        }
    )
}
