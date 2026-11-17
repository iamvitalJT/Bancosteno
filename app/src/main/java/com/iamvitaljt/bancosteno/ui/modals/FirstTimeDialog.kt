package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun FirstTimeDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(id = LucideIcons.TriangleAlert),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.warningColor
            )
        },
        title = {
            Text(
                text = stringResource(R.string.first_time_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.first_time_text),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                enabled = true
            ) {
                Text(text = stringResource(R.string.accept))
            }
        }
    )
}

private val androidx.compose.material3.ColorScheme.warningColor
    @Composable get() = MaterialTheme.colorScheme.error
