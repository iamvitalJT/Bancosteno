package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Currency
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import com.iamvitaljt.bancosteno.ui.theme.LocalColorblindMode
import com.iamvitaljt.bancosteno.ui.theme.DaltonicCategoryColors
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.atan2

private val CHART_COLORS = listOf(
    Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFFFCA28), Color(0xFFEF5350),
    Color(0xFFAB47BC), Color(0xFF26A69A), Color(0xFFFF7043), Color(0xFF8D6E63),
    Color(0xFF78909C), Color(0xFFEC407A), Color(0xFF5C6BC0), Color(0xFF26C6DA)
)

data class ChartSlice(
    val category: Category,
    val amount: Double,
    val percentage: Double,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TotalChartTab(
    categories: List<Category>,
    payees: List<Payee> = emptyList(),
    accounts: List<Account> = emptyList(),
    transactions: List<Transaction>,
    currency: Currency,
    selectedInterval: String,
    includeReminders: Boolean = false,
    onIntervalChange: (String) -> Unit,
    onIncludeRemindersChange: (Boolean) -> Unit = {}
) {
    var chartType by remember { mutableStateOf("expense") } // "total", "expense", "income"
    var chartGroupByMode by remember { mutableStateOf("category") } // "category", "payee", "account"
    var showFilterModal by remember { mutableStateOf(false) }
    var selectedParentCategory by remember { mutableStateOf<Category?>(null) }
    val isColorblind = LocalColorblindMode.current

    // Date and Reminder filtering based on selectedInterval and includeReminders
    val filteredTransactions = remember(transactions, selectedInterval, includeReminders) {
        val today = LocalDate.now()
        val (minRata, maxRata) = when (selectedInterval) {
            "today" -> {
                val rata = RataDieConverter.toRataDie(today)
                rata to rata
            }
            "yesterday" -> {
                val rata = RataDieConverter.toRataDie(today.minusDays(1))
                rata to rata
            }
            "this_week" -> {
                val startOfWeek = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                RataDieConverter.toRataDie(startOfWeek) to Long.MAX_VALUE
            }
            "this_fortnight" -> {
                val startOfFortnight = if (today.dayOfMonth <= 15) today.withDayOfMonth(1) else today.withDayOfMonth(16)
                RataDieConverter.toRataDie(startOfFortnight) to Long.MAX_VALUE
            }
            "this_month" -> {
                val startOfMonth = today.withDayOfMonth(1)
                RataDieConverter.toRataDie(startOfMonth) to Long.MAX_VALUE
            }
            "this_quarter" -> {
                val quarterMonth = ((today.monthValue - 1) / 3) * 3 + 1
                val startOfQuarter = LocalDate.of(today.year, quarterMonth, 1)
                RataDieConverter.toRataDie(startOfQuarter) to Long.MAX_VALUE
            }
            "this_semester" -> {
                val semesterMonth = if (today.monthValue <= 6) 1 else 7
                val startOfSemester = LocalDate.of(today.year, semesterMonth, 1)
                RataDieConverter.toRataDie(startOfSemester) to Long.MAX_VALUE
            }
            "this_year" -> {
                val startOfYear = LocalDate.of(today.year, 1, 1)
                RataDieConverter.toRataDie(startOfYear) to Long.MAX_VALUE
            }
            "week" -> RataDieConverter.toRataDie(today.minusWeeks(1)) to Long.MAX_VALUE
            "fortnight" -> RataDieConverter.toRataDie(today.minusDays(15)) to Long.MAX_VALUE
            "month" -> RataDieConverter.toRataDie(today.minusMonths(1)) to Long.MAX_VALUE
            "quarter" -> RataDieConverter.toRataDie(today.minusMonths(3)) to Long.MAX_VALUE
            "semester" -> RataDieConverter.toRataDie(today.minusMonths(6)) to Long.MAX_VALUE
            "year" -> RataDieConverter.toRataDie(today.minusYears(1)) to Long.MAX_VALUE
            else -> 0L to Long.MAX_VALUE
        }
        transactions.filter { ope ->
            if (!includeReminders && ope.hasReminder) return@filter false
            if (minRata == 0L && maxRata == Long.MAX_VALUE) true else ope.date in minRata..maxRata
        }
    }

    // Main Data Calculation based on chartGroupByMode
    val rootSlices = remember(categories, payees, accounts, filteredTransactions, chartType, chartGroupByMode, isColorblind) {
        val totals = mutableMapOf<Int, Double>()

        filteredTransactions.forEach { ope ->
            val isMatchingType = when (chartType) {
                "total" -> true
                "expense" -> ope.amount < 0
                "income" -> ope.amount > 0
                else -> true
            }

            if (isMatchingType) {
                val valToAdd = if (chartType == "total") ope.amount else abs(ope.amount)
                when (chartGroupByMode) {
                    "payee" -> {
                        if (ope.payee != 0) {
                            totals[ope.payee] = (totals[ope.payee] ?: 0.0) + valToAdd
                        }
                    }
                    "account" -> {
                        if (ope.account != 0) {
                            totals[ope.account] = (totals[ope.account] ?: 0.0) + valToAdd
                        }
                    }
                    else -> {
                        if (ope.category != 0) {
                            val cat = categories.find { it.key == ope.category }
                            if (cat != null) {
                                val rootKey = if (cat.parent != 0) cat.parent else cat.key
                                totals[rootKey] = (totals[rootKey] ?: 0.0) + valToAdd
                            }
                        }
                    }
                }
            }
        }

        val totalMagnitudeSum = totals.values.sumOf { abs(it) }
        val sortedList = totals.toList().sortedByDescending { abs(it.second) }
        val colorPalette = if (isColorblind) DaltonicCategoryColors else CHART_COLORS

        sortedList.mapIndexed { index, (itemId, amt) ->
            val catObj = when (chartGroupByMode) {
                "payee" -> {
                    val p = payees.find { it.key == itemId }
                    Category(key = itemId, name = p?.name ?: "Beneficiario #$itemId")
                }
                "account" -> {
                    val a = accounts.find { it.key == itemId }
                    Category(key = itemId, name = a?.name ?: "Cuenta #$itemId")
                }
                else -> {
                    categories.find { it.key == itemId } ?: Category(key = itemId, name = "Cat #$itemId")
                }
            }
            val pct = if (totalMagnitudeSum > 0) abs(amt) / totalMagnitudeSum else 0.0
            val color = colorPalette[index % colorPalette.size]
            ChartSlice(catObj, amt, pct, color)
        }
    }

    // Subcategories Data Calculation when selectedParentCategory != null and chartGroupByMode == "category"
    val subSlices = remember(categories, filteredTransactions, chartType, selectedParentCategory, chartGroupByMode, isColorblind) {
        if (selectedParentCategory == null || chartGroupByMode != "category") emptyList()
        else {
            val parentId = selectedParentCategory!!.key
            val subTotals = mutableMapOf<Int, Double>()
            var directParentAmount = 0.0

            filteredTransactions.forEach { ope ->
                val isMatchingType = when (chartType) {
                    "total" -> true
                    "expense" -> ope.amount < 0
                    "income" -> ope.amount > 0
                    else -> true
                }
                if (isMatchingType) {
                    val valToAdd = if (chartType == "total") ope.amount else abs(ope.amount)
                    if (ope.category == parentId) {
                        directParentAmount += valToAdd
                    } else {
                        val cat = categories.find { it.key == ope.category }
                        if (cat?.parent == parentId) {
                            subTotals[cat.key] = (subTotals[cat.key] ?: 0.0) + valToAdd
                        }
                    }
                }
            }

            if (directParentAmount != 0.0) {
                subTotals[parentId] = directParentAmount
            }

            val totalSubMagnitudeSum = subTotals.values.sumOf { abs(it) }
            val sortedList = subTotals.toList().sortedByDescending { abs(it.second) }
            val colorPalette = if (isColorblind) DaltonicCategoryColors else CHART_COLORS

            sortedList.mapIndexed { index, (catId, amt) ->
                val catObj = categories.find { it.key == catId } ?: Category(key = catId, name = "General")
                val pct = if (totalSubMagnitudeSum > 0) abs(amt) / totalSubMagnitudeSum else 0.0
                val color = colorPalette[index % colorPalette.size]
                ChartSlice(catObj, amt, pct, color)
            }
        }
    }

    val currentSlices = if (selectedParentCategory != null && chartGroupByMode == "category") subSlices else rootSlices
    val totalAmountSum = currentSlices.sumOf { it.amount }

    val intervalOptions = mapOf(
        "all" to "Todo el tiempo",
        "today" to stringResource(R.string.filter_today),
        "yesterday" to stringResource(R.string.filter_yesterday),
        "this_week" to stringResource(R.string.filter_this_week),
        "this_fortnight" to stringResource(R.string.filter_this_fortnight),
        "this_month" to stringResource(R.string.filter_this_month),
        "this_quarter" to stringResource(R.string.filter_this_quarter),
        "this_semester" to stringResource(R.string.filter_this_semester),
        "this_year" to stringResource(R.string.filter_this_year),
        "week" to "Última semana",
        "fortnight" to "Última quincena",
        "month" to "Último mes",
        "quarter" to "Último trimestre",
        "semester" to "Último semestre",
        "year" to "Último año"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Filter Row: Total/Expense/Income Chips + Filter Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                FilterChip(
                    selected = chartType == "expense",
                    onClick = {
                        chartType = "expense"
                        selectedParentCategory = null
                    },
                    label = { Text(stringResource(R.string.type_expense)) }
                )
                Spacer(modifier = Modifier.width(4.dp))
                FilterChip(
                    selected = chartType == "income",
                    onClick = {
                        chartType = "income"
                        selectedParentCategory = null
                    },
                    label = { Text(stringResource(R.string.type_income)) }
                )
                Spacer(modifier = Modifier.width(4.dp))
                FilterChip(
                    selected = chartType == "total",
                    onClick = {
                        chartType = "total"
                        selectedParentCategory = null
                    },
                    label = { Text(stringResource(R.string.type_total)) }
                )
            }

            // Filter Button
            OutlinedButton(
                onClick = { showFilterModal = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(painter = painterResource(id = LucideIcons.ListFilter), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.filter_button))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Level 2 Header with Back Button (only for Category mode)
        if (selectedParentCategory != null && chartGroupByMode == "category") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                IconButton(onClick = { selectedParentCategory = null }) {
                    Icon(painter = painterResource(id = LucideIcons.ChevronLeft), contentDescription = "Volver")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Subcategorías de: ${selectedParentCategory!!.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Donut Chart Canvas with Direct Touch Detection
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            if (currentSlices.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .size(180.dp)
                        .pointerInput(currentSlices) {
                            detectTapGestures { tapOffset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dx = tapOffset.x - center.x
                                val dy = tapOffset.y - center.y
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                if (angle < 0) angle += 360f

                                // Angle starts at -90deg (12 o'clock position = 270deg in standard space)
                                var currentStart = 270f
                                for (slice in currentSlices) {
                                    val sweep = (slice.percentage * 360f).toFloat()
                                    val end = (currentStart + sweep) % 360f

                                    val isHit = if (currentStart < end) {
                                        angle >= currentStart && angle <= end
                                    } else {
                                        angle >= currentStart || angle <= end
                                    }

                                    if (isHit) {
                                        if (selectedParentCategory == null && chartGroupByMode == "category") {
                                            selectedParentCategory = slice.category
                                        }
                                        break
                                    }
                                    currentStart = end
                                }
                            }
                        }
                ) {
                    var startAngle = -90f
                    val strokeWidth = 32.dp.toPx()

                    currentSlices.forEach { slice ->
                        val sweepAngle = (slice.percentage * 360f).toFloat()
                        val drawnSweep = if (isColorblind && currentSlices.size > 1) {
                            (sweepAngle - 2f).coerceAtLeast(0.5f)
                        } else {
                            sweepAngle
                        }
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = drawnSweep,
                            useCenter = false,
                            style = Stroke(width = strokeWidth)
                        )
                        startAngle += sweepAngle
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (selectedParentCategory != null) selectedParentCategory!!.name else (when (chartType) {
                        "total" -> stringResource(R.string.type_total)
                        "expense" -> stringResource(R.string.type_expense)
                        else -> stringResource(R.string.type_income)
                    }),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = CurrencyFormatter.format(totalAmountSum, currency),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Breakdown Cards List
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(currentSlices) { slice ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (selectedParentCategory == null && chartGroupByMode == "category") {
                                selectedParentCategory = slice.category
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(slice.color, shape = MaterialTheme.shapes.extraSmall)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = slice.category.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (selectedParentCategory == null && chartGroupByMode == "category") {
                                    Text(
                                        text = "Toca para ver subcategorías",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(slice.amount, currency),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${String.format("%.1f", slice.percentage * 100)}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter Options Modal Dialog
    if (showFilterModal) {
        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { showFilterModal = false },
            title = {
                Text(
                    text = stringResource(R.string.filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Intervalo de tiempo
                    Text(
                        text = stringResource(R.string.filter_interval),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    var expandedInterval by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expandedInterval,
                        onExpandedChange = { expandedInterval = !expandedInterval }
                    ) {
                        OutlinedTextField(
                            value = intervalOptions[selectedInterval] ?: "Todo el tiempo",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedInterval) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedInterval,
                            onDismissRequest = { expandedInterval = false }
                        ) {
                            intervalOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        onIntervalChange(key)
                                        expandedInterval = false
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    // Section 1.5: Incluir Recordar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onIncludeRemindersChange(!includeReminders) }
                    ) {
                        Checkbox(
                            checked = includeReminders,
                            onCheckedChange = { onIncludeRemindersChange(it) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(id = LucideIcons.Bell),
                            contentDescription = null,
                            tint = Color(0xFFFFC107)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.filter_include_reminders),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    HorizontalDivider()

                    // Section 2: Agrupar por:
                    Text(
                        text = stringResource(R.string.filter_order_by),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chartGroupByMode = "category"
                                selectedParentCategory = null
                            }
                    ) {
                        RadioButton(
                            selected = chartGroupByMode == "category",
                            onClick = {
                                chartGroupByMode = "category"
                                selectedParentCategory = null
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_group_by_category))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chartGroupByMode = "payee"
                                selectedParentCategory = null
                            }
                    ) {
                        RadioButton(
                            selected = chartGroupByMode == "payee",
                            onClick = {
                                chartGroupByMode = "payee"
                                selectedParentCategory = null
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_group_by_payee))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chartGroupByMode = "account"
                                selectedParentCategory = null
                            }
                    ) {
                        RadioButton(
                            selected = chartGroupByMode == "account",
                            onClick = {
                                chartGroupByMode = "account"
                                selectedParentCategory = null
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_group_by_account))
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterModal = false }) {
                    Text(text = stringResource(R.string.accept))
                }
            }
        )
    }
}
