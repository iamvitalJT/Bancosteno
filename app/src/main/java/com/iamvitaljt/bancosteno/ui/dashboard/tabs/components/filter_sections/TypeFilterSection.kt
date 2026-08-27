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
fun TypeFilterSection(
    state: TransactionFilterState,
    onStateChange: (TransactionFilterState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.typeEnabled) {
                onStateChange(state.copy(includeExpense = !state.includeExpense))
            }
        ) {
            Checkbox(
                checked = state.includeExpense,
                onCheckedChange = { onStateChange(state.copy(includeExpense = it)) },
                enabled = state.typeEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.type_expense))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.typeEnabled) {
                onStateChange(state.copy(includeIncome = !state.includeIncome))
            }
        ) {
            Checkbox(
                checked = state.includeIncome,
                onCheckedChange = { onStateChange(state.copy(includeIncome = it)) },
                enabled = state.typeEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.type_income))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.typeEnabled) {
                onStateChange(state.copy(includeExpenseTransfer = !state.includeExpenseTransfer))
            }
        ) {
            Checkbox(
                checked = state.includeExpenseTransfer,
                onCheckedChange = { onStateChange(state.copy(includeExpenseTransfer = it)) },
                enabled = state.typeEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.type_expense_transfer))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(enabled = state.typeEnabled) {
                onStateChange(state.copy(includeIncomeTransfer = !state.includeIncomeTransfer))
            }
        ) {
            Checkbox(
                checked = state.includeIncomeTransfer,
                onCheckedChange = { onStateChange(state.copy(includeIncomeTransfer = it)) },
                enabled = state.typeEnabled
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.type_income_transfer))
        }
    }
}
