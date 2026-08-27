package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState

@Composable
fun AmountFilterSection(
    state: TransactionFilterState,
    onStateChange: (TransactionFilterState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = state.amountFrom?.toString() ?: "",
                onValueChange = { input ->
                    val parsed = input.toDoubleOrNull()
                    onStateChange(state.copy(amountFrom = parsed))
                },
                enabled = state.amountEnabled,
                label = { Text(stringResource(R.string.filter_from)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = state.amountTo?.toString() ?: "",
                onValueChange = { input ->
                    val parsed = input.toDoubleOrNull()
                    onStateChange(state.copy(amountTo = parsed))
                },
                enabled = state.amountEnabled,
                label = { Text(stringResource(R.string.filter_to)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = stringResource(R.string.filter_amount_negative_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
