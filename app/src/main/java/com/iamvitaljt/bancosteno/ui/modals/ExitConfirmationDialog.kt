package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R

@Composable
fun ExitConfirmationDialog(
    hasUnsavedChanges: Boolean,
    onSaveAndExit: () -> Unit,
    onExitWithoutSaving: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (hasUnsavedChanges) Icons.Default.Warning else Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                tint = if (hasUnsavedChanges) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(if (hasUnsavedChanges) R.string.unsaved_exit_title else R.string.clean_exit_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(if (hasUnsavedChanges) R.string.unsaved_exit_message else R.string.clean_exit_message),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            if (hasUnsavedChanges) {
                Button(onClick = onSaveAndExit) {
                    Text(text = stringResource(R.string.save_and_exit))
                }
            } else {
                Button(
                    onClick = onExitWithoutSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(text = stringResource(R.string.exit))
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasUnsavedChanges) {
                    OutlinedButton(onClick = onExitWithoutSaving) {
                        Text(text = stringResource(R.string.exit_without_saving))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        }
    )
}
