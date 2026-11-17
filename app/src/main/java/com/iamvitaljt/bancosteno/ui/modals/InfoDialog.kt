package com.iamvitaljt.bancosteno.ui.modals

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.BuildConfig
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun InfoDialog(
    onDismiss: () -> Unit,
    onUnlockHiddenFeatures: () -> Unit = {},
    isAlreadyUnlocked: Boolean = false
) {
    val context = LocalContext.current
    var clickCount by remember { mutableIntStateOf(0) }
    val unlockedToast = stringResource(R.string.hidden_features_unlocked_toast)
    val alreadyUnlockedToast = stringResource(R.string.hidden_features_already_unlocked)

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(id = LucideIcons.Info),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.first_time_text),
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.app_version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    text = stringResource(R.string.credits_author),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            clickCount++
                            if (clickCount >= 5) {
                                clickCount = 0
                                if (isAlreadyUnlocked) {
                                    Toast.makeText(context, alreadyUnlockedToast, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, unlockedToast, Toast.LENGTH_LONG).show()
                                    onUnlockHiddenFeatures()
                                }
                            }
                        }
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(text = stringResource(R.string.accept))
            }
        }
    )
}
