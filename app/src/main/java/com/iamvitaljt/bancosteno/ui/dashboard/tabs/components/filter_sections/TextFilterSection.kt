package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState

@Composable
fun TextFilterSection(
    state: TransactionFilterState,
    onStateChange: (TransactionFilterState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = state.noteQuery,
            onValueChange = { onStateChange(state.copy(noteQuery = it)) },
            enabled = state.textEnabled,
            label = { Text(stringResource(R.string.filter_text_search_placeholder)) },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.textEnabled) {
                onStateChange(state.copy(caseSensitive = !state.caseSensitive))
            }
        ) {
            Checkbox(
                checked = state.caseSensitive,
                onCheckedChange = { onStateChange(state.copy(caseSensitive = it)) },
                enabled = state.textEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.filter_case_sensitive), style = MaterialTheme.typography.bodySmall)
        }
    }
}
