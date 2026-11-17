package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun RemindersTab(
    transactions: List<Transaction> = emptyList(),
    accounts: List<Account> = emptyList(),
    categories: List<Category> = emptyList(),
    payees: List<Payee> = emptyList(),
    currency: Currency = Currency(),
    onEditTransaction: (Transaction) -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(id = LucideIcons.Handshake),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = stringResource(R.string.coming_soon),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
