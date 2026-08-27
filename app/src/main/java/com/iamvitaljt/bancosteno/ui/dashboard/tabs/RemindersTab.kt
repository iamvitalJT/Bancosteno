package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter

@Composable
fun RemindersTab(
    transactions: List<Transaction>,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    currency: Currency,
    onEditTransaction: (Transaction) -> Unit = {}
) {
    val reminderTransactions = remember(transactions) {
        transactions.filter { it.hasReminder }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.tab_reminders),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(reminderTransactions) { ope ->
                val accName = accounts.find { it.key == ope.account }?.name ?: ""
                val catName = categories.find { it.key == ope.category }?.name ?: ""
                val payeeName = payees.find { it.key == ope.payee }?.name ?: ""
                val dateStr = RataDieConverter.fromRataDie(ope.date).toString()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditTransaction(ope) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = dateStr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (payeeName.isNotEmpty()) payeeName else catName,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(text = "$accName • $catName", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = CurrencyFormatter.format(ope.amount, currency),
                            fontWeight = FontWeight.Bold,
                            color = if (ope.amount < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
