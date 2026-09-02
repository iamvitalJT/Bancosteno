package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState

@Composable
fun TagFilterSection(
    state: TransactionFilterState,
    transactions: List<Transaction>,
    onStateChange: (TransactionFilterState) -> Unit
) {
    val availableTags = remember(transactions) {
        transactions.flatMap { ope ->
            ope.tags.split(",", " ").map { it.trim() }.filter { it.isNotBlank() }
        }.toSet().sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Control Buttons: Todos, Ninguno, Invertir
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = state.tagEnabled && availableTags.isNotEmpty(),
                onClick = { onStateChange(state.copy(selectedTags = availableTags.toSet())) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_all), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.tagEnabled && availableTags.isNotEmpty(),
                onClick = { onStateChange(state.copy(selectedTags = emptySet())) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_none), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.tagEnabled && availableTags.isNotEmpty(),
                onClick = {
                    val inverted = availableTags.toSet() - state.selectedTags
                    onStateChange(state.copy(selectedTags = inverted))
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_invert), style = MaterialTheme.typography.labelSmall)
            }
        }

        if (availableTags.isEmpty()) {
            Text(
                text = stringResource(R.string.no_tags_found),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(availableTags) { tag ->
                        val isChecked = state.selectedTags.contains(tag)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable(enabled = state.tagEnabled) {
                                val newSet = if (isChecked) state.selectedTags - tag else state.selectedTags + tag
                                onStateChange(state.copy(selectedTags = newSet))
                            }
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    val newSet = if (checked) state.selectedTags + tag else state.selectedTags - tag
                                    onStateChange(state.copy(selectedTags = newSet))
                                },
                                enabled = state.tagEnabled
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tag, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
