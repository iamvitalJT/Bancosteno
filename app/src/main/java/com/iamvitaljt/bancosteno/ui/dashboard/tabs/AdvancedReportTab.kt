package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import com.iamvitaljt.bancosteno.ui.theme.LocalColorblindMode
import com.iamvitaljt.bancosteno.ui.theme.DaltonicCategoryColors
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.model.DateIntervalType
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.ui.components.AppDatePickerDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.atan2

private fun getIntervalDateRange(
    interval: String,
    fromDate: LocalDate,
    toDate: LocalDate
): Pair<LocalDate, LocalDate>? {
    val now = LocalDate.now()
    return when (interval) {
        "all" -> null
        "today" -> now to now
        "yesterday" -> now.minusDays(1) to now.minusDays(1)
        "this_week" -> {
            val start = now.with(java.time.DayOfWeek.MONDAY)
            val end = now.with(java.time.DayOfWeek.SUNDAY)
            start to end
        }
        "this_fortnight" -> {
            if (now.dayOfMonth <= 15) {
                now.withDayOfMonth(1) to now.withDayOfMonth(15)
            } else {
                now.withDayOfMonth(16) to now.withDayOfMonth(now.lengthOfMonth())
            }
        }
        "this_month" -> {
            now.withDayOfMonth(1) to now.withDayOfMonth(now.lengthOfMonth())
        }
        "this_quarter" -> {
            val qStartMonth = ((now.monthValue - 1) / 3) * 3 + 1
            val start = now.withMonth(qStartMonth).withDayOfMonth(1)
            val endMonth = start.plusMonths(2)
            val end = endMonth.withDayOfMonth(endMonth.lengthOfMonth())
            start to end
        }
        "this_semester" -> {
            val semStartMonth = if (now.monthValue <= 6) 1 else 7
            val start = now.withMonth(semStartMonth).withDayOfMonth(1)
            val endMonth = start.plusMonths(5)
            val end = endMonth.withDayOfMonth(endMonth.lengthOfMonth())
            start to end
        }
        "this_year" -> {
            now.withMonth(1).withDayOfMonth(1) to now.withMonth(12).withDayOfMonth(31)
        }
        "last_week" -> {
            val startThisWeek = now.with(java.time.DayOfWeek.MONDAY)
            val start = startThisWeek.minusWeeks(1)
            val end = start.plusDays(6)
            start to end
        }
        "last_fortnight" -> {
            if (now.dayOfMonth <= 15) {
                val prevMonth = now.minusMonths(1)
                prevMonth.withDayOfMonth(16) to prevMonth.withDayOfMonth(prevMonth.lengthOfMonth())
            } else {
                now.withDayOfMonth(1) to now.withDayOfMonth(15)
            }
        }
        "last_month" -> {
            val prevMonth = now.minusMonths(1)
            prevMonth.withDayOfMonth(1) to prevMonth.withDayOfMonth(prevMonth.lengthOfMonth())
        }
        "last_quarter" -> {
            val qStartMonth = ((now.monthValue - 1) / 3) * 3 + 1
            val thisQStart = now.withMonth(qStartMonth).withDayOfMonth(1)
            val start = thisQStart.minusMonths(3)
            val end = thisQStart.minusDays(1)
            start to end
        }
        "last_semester" -> {
            val semStartMonth = if (now.monthValue <= 6) 1 else 7
            val thisSemStart = now.withMonth(semStartMonth).withDayOfMonth(1)
            val start = thisSemStart.minusMonths(6)
            val end = thisSemStart.minusDays(1)
            start to end
        }
        "last_year" -> {
            val prevYear = now.minusYears(1)
            prevYear.withMonth(1).withDayOfMonth(1) to prevYear.withMonth(12).withDayOfMonth(31)
        }
        "custom" -> fromDate to toDate
        else -> null
    }
}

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
    val percentage: Double,
    val isMainCategory: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedReportTab(
    transactions: List<Transaction>,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    currency: Currency,
    onNavigateToTransactions: ((filterState: TransactionFilterState, accountKey: Int?) -> Unit)? = null
) {
    val isColorblind = LocalColorblindMode.current
    val focusManager = LocalFocusManager.current

    // Transient Filter States (Resets on App Exit)
    var mode by remember { mutableStateOf("total") } // "total", "tiempo"
    var viewBy by remember { mutableStateOf("category") } // "category", "payee", "account", "group", "tag", "month", "year"
    var typeFilter by remember { mutableStateOf("expense") } // "expense", "income", "total"
    var timeInterval by remember { mutableStateOf("this_month") }

    var dateFilterMode by remember { mutableStateOf("all") } // "all", "custom"
    var fromDate by remember { mutableStateOf(LocalDate.now()) }
    var toDate by remember { mutableStateOf(LocalDate.now()) }

    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    var displayMode by remember { mutableStateOf("list") } // "list", "donut", "bar"
    var showSubcategoriesIndividually by remember { mutableStateOf(false) }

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
    val filteredTransactions = remember(transactions, dateFilterMode, fromDate, toDate, typeFilter, mode, viewBy, timeInterval, categories, excludedKeys.toList()) {
        val dateRange = if (mode == "total") {
            if (dateFilterMode == "all") null else (fromDate to toDate)
        } else {
            getIntervalDateRange(timeInterval, fromDate, toDate)
        }

        val fromRata = dateRange?.first?.let { RataDieConverter.toRataDie(it) }
        val toRata = dateRange?.second?.let { RataDieConverter.toRataDie(it) }

        transactions.filter { ope ->
            val matchDate = if (fromRata != null && toRata != null) {
                ope.date in fromRata..toRata
            } else true

            val matchType = when (typeFilter) {
                "expense" -> ope.amount < 0 && !ope.isTransfer
                "income" -> ope.amount > 0 && !ope.isTransfer
                else -> true
            }

            val matchExcluded = when (viewBy) {
                "category" -> {
                    val cat = categories.find { it.key == ope.category }
                    val isCatExcluded = ope.category in excludedKeys
                    val isParentExcluded = cat != null && cat.parent != 0 && cat.parent in excludedKeys
                    !isCatExcluded && !isParentExcluded
                }
                "payee" -> ope.payee !in excludedKeys
                "account" -> ope.account !in excludedKeys
                else -> true
            }

            matchDate && matchType && matchExcluded
        }
    }

    // Calculate aggregated report rows
    val uncategorizedStr = stringResource(R.string.uncategorized)
    val unassignedPayeeStr = stringResource(R.string.unassigned_payee)
    val unassignedAccountStr = stringResource(R.string.unassigned_account_alt)
    val unassignedTagsStr = stringResource(R.string.unassigned_tags)

    val reportRows = remember(filteredTransactions, mode, viewBy, typeFilter, showSubcategoriesIndividually, categories, payees, accounts, uncategorizedStr, unassignedPayeeStr, unassignedAccountStr, unassignedTagsStr, isColorblind) {
        val groupingMap = mutableMapOf<Pair<Int, String>, Double>() // (itemKey, label) -> totalAmount

        filteredTransactions.forEach { ope ->
            val (itemKey, label) = when (viewBy) {
                "category" -> {
                    val cat = categories.find { it.key == ope.category }
                    if (showSubcategoriesIndividually) {
                        val key = cat?.key ?: 0
                        val name = cat?.name ?: uncategorizedStr
                        key to name
                    } else {
                        if (cat != null && cat.parent != 0) {
                            val parentCat = categories.find { it.key == cat.parent }
                            val key = parentCat?.key ?: cat.key
                            val name = parentCat?.name ?: cat.name
                            key to name
                        } else {
                            val key = cat?.key ?: 0
                            val name = cat?.name ?: uncategorizedStr
                            key to name
                        }
                    }
                }
                "payee" -> {
                    val pay = payees.find { it.key == ope.payee }
                    val key = pay?.key ?: 0
                    val name = pay?.name ?: unassignedPayeeStr
                    key to name
                }
                "account" -> {
                    val acc = accounts.find { it.key == ope.account }
                    val key = acc?.key ?: 0
                    val name = acc?.name ?: unassignedAccountStr
                    key to name
                }
                "group" -> 0 to "Grupo #${accounts.find { it.key == ope.account }?.grp ?: 0}"
                "tag" -> 0 to (if (ope.tags.isNotBlank()) ope.tags else unassignedTagsStr)
                "month" -> {
                    val date = RataDieConverter.fromRataDie(ope.date)
                    0 to "${date.year}-${date.monthValue.toString().padStart(2, '0')}"
                }
                "year" -> 0 to RataDieConverter.fromRataDie(ope.date).year.toString()
                else -> 0 to "General"
            }

            val valToAdd = if (typeFilter == "total") ope.amount else abs(ope.amount)
            val current = groupingMap[itemKey to label] ?: 0.0
            groupingMap[itemKey to label] = current + valToAdd
        }

        val totalMagnitudeSum = groupingMap.values.sumOf { abs(it) }
        var currentStartAngle = 0f

        val colorPalette = if (isColorblind) DaltonicCategoryColors else REPORT_COLORS

        groupingMap.toList().sortedByDescending { abs(it.second) }.mapIndexed { index, (keyAndLbl, amt) ->
            val (key, lbl) = keyAndLbl
            val pct = if (totalMagnitudeSum > 0) abs(amt) / totalMagnitudeSum else 0.0
            val color = colorPalette[index % colorPalette.size]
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
        val catStr = stringResource(R.string.category)
        val payStr = stringResource(R.string.payee)
        val accStr = stringResource(R.string.account)
        val itemsStr = stringResource(R.string.filter_items)
        val (dimensionTitle, availableItems) = remember(viewBy, categories, payees, accounts, catStr, payStr, accStr, itemsStr) {
            when (viewBy) {
                "category" -> catStr to categories.map { it.key to it.getFormattedName(categories) }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.second })
                "payee" -> payStr to payees.map { it.key to it.name }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.second })
                "account" -> accStr to accounts.map { it.key to it.name }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.second })
                else -> itemsStr to emptyList()
            }
        }

        val onToggleMainCategory = { parentKey: Int, subKeys: List<Int>, currentState: ToggleableState ->
            val shouldEnable = currentState == ToggleableState.Off
            val allKeys = listOf(parentKey) + subKeys
            if (shouldEnable) {
                excludedKeys.removeAll(allKeys.toSet())
            } else {
                allKeys.forEach { k ->
                    if (k !in excludedKeys) excludedKeys.add(k)
                }
            }
        }

        val onToggleItem = { key: Int, include: Boolean ->
            if (viewBy == "category") {
                val catObj = categories.find { it.key == key }
                if (catObj != null && catObj.parent != 0) {
                    val parentKey = catObj.parent
                    val siblingKeys = categories.filter { it.parent == parentKey }.map { it.key }
                    if (include) {
                        excludedKeys.remove(key)
                        excludedKeys.remove(parentKey)
                    } else {
                        if (key !in excludedKeys) excludedKeys.add(key)
                        val allSiblingsExcluded = siblingKeys.all { it in excludedKeys }
                        if (allSiblingsExcluded && parentKey !in excludedKeys) {
                            excludedKeys.add(parentKey)
                        }
                    }
                } else {
                    val subCatKeys = if (catObj != null) categories.filter { it.parent == catObj.key }.map { it.key } else emptyList()
                    val allKeys = listOf(key) + subCatKeys
                    if (include) {
                        excludedKeys.removeAll(allKeys.toSet())
                    } else {
                        allKeys.forEach { k ->
                            if (k !in excludedKeys) excludedKeys.add(k)
                        }
                    }
                }
            } else {
                if (include) excludedKeys.remove(key) else if (key !in excludedKeys) excludedKeys.add(key)
            }
        }

        var itemSearchQuery by remember { mutableStateOf("") }
        val filteredAvailableItems = remember(availableItems, itemSearchQuery) {
            val q = itemSearchQuery.trim().lowercase()
            if (q.isEmpty()) availableItems else availableItems.filter { it.second.lowercase().contains(q) }
        }

        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = {
                showMultiSelectModal = false
                itemSearchQuery = ""
            },
            title = {
                Text(
                    text = stringResource(R.string.select_dimension_items, dimensionTitle),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { focusManager.clearFocus() }
                        }
                ) {
                    // Search bar at top with 'X' clear button
                    OutlinedTextField(
                        value = itemSearchQuery,
                        onValueChange = { itemSearchQuery = it },
                        placeholder = { Text(stringResource(R.string.search)) },
                        singleLine = true,
                        leadingIcon = {
                            Icon(painter = painterResource(id = LucideIcons.Search), contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (itemSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { itemSearchQuery = "" }) {
                                    Icon(
                                        painter = painterResource(id = LucideIcons.X),
                                        contentDescription = "Borrar",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { excludedKeys.clear() }) {
                            Text(stringResource(R.string.select_all))
                        }
                        TextButton(onClick = {
                            excludedKeys.clear()
                            if (viewBy == "category") {
                                excludedKeys.addAll(categories.map { it.key })
                            } else {
                                excludedKeys.addAll(availableItems.map { it.first })
                            }
                        }) {
                            Text(stringResource(R.string.deselect_all))
                        }
                    }

                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredAvailableItems) { (key, name) ->
                            val catObj = if (viewBy == "category") categories.find { it.key == key } else null
                            val isMainCategory = catObj != null && catObj.parent == 0
                            val subCatKeys = if (isMainCategory) categories.filter { it.parent == catObj!!.key }.map { it.key } else emptyList()

                            if (viewBy == "category" && isMainCategory && subCatKeys.isNotEmpty()) {
                                val isSelfIncluded = key !in excludedKeys
                                val allSubIncluded = subCatKeys.all { it !in excludedKeys }
                                val allSubExcluded = subCatKeys.all { it in excludedKeys }

                                val toggleState = when {
                                    isSelfIncluded && allSubIncluded -> ToggleableState.On
                                    !isSelfIncluded && allSubExcluded -> ToggleableState.Off
                                    else -> ToggleableState.Indeterminate
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onToggleMainCategory(key, subCatKeys, toggleState)
                                        }
                                        .padding(vertical = 4.dp, horizontal = 8.dp)
                                ) {
                                    TriStateCheckbox(
                                        state = toggleState,
                                        onClick = {
                                            onToggleMainCategory(key, subCatKeys, toggleState)
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                val isIncluded = key !in excludedKeys
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onToggleItem(key, !isIncluded)
                                        }
                                        .padding(vertical = 4.dp, horizontal = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = isIncluded,
                                        onCheckedChange = {
                                            onToggleItem(key, it)
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = name, style = MaterialTheme.typography.bodyMedium)
                                }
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
        val breakdownItems = remember(row, filteredTransactions, viewBy, typeFilter, categories, payees, accounts, showSubcategoriesIndividually, uncategorizedStr, unassignedPayeeStr) {
            val items = mutableListOf<DetailBreakdownItem>()

            when (viewBy) {
                "category" -> {
                    val catObj = categories.find { it.key == row.key } ?: categories.find { it.name.equals(row.label.trim(), ignoreCase = true) }
                    if (catObj != null) {
                        if (showSubcategoriesIndividually) {
                            val targetOps = filteredTransactions.filter { it.category == catObj.key }
                            val groupMap = targetOps.groupBy { ope ->
                                payees.find { it.key == ope.payee }?.name?.ifBlank { null }
                                    ?: ope.memo.ifBlank { null }
                                    ?: unassignedPayeeStr
                            }

                            val totalSubSum = groupMap.values.sumOf { ops ->
                                abs(ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) })
                            }
                            groupMap.forEach { (payeeName, ops) ->
                                val amt = ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) }
                                val pct = if (totalSubSum > 0) abs(amt) / totalSubSum else 0.0
                                items.add(DetailBreakdownItem(payeeName, amt, pct, false))
                            }
                        } else {
                            val rootObj = if (catObj.parent != 0) categories.find { it.key == catObj.parent } ?: catObj else catObj
                            val subCats = categories.filter { it.parent == rootObj.key }
                            val subCatIds = subCats.map { it.key }.toSet()

                            val targetOps = filteredTransactions.filter { it.category == rootObj.key || it.category in subCatIds }
                            val groupMap = targetOps.groupBy { ope ->
                                if (ope.category == rootObj.key) rootObj.name to true
                                else (categories.find { it.key == ope.category }?.name ?: uncategorizedStr) to false
                            }

                            val totalSubSum = groupMap.values.sumOf { ops ->
                                abs(ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) })
                            }
                            groupMap.forEach { (nameAndMain, ops) ->
                                val (subName, isMain) = nameAndMain
                                val amt = ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) }
                                val pct = if (totalSubSum > 0) abs(amt) / totalSubSum else 0.0
                                items.add(DetailBreakdownItem(subName, amt, pct, isMain))
                            }
                        }
                    }
                }
                "payee" -> {
                    val payObj = payees.find { it.key == row.key || it.name.equals(row.label.trim(), ignoreCase = true) }
                    val targetOps = filteredTransactions.filter { it.payee == (payObj?.key ?: 0) }
                    val groupMap = targetOps.groupBy { ope ->
                        val c = categories.find { it.key == ope.category }
                        if (showSubcategoriesIndividually) {
                            c?.name ?: uncategorizedStr
                        } else {
                            c?.getFormattedName(categories) ?: uncategorizedStr
                        }
                    }
                    val totalSum = groupMap.values.sumOf { ops ->
                        abs(ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) })
                    }

                    groupMap.forEach { (catName, ops) ->
                        val amt = ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) }
                        val pct = if (totalSum > 0) abs(amt) / totalSum else 0.0
                        items.add(DetailBreakdownItem(catName, amt, pct))
                    }
                }
                "account" -> {
                    val accObj = accounts.find { it.key == row.key || it.name.equals(row.label.trim(), ignoreCase = true) }
                    val targetOps = filteredTransactions.filter { it.account == (accObj?.key ?: 0) }
                    val groupMap = targetOps.groupBy { ope ->
                        val c = categories.find { it.key == ope.category }
                        if (showSubcategoriesIndividually) {
                            c?.name ?: uncategorizedStr
                        } else {
                            c?.getFormattedName(categories) ?: uncategorizedStr
                        }
                    }
                    val totalSum = groupMap.values.sumOf { ops ->
                        abs(ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) })
                    }

                    groupMap.forEach { (catName, ops) ->
                        val amt = ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) }
                        val pct = if (totalSum > 0) abs(amt) / totalSum else 0.0
                        items.add(DetailBreakdownItem(catName, amt, pct))
                    }
                }
                "month", "year" -> {
                    val targetOps = filteredTransactions.filter { ope ->
                        val date = RataDieConverter.fromRataDie(ope.date)
                        val lbl = if (viewBy == "month") "${date.year}-${date.monthValue.toString().padStart(2, '0')}" else date.year.toString()
                        lbl == row.label
                    }
                    val groupMap = targetOps.groupBy { ope ->
                        val c = categories.find { it.key == ope.category }
                        if (showSubcategoriesIndividually) {
                            c?.name ?: uncategorizedStr
                        } else {
                            c?.getFormattedName(categories) ?: uncategorizedStr
                        }
                    }
                    val totalSum = groupMap.values.sumOf { ops ->
                        abs(ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) })
                    }

                    groupMap.forEach { (catName, ops) ->
                        val amt = ops.sumOf { if (typeFilter == "total") it.amount else abs(it.amount) }
                        val pct = if (totalSum > 0) abs(amt) / totalSum else 0.0
                        items.add(DetailBreakdownItem(catName, amt, pct))
                    }
                }
            }

            items.sortedByDescending { abs(it.amount) }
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
                    if (typeFilter == "expense") {
                        Text(
                            text = stringResource(R.string.detail_expenses_label, CurrencyFormatter.format(row.amount, currency)),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (typeFilter == "income") {
                        Text(
                            text = stringResource(R.string.detail_income_label, CurrencyFormatter.format(row.amount, currency)),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        val targetOps = remember(row, filteredTransactions, viewBy, categories, showSubcategoriesIndividually) {
                            when (viewBy) {
                                "category" -> {
                                    val catObj = categories.find { it.key == row.key } ?: categories.find { it.name.equals(row.label.trim(), ignoreCase = true) }
                                    if (catObj != null) {
                                        if (showSubcategoriesIndividually) {
                                            filteredTransactions.filter { it.category == catObj.key }
                                        } else {
                                            val rootObj = if (catObj.parent != 0) categories.find { it.key == catObj.parent } ?: catObj else catObj
                                            val subCatIds = categories.filter { it.parent == rootObj.key }.map { it.key }.toSet()
                                            filteredTransactions.filter { it.category == rootObj.key || it.category in subCatIds }
                                        }
                                    } else emptyList()
                                }
                                "payee" -> filteredTransactions.filter { it.payee == row.key }
                                "account" -> filteredTransactions.filter { it.account == row.key }
                                else -> filteredTransactions
                            }
                        }
                        val totalIncome = targetOps.filter { it.amount > 0 && !it.isTransfer }.sumOf { it.amount }
                        val totalExpense = targetOps.filter { it.amount < 0 && !it.isTransfer }.sumOf { abs(it.amount) }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.detail_total_label, CurrencyFormatter.format(row.amount, currency)),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.detail_total_income_label, CurrencyFormatter.format(totalIncome, currency)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.detail_total_expense_label, CurrencyFormatter.format(totalExpense, currency)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    if (breakdownItems.isEmpty()) {
                        Text(stringResource(R.string.no_breakdown_registered), style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(breakdownItems) { detail ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = detail.label,
                                        fontWeight = if (detail.isMainCategory) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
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
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val targetRow = row
                        selectedRowForDetail = null

                        val dateRange = if (mode == "total") {
                            if (dateFilterMode == "all") null else (fromDate to toDate)
                        } else {
                            getIntervalDateRange(timeInterval, fromDate, toDate)
                        }

                        val selectedCatIds = if (viewBy == "category") {
                            if (showSubcategoriesIndividually) {
                                if (targetRow.key != 0) setOf(targetRow.key) else emptySet()
                            } else {
                                val catObj = categories.find { it.key == targetRow.key }
                                val children = if (catObj != null) categories.filter { it.parent == catObj.key }.map { it.key } else emptyList()
                                (setOf(targetRow.key) + children).filter { it != 0 }.toSet()
                            }
                        } else emptySet()

                        val selectedPayeeIds = if (viewBy == "payee" && targetRow.key != 0) {
                            setOf(targetRow.key)
                        } else emptySet()

                        val targetAccountKey = if (viewBy == "account" && targetRow.key != 0) {
                            targetRow.key
                        } else null

                        val typeEnabled = typeFilter != "total"
                        val incExpense = typeFilter == "expense" || typeFilter == "total"
                        val incIncome = typeFilter == "income" || typeFilter == "total"

                        val targetFilter = TransactionFilterState(
                            dateEnabled = dateRange != null,
                            dateIsInclude = true,
                            dateInterval = if (dateRange != null) DateIntervalType.CUSTOM else DateIntervalType.THIS_MONTH,
                            customDateFrom = dateRange?.first,
                            customDateTo = dateRange?.second,
                            typeEnabled = typeEnabled,
                            typeIsInclude = true,
                            includeExpense = incExpense,
                            includeIncome = incIncome,
                            includeExpenseTransfer = false,
                            includeIncomeTransfer = false,
                            categoryEnabled = viewBy == "category" && selectedCatIds.isNotEmpty(),
                            categoryIsInclude = true,
                            selectedCategoryIds = selectedCatIds,
                            payeeEnabled = viewBy == "payee" && selectedPayeeIds.isNotEmpty(),
                            payeeIsInclude = true,
                            selectedPayeeIds = selectedPayeeIds
                        )

                        onNavigateToTransactions?.invoke(targetFilter, targetAccountKey)
                    }
                ) {
                    Icon(
                        painter = painterResource(id = LucideIcons.ScanSearch),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_transactions))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Controls Card
        item {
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

                val customOutlineBorder = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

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
                            border = customOutlineBorder,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(painter = painterResource(id = LucideIcons.ListFilter), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            val dimName = viewByLabels[viewBy] ?: ""
                            Text(stringResource(R.string.filter_dimension, dimName), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Checkbox to show subcategories individually when View By Category
                if (viewBy == "category") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSubcategoriesIndividually = !showSubcategoriesIndividually }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = showSubcategoriesIndividually,
                            onCheckedChange = { showSubcategoriesIndividually = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.show_subcategories_individually),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Mode-specific Filters: "Tipo" in Modo Total, "Intervalo" in Modo Tiempo
                if (mode == "total") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = typeFilter == "expense",
                            onClick = { typeFilter = "expense" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = typeFilter == "expense", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.type_expense)) }
                        )
                        FilterChip(
                            selected = typeFilter == "income",
                            onClick = { typeFilter = "income" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = typeFilter == "income", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.type_income)) }
                        )
                        FilterChip(
                            selected = typeFilter == "total",
                            onClick = { typeFilter = "total" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = typeFilter == "total", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.total_global)) }
                        )
                    }

                    // Custom Date Range Filters ONLY in Modo Total
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = dateFilterMode == "all",
                            onClick = { dateFilterMode = "all" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = dateFilterMode == "all", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.time_all)) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilterChip(
                            selected = dateFilterMode == "custom",
                            onClick = { dateFilterMode = "custom" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = dateFilterMode == "custom", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.custom_range)) }
                        )
                    }
                } else {
                    // Modo Tiempo: Interval Selector
                    var expandedInterval by remember { mutableStateOf(false) }
                    val intervalLabels = mapOf(
                        "all" to stringResource(R.string.interval_all),
                        "today" to stringResource(R.string.interval_today),
                        "yesterday" to stringResource(R.string.interval_yesterday),
                        "this_week" to stringResource(R.string.interval_this_week),
                        "this_fortnight" to stringResource(R.string.interval_this_fortnight),
                        "this_month" to stringResource(R.string.interval_this_month),
                        "this_quarter" to stringResource(R.string.interval_this_quarter),
                        "this_semester" to stringResource(R.string.interval_this_semester),
                        "this_year" to stringResource(R.string.interval_this_year),
                        "last_week" to stringResource(R.string.interval_last_week),
                        "last_fortnight" to stringResource(R.string.interval_last_fortnight),
                        "last_month" to stringResource(R.string.interval_last_month),
                        "last_quarter" to stringResource(R.string.interval_last_quarter),
                        "last_semester" to stringResource(R.string.interval_last_semester),
                        "last_year" to stringResource(R.string.interval_last_year),
                        "custom" to stringResource(R.string.interval_custom)
                    )

                    ExposedDropdownMenuBox(
                        expanded = expandedInterval,
                        onExpandedChange = { expandedInterval = !expandedInterval }
                    ) {
                        OutlinedTextField(
                            value = intervalLabels[timeInterval] ?: stringResource(R.string.interval_this_month),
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

                    // Type Filter Chips ALSO in Modo Tiempo
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = typeFilter == "expense",
                            onClick = { typeFilter = "expense" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = typeFilter == "expense", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.type_expense)) }
                        )
                        FilterChip(
                            selected = typeFilter == "income",
                            onClick = { typeFilter = "income" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = typeFilter == "income", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.type_income)) }
                        )
                        FilterChip(
                            selected = typeFilter == "total",
                            onClick = { typeFilter = "total" },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = typeFilter == "total", borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(stringResource(R.string.total_global)) }
                        )
                    }
                }

                // Show From & To DatePickers if custom range is active (in Total Mode or Time Mode)
                val showCustomDatePickers = (mode == "total" && dateFilterMode == "custom") || (mode == "tiempo" && timeInterval == "custom")
                if (showCustomDatePickers) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showFromDatePicker = true },
                            border = customOutlineBorder,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(painter = painterResource(id = LucideIcons.CalendarClock), contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.date_from_prefix, fromDate.format(DateTimeFormatter.ISO_LOCAL_DATE)))
                        }
                        OutlinedButton(
                            onClick = { showToDatePicker = true },
                            border = customOutlineBorder,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(painter = painterResource(id = LucideIcons.CalendarClock), contentDescription = null)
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
                            Icon(painter = painterResource(id = LucideIcons.List), contentDescription = null, modifier = Modifier.size(16.dp))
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
                            Icon(painter = painterResource(id = LucideIcons.ChartPie), contentDescription = null, modifier = Modifier.size(16.dp))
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
                            Icon(painter = painterResource(id = LucideIcons.ChartColumn), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.view_bar), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    // Dynamic Display Rendering based on Display Mode
    when (displayMode) {
        "donut" -> {
            item {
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
                                val sweep = if (isColorblind && reportRows.size > 1) {
                                    (slice.sweepAngle - 2f).coerceAtLeast(0.5f)
                                } else {
                                    slice.sweepAngle
                                }
                                drawArc(
                                    color = slice.color,
                                    startAngle = slice.startAngle - 90f,
                                    sweepAngle = sweep,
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
        }
        "bar" -> {
            item {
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
    }

    // List View of Items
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(row.color, shape = MaterialTheme.shapes.extraSmall)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = row.label,
                            fontWeight = if (isBarSelected) FontWeight.Bold else FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${CurrencyFormatter.format(row.amount, currency)} (${String.format("%.1f", row.percentage * 100)}%)",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        softWrap = false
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
