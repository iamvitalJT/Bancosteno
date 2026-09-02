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
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState

@Composable
fun PayeeFilterSection(
    state: TransactionFilterState,
    payees: List<Payee>,
    onStateChange: (TransactionFilterState) -> Unit
) {
    val allPayeeIds = setOf(0) + payees.map { it.key }
    val sortedPayees = remember(payees) {
        payees.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Control Buttons: Todos, Ninguno, Invertir
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = state.payeeEnabled,
                onClick = { onStateChange(state.copy(selectedPayeeIds = allPayeeIds)) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_all), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.payeeEnabled,
                onClick = { onStateChange(state.copy(selectedPayeeIds = emptySet())) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_none), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.payeeEnabled,
                onClick = {
                    val inverted = allPayeeIds - state.selectedPayeeIds
                    onStateChange(state.copy(selectedPayeeIds = inverted))
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_invert), style = MaterialTheme.typography.labelSmall)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Item 0: (Ningún beneficiario)
                item {
                    val isChecked = state.selectedPayeeIds.contains(0)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable(enabled = state.payeeEnabled) {
                            val newSet = if (isChecked) state.selectedPayeeIds - 0 else state.selectedPayeeIds + 0
                            onStateChange(state.copy(selectedPayeeIds = newSet))
                        }
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val newSet = if (checked) state.selectedPayeeIds + 0 else state.selectedPayeeIds - 0
                                onStateChange(state.copy(selectedPayeeIds = newSet))
                            },
                            enabled = state.payeeEnabled
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.no_payee), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                items(sortedPayees) { pay ->
                    val isChecked = state.selectedPayeeIds.contains(pay.key)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable(enabled = state.payeeEnabled) {
                            val newSet = if (isChecked) state.selectedPayeeIds - pay.key else state.selectedPayeeIds + pay.key
                            onStateChange(state.copy(selectedPayeeIds = newSet))
                        }
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val newSet = if (checked) state.selectedPayeeIds + pay.key else state.selectedPayeeIds - pay.key
                                onStateChange(state.copy(selectedPayeeIds = newSet))
                            },
                            enabled = state.payeeEnabled
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(pay.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
