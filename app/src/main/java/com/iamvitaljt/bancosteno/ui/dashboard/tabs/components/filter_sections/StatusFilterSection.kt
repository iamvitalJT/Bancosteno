package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState

@Composable
fun StatusFilterSection(
    state: TransactionFilterState,
    onStateChange: (TransactionFilterState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.statusEnabled) {
                onStateChange(state.copy(statusNone = !state.statusNone))
            }
        ) {
            Checkbox(
                checked = state.statusNone,
                onCheckedChange = { onStateChange(state.copy(statusNone = it)) },
                enabled = state.statusEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.status_none_empty))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.statusEnabled) {
                onStateChange(state.copy(statusCleared = !state.statusCleared))
            }
        ) {
            Checkbox(
                checked = state.statusCleared,
                onCheckedChange = { onStateChange(state.copy(statusCleared = it)) },
                enabled = state.statusEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Default.MoreHoriz, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.status_cleared))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.statusEnabled) {
                onStateChange(state.copy(statusReconciled = !state.statusReconciled))
            }
        ) {
            Checkbox(
                checked = state.statusReconciled,
                onCheckedChange = { onStateChange(state.copy(statusReconciled = it)) },
                enabled = state.statusEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.status_reconciled))
        }
    }
}
