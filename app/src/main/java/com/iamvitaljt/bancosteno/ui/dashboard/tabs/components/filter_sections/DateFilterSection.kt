package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.model.DateIntervalType
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.ui.components.AppDatePickerDialog
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFilterSection(
    state: TransactionFilterState,
    onStateChange: (TransactionFilterState) -> Unit
) {
    val intervalOptions = listOf(
        DateIntervalType.TODAY to stringResource(R.string.filter_today),
        DateIntervalType.YESTERDAY to stringResource(R.string.filter_yesterday),
        DateIntervalType.THIS_WEEK to stringResource(R.string.filter_this_week),
        DateIntervalType.THIS_FORTNIGHT to stringResource(R.string.filter_this_fortnight),
        DateIntervalType.THIS_MONTH to stringResource(R.string.filter_this_month),
        DateIntervalType.THIS_QUARTER to stringResource(R.string.filter_this_quarter),
        DateIntervalType.THIS_SEMESTER to stringResource(R.string.filter_this_semester),
        DateIntervalType.THIS_YEAR to stringResource(R.string.filter_this_year),
        DateIntervalType.LAST_WEEK to stringResource(R.string.filter_last_week),
        DateIntervalType.LAST_FORTNIGHT to stringResource(R.string.filter_last_fortnight),
        DateIntervalType.LAST_MONTH to stringResource(R.string.filter_last_month),
        DateIntervalType.LAST_QUARTER to stringResource(R.string.filter_last_quarter),
        DateIntervalType.LAST_SEMESTER to stringResource(R.string.filter_last_semester),
        DateIntervalType.LAST_YEAR to stringResource(R.string.filter_last_year),
        DateIntervalType.CUSTOM to stringResource(R.string.filter_custom)
    )

    var expandedInterval by remember { mutableStateOf(false) }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    if (showFromPicker) {
        AppDatePickerDialog(
            initialDate = state.customDateFrom ?: LocalDate.now(),
            onDateSelected = { onStateChange(state.copy(customDateFrom = it)) },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        AppDatePickerDialog(
            initialDate = state.customDateTo ?: LocalDate.now(),
            onDateSelected = { onStateChange(state.copy(customDateTo = it)) },
            onDismiss = { showToPicker = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(
            expanded = expandedInterval,
            onExpandedChange = { if (state.dateEnabled) expandedInterval = !expandedInterval }
        ) {
            OutlinedTextField(
                value = intervalOptions.find { it.first == state.dateInterval }?.second ?: stringResource(R.string.filter_this_month),
                onValueChange = {},
                readOnly = true,
                enabled = state.dateEnabled,
                label = { Text(stringResource(R.string.filter_interval)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedInterval) },
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = expandedInterval,
                onDismissRequest = { expandedInterval = false }
            ) {
                intervalOptions.forEach { (type, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onStateChange(state.copy(dateInterval = type))
                            expandedInterval = false
                        }
                    )
                }
            }
        }

        if (state.dateInterval == DateIntervalType.CUSTOM) {
            val selectStr = stringResource(R.string.select_date)
            val fromStr = stringResource(R.string.filter_from)
            val toStr = stringResource(R.string.filter_to)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = state.dateEnabled,
                    onClick = { showFromPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "$fromStr ${state.customDateFrom?.toString() ?: selectStr}")
                }
                OutlinedButton(
                    enabled = state.dateEnabled,
                    onClick = { showToPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "$toStr ${state.customDateTo?.toString() ?: selectStr}")
                }
            }
        }
    }
}
