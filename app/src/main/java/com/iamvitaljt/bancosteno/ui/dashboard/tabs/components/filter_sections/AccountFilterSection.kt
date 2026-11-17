package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun AccountFilterSection(
    state: TransactionFilterState,
    accounts: List<Account>,
    onStateChange: (TransactionFilterState) -> Unit
) {
    val allAccountIds = remember(accounts) { accounts.map { it.key }.toSet() }
    var filterSearchQuery by remember { mutableStateOf("") }

    val filteredAccounts = remember(accounts, filterSearchQuery) {
        val q = filterSearchQuery.trim().lowercase()
        val sorted = accounts.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        if (q.isEmpty()) sorted else sorted.filter { it.name.lowercase().contains(q) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search bar at top with 'X' clear button
        OutlinedTextField(
            value = filterSearchQuery,
            onValueChange = { filterSearchQuery = it },
            placeholder = { Text(stringResource(R.string.search)) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = LucideIcons.Search),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (filterSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { filterSearchQuery = "" }) {
                        Icon(
                            painter = painterResource(id = LucideIcons.X),
                            contentDescription = stringResource(R.string.clear),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )

        // Control Buttons: Todos, Ninguno, Invertir
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = state.accountEnabled,
                onClick = { onStateChange(state.copy(selectedAccountIds = allAccountIds)) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_all), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.accountEnabled,
                onClick = { onStateChange(state.copy(selectedAccountIds = emptySet())) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_none), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.accountEnabled,
                onClick = {
                    val inverted = allAccountIds - state.selectedAccountIds
                    onStateChange(state.copy(selectedAccountIds = inverted))
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_invert), style = MaterialTheme.typography.labelSmall)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(filteredAccounts, key = { it.key }) { acc ->
                    val isChecked = state.selectedAccountIds.contains(acc.key)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = state.accountEnabled) {
                                val newSet = if (isChecked) state.selectedAccountIds - acc.key else state.selectedAccountIds + acc.key
                                onStateChange(state.copy(selectedAccountIds = newSet))
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val newSet = if (checked) state.selectedAccountIds + acc.key else state.selectedAccountIds - acc.key
                                onStateChange(state.copy(selectedAccountIds = newSet))
                            },
                            enabled = state.accountEnabled
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.accountEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        )
                    }
                }
            }
        }
    }
}
