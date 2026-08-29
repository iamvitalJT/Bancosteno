package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.ui.components.AppDatePickerDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.atan2

private val REPORT_COLORS = listOf(
    Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFFFCA28), Color(0xFFEF5350),
    Color(0xFFAB47BC), Color(0xFF26A69A), Color(0xFFFF7043), Color(0xFF8D6E63),
    Color(0xFF78909C), Color(0xFFEC407A), Color(0xFF5C6BC0), Color(0xFF26C6DA)
)

data class ReportRow(
    val key: Int = 0,
    val label: String,
    val amount: Double,
    val percentage: Double,
    val color: Color,
    val startAngle: Float = 0f,
    val sweepAngle: Float = 0f
)

data class DetailBreakdownItem(
    val label: String,
    val amount: Double,
    val percentage: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedReportTab(
    transactions: List<Transaction>,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    currency: Currency
) {
    // Transient Filter States (Resets on App Exit)
    var mode by remember { mutableStateOf("total") } // "total", "tiempo"
    var viewBy by remember { mutableStateOf("category") } // "category", "payee", "account", "group", "tag", "month", "year"
    var typeFilter by remember { mutableStateOf("expense") } // "expense", "income", "total"
    var timeInterval by remember { mutableStateOf("month") } // "month", "year", "fortnight", "quarter", "semester", "week", "day"

    var dateFilterMode by remember { mutableStateOf("all") } // "all", "custom"
    var fromDate by remember { mutableStateOf(LocalDate.now().minusMonths(6)) }
    var toDate by remember { mutableStateOf(LocalDate.now()) }

    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    var displayMode by remember { mutableStateOf("list") } // "list", "donut", "bar"

    // Multi-Selection Excluded Keys Set
    val excludedKeys = remember { mutableStateListOf<Int>() }
    var showMultiSelectModal by remember { mutableStateOf(false) }

    // Selection States for Drill-down and Bar Highlighting
    var selectedRowForDetail by remember { mutableStateOf<ReportRow?>(null) }
    var selectedBarLabel by remember { mutableStateOf<String?>(null) }

    // Reset excluded keys when viewBy changes
    LaunchedEffect(viewBy) {
        excludedKeys.clear()
        selectedRowForDetail = null
        selectedBarLabel = null
    }

    if (showFromDatePicker) {
        AppDatePickerDialog(
            initialDate = fromDate,
            onDateSelected = { fromDate = it },
            onDismiss = { showFromDatePicker = false }
        )
    }

    if (showToDatePicker) {
        AppDatePickerDialog(
            initialDate = toDate,
            onDateSelected = { toDate = it },
            onDismiss = { showToDatePicker = false }
        )
    }

    // Filter transactions based on date, type, and excluded dimension keys
    val filteredTransactions = remember(transactions, dateFilterMode, fromDate, toDate, typeFilter, mode, viewBy, excludedKeys.toList()) {
        val fromRata = RataDieConverter.toRataDie(fromDate)
        val toRata = RataDieConverter.toRataDie(toDate)

        transactions.filter { ope ->
            val matchDate = dateFilterMode == "all" || (ope.date in fromRata..toRata)
            val matchType = if (mode == "total") {
                when (typeFilter) {
                    "expense" -> ope.amount < 0 && !ope.isTransfer
                    "income" -> ope.amount > 0 && !ope.isTransfer
                    else -> true
                }
            } else true

            val matchExcluded = when (viewBy) {
                "category" -> ope.category !in excludedKeys
                "payee" -> ope.payee !in excludedKeys
                "account" -> ope.account !in excludedKeys
                else -> true
            }

            matchDate && matchType && matchExcluded
        }
    }

    // Calculate aggregated report rows
    val reportRows = remember(filteredTransactions, mode, viewBy, categories, payees, accounts) {
        val groupingMap = mutableMapOf<String, Pair<Int, Double>>() // label -> (key, totalAmount)

        filteredTransactions.forEach { ope ->
            val (itemKey, label) = when (viewBy) {
                "category" -> {
                    val cat = categories.find { it.key == ope.category }
                    val key = cat?.key ?: 0
                    val name = cat?.getFormattedName(categories) ?: "Sin Categoría"
                    key to name
                }
                "payee" -> {
                    val pay = payees.find { it.key == ope.payee }
                    val key = pay?.key ?: 0
                    val name = pay?.name ?: "Sin Beneficiario"
                    key to name
                }
                "account" -> {
                    val acc = accounts.find { it.key == ope.account }
                    val key = acc?.key ?: 0
                    val name = acc?.name ?: "Sin Cuenta"
                    key to name
                }
                "group" -> 0 to "Grupo #${accounts.find { it.key == ope.account }?.grp ?: 0}"
                "tag" -> 0 to (if (ope.tags.isNotBlank()) ope.tags else "Sin Etiquetas")
                "month" -> {
                    val date = RataDieConverter.fromRataDie(ope.date)
                    0 to "${date.year}-${date.monthValue.toString().padStart(2, '0')}"
                }
                "year" -> 0 to RataDieConverter.fromRataDie(ope.date).year.toString()
                else -> 0 to "General"
            }

            val current = groupingMap[label] ?: (itemKey to 0.0)
            groupingMap[label] = itemKey to (current.second + abs(ope.amount))
        }

        val totalSum = groupingMap.values.sumOf { it.second }
        var currentStartAngle = 0f

        groupingMap.toList().sortedByDescending { it.second.second }.mapIndexed { index, (lbl, keyAndAmt) ->
            val amt = keyAndAmt.second
            val key = keyAndAmt.first
            val pct = if (totalSum > 0) amt / totalSum else 0.0
            val color = REPORT_COLORS[index % REPORT_COLORS.size]
            val sweep = (pct * 360f).toFloat()

            val row = ReportRow(
                key = key,
                label = lbl,
                amount = amt,
                percentage = pct,
                color = color,
                startAngle = currentStartAngle,
                sweepAngle = sweep
            )
            currentStartAngle += sweep
            row
        }
    }

    val grandTotalSum = reportRows.sumOf { it.amount }

    // Multi-Selection Dimension Modal Dialog
    if (showMultiSelectModal) {
        val (dimensionTitle, availableItems) = remember(viewBy, categories, payees, accounts) {
            when (viewBy) {
                "category" -> "Categorías" to categories.filter { it.parent == 0 }.map { it.key to it.name }
                "payee" -> "Beneficiarios" to payees.map { it.key to it.name }
                "account" -> "Cuentas" to accounts.map { it.key to it.name }
                else -> "Elementos" to emptyList()
            }
        }

        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { showMultiSelectModal = false },
            title = {
                Text(
                    text = stringResource(R.string.select_dimension_items, dimensionTitle),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { excludedKeys.clear() }) {
                            Text(stringResource(R.string.select_all))
                        }
                        TextButton(onClick = {
                            excludedKeys.clear()
                            excludedKeys.addAll(availableItems.map { it.first })
                        }) {
                            Text(stringResource(R.string.deselect_all))
                        }
                    }

                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(availableItems) { (key, name) ->
                            val isIncluded = key !in excludedKeys
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isIncluded) excludedKeys.add(key) else excludedKeys.remove(key)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 8.dp)
                            ) {
                                Checkbox(
                                    checked = isIncluded,
                                    onCheckedChange = {
                                        if (it) excludedKeys.remove(key) else excludedKeys.add(key)
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showMultiSelectModal = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    // Drill-Down Detail Dialog
    if (selectedRowForDetail != null) {
        val row = selectedRowForDetail!!
        val breakdownItems = remember(row, filteredTransactions, viewBy, categories, payees, accounts) {
            val items = mutableListOf<DetailBreakdownItem>()

            when (viewBy) {
                "category" -> {
                    // Find main category and all subcategories under it
                    val catObj = categories.find { it.key == row.key || it.name.equals(row.label.trim(), ignoreCase = true) }
                    if (catObj != null) {
                        val subCats = categories.filter { it.parent == catObj.key }
                        val subCatIds = subCats.map { it.key }.toSet()

                        val targetOps = filteredTransactions.filter { it.category == catObj.key || it.category in subCatIds }
                        val groupMap = targetOps.groupBy { ope ->
                            if (ope.category == catObj.key) "Categoría Principal (${catObj.name})"
                            else categories.find { it.key == ope.category }?.name ?: "Subcategoría"
                        }

                        val totalSubSum = targetOps.sumOf { abs(it.amount) }
                        groupMap.forEach { (subName, ops) ->
                            val amt = ops.sumOf { abs(it.amount) }
                            val pct = if (totalSubSum > 0) amt / totalSubSum else 0.0
                            items.add(DetailBreakdownItem(subName, amt, pct))
                        }
                    }
                }
                "payee" -> {
                    val payObj = payees.find { it.key == row.key || it.name.equals(row.label.trim(), ignoreCase = true) }
                    val targetOps = filteredTransactions.filter { it.payee == (payObj?.key ?: 0) }
                    val totalSum = targetOps.sumOf { abs(it.amount) }

                    targetOps.groupBy { ope ->
                        categories.find { it.key == ope.category }?.getFormattedName(categories) ?: "Sin Categoría"
                    }.forEach { (catName, ops) ->
                        val amt = ops.sumOf { abs(it.amount) }
                        val pct = if (totalSum > 0) amt / totalSum else 0.0
                        items.add(DetailBreakdownItem(catName, amt, pct))
                    }
                }
                "account" -> {
                    val accObj = accounts.find { it.key == row.key || it.name.equals(row.label.trim(), ignoreCase = true) }
                    val targetOps = filteredTransactions.filter { it.account == (accObj?.key ?: 0) }
                    val totalSum = targetOps.sumOf { abs(it.amount) }

                    targetOps.groupBy { ope ->
                        categories.find { it.key == ope.category }?.getFormattedName(categories) ?: "Sin Categoría"
                    }.forEach { (catName, ops) ->
                        val amt = ops.sumOf { abs(it.amount) }
                        val pct = if (totalSum > 0) amt / totalSum else 0.0
                        items.add(DetailBreakdownItem(catName, amt, pct))
                    }
                }
                "month", "year" -> {
                    val targetOps = filteredTransactions.filter { ope ->
                        val date = RataDieConverter.fromRataDie(ope.date)
                        val lbl = if (viewBy == "month") "${date.year}-${date.monthValue.toString().padStart(2, '0')}" else date.year.toString()
                        lbl == row.label
                    }
                    val totalSum = targetOps.sumOf { abs(it.amount) }

                    targetOps.groupBy { ope ->
                        categories.find { it.key == ope.category }?.getFormattedName(categories) ?: "Sin Categoría"
                    }.forEach { (catName, ops) ->
                        val amt = ops.sumOf { abs(it.amount) }
                        val pct = if (totalSum > 0) amt / totalSum else 0.0
                        items.add(DetailBreakdownItem(catName, amt, pct))
                    }
                }
            }

            items.sortedByDescending { it.amount }
        }

        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { selectedRowForDetail = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(row.color, shape = MaterialTheme.shapes.extraSmall)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = row.label,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                    Text(
                        text = "Importe Total: ${CurrencyFormatter.format(row.amount, currency)}",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    if (breakdownItems.isEmpty()) {
                        Text("No hay desgloses adicionales registrados.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(breakdownItems) { detail ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(text = detail.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${CurrencyFormatter.format(detail.amount, currency)} (${String.format("%.1f", detail.percentage * 100)}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { detail.percentage.toFloat() },
                                        modifier = Modifier.fillMaxWidth().height(4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedRowForDetail = null }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Controls Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mode Selector: Total vs Tiempo
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == "total",
                        onClick = { mode = "total" },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {}
                    ) {
                        Text(stringResource(R.string.mode_total))
                    }
                    SegmentedButton(
                        selected = mode == "tiempo",
                        onClick = { mode = "tiempo" },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {}
                    ) {
                        Text(stringResource(R.string.mode_time))
                    }
                }

                // View By Dimension Selector Dropdown
                var expandedViewBy by remember { mutableStateOf(false) }
                val viewByLabels = mapOf(
                    "category" to stringResource(R.string.view_by_category),
                    "payee" to stringResource(R.string.view_by_payee),
                    "account" to stringResource(R.string.view_by_account),
                    "group" to stringResource(R.string.view_by_group),
                    "tag" to stringResource(R.string.view_by_tag),
                    "month" to stringResource(R.string.view_by_month),
                    "year" to stringResource(R.string.view_by_year)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExposedDropdownMenuBox(
                        expanded = expandedViewBy,
                        onExpandedChange = { expandedViewBy = !expandedViewBy },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = viewByLabels[viewBy] ?: stringResource(R.string.view_by_category),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.view_by)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedViewBy) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedViewBy,
                            onDismissRequest = { expandedViewBy = false }
                        ) {
                            viewByLabels.forEach { (key, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl) },
                                    onClick = { viewBy = key; expandedViewBy = false }
                                )
                            }
                        }
                    }

                    // Multi-select Dimension Filter Button
                    if (viewBy in listOf("category", "payee", "account")) {
                        OutlinedButton(
                            onClick = { showMultiSelectModal = true },
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            val dimName = viewByLabels[viewBy] ?: ""
                            Text(stringResource(R.string.filter_dimension, dimName), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Mode-specific Filters: "Tipo" in Modo Total, "Intervalo" in Modo Tiempo
                if (mode == "total") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = typeFilter == "expense",
                            onClick = { typeFilter = "expense" },
                            label = { Text(stringResource(R.string.type_expense)) }
                        )
                        FilterChip(
                            selected = typeFilter == "income",
                            onClick = { typeFilter = "income" },
                            label = { Text(stringResource(R.string.type_income)) }
                        )
                        FilterChip(
                            selected = typeFilter == "total",
                            onClick = { typeFilter = "total" },
                            label = { Text(stringResource(R.string.total_global)) }
                        )
                    }
                } else {
                    // Modo Tiempo: Interval Selector
                    var expandedInterval by remember { mutableStateOf(false) }
                    val intervalLabels = mapOf(
                        "month" to stringResource(R.string.interval_month),
                        "year" to stringResource(R.string.interval_year),
                        "fortnight" to stringResource(R.string.interval_fortnight),
                        "quarter" to stringResource(R.string.interval_quarter),
                        "semester" to stringResource(R.string.interval_semester),
                        "week" to stringResource(R.string.interval_week),
                        "day" to stringResource(R.string.interval_day)
                    )

                    ExposedDropdownMenuBox(
                        expanded = expandedInterval,
                        onExpandedChange = { expandedInterval = !expandedInterval }
                    ) {
                        OutlinedTextField(
                            value = intervalLabels[timeInterval] ?: stringResource(R.string.interval_month),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.time_interval)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedInterval) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedInterval,
                            onDismissRequest = { expandedInterval = false }
                        ) {
                            intervalLabels.forEach { (key, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl) },
                                    onClick = { timeInterval = key; expandedInterval = false }
                                )
                            }
                        }
                    }
                }

                // Custom Date Range Filters with DatePickers
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = dateFilterMode == "all",
                        onClick = { dateFilterMode = "all" },
                        label = { Text(stringResource(R.string.time_all)) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = dateFilterMode == "custom",
                        onClick = { dateFilterMode = "custom" },
                        label = { Text(stringResource(R.string.custom_range)) }
                    )
                }

                if (dateFilterMode == "custom") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showFromDatePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.date_from_prefix, fromDate.format(DateTimeFormatter.ISO_LOCAL_DATE)))
                        }
                        OutlinedButton(
                            onClick = { showToDatePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.date_to_prefix, toDate.format(DateTimeFormatter.ISO_LOCAL_DATE)))
                        }
                    }
                }

                // Display Mode Segmented Buttons: Lista, Dona, Barras
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = displayMode == "list",
                        onClick = { displayMode = "list" },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = {}
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.view_list), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    SegmentedButton(
                        selected = displayMode == "donut",
                        onClick = { displayMode = "donut" },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = {}
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PieChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.view_donut), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    SegmentedButton(
                        selected = displayMode == "bar",
                        onClick = { displayMode = "bar" },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        icon = {}
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.view_bar), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Dynamic Display Rendering based on Display Mode
        when (displayMode) {
            "donut" -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (reportRows.isNotEmpty()) {
                        Canvas(
                            modifier = Modifier
                                .size(170.dp)
                                .pointerInput(reportRows) {
                                    detectTapGestures { offset ->
                                        val centerX = size.width / 2f
                                        val centerY = size.height / 2f
                                        val dx = offset.x - centerX
                                        val dy = offset.y - centerY
                                        var touchAngle = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 450f) % 360f

                                        val clickedSlice = reportRows.find { slice ->
                                            val endAngle = slice.startAngle + slice.sweepAngle
                                            if (endAngle > 360f) {
                                                touchAngle >= slice.startAngle || touchAngle <= (endAngle % 360f)
                                            } else {
                                                touchAngle in slice.startAngle..endAngle
                                            }
                                        }
                                        if (clickedSlice != null) {
                                            selectedRowForDetail = clickedSlice
                                        }
                                    }
                                }
                        ) {
                            val strokeWidth = 28.dp.toPx()

                            reportRows.forEach { slice ->
                                drawArc(
                                    color = slice.color,
                                    startAngle = slice.startAngle - 90f,
                                    sweepAngle = slice.sweepAngle,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = stringResource(R.string.total_global), style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = CurrencyFormatter.format(grandTotalSum, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            "bar" -> {
                val maxAmt = reportRows.maxOfOrNull { it.amount } ?: 1.0
                Column(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp)
                            .pointerInput(reportRows) {
                                detectTapGestures { offset ->
                                    val barWidth = (size.width / (reportRows.size.coerceAtLeast(1) * 1.5f))
                                    reportRows.forEachIndexed { i, slice ->
                                        val xStart = i * (barWidth * 1.5f)
                                        val xEnd = xStart + barWidth * 1.5f
                                        if (offset.x in xStart..xEnd) {
                                            selectedBarLabel = if (selectedBarLabel == slice.label) null else slice.label
                                        }
                                    }
                                }
                            }
                    ) {
                        val barWidth = (size.width / (reportRows.size.coerceAtLeast(1) * 1.5f))

                        // Draw Y-axis reference grid lines
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.2f),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.2f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.2f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Draw bars
                        reportRows.forEachIndexed { i, slice ->
                            val barHeight = ((slice.amount / maxAmt) * size.height).toFloat()
                            val x = i * (barWidth * 1.5f) + barWidth * 0.25f
                            val y = size.height - barHeight

                            val isSelected = selectedBarLabel == slice.label
                            val barAlpha = if (selectedBarLabel == null || isSelected) 1f else 0.35f

                            drawRect(
                                color = slice.color.copy(alpha = barAlpha),
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight)
                            )

                            if (isSelected) {
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        // List View of Items
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(reportRows) { row ->
                val isBarSelected = displayMode == "bar" && selectedBarLabel == row.label

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (displayMode == "bar") {
                                selectedBarLabel = if (selectedBarLabel == row.label) null else row.label
                            } else {
                                selectedRowForDetail = row
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isBarSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(row.color, shape = MaterialTheme.shapes.extraSmall)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = row.label,
                                    fontWeight = if (isBarSelected) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = "${CurrencyFormatter.format(row.amount, currency)} (${String.format("%.1f", row.percentage * 100)}%)",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { row.percentage.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }
                }
            }
        }
    }
}
