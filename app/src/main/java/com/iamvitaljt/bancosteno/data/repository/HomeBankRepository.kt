package com.iamvitaljt.bancosteno.data.repository

import android.net.Uri
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.usecase.TransferManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class HomeBankRepository {

    private val _data = MutableStateFlow(HomeBankData())
    val data: StateFlow<HomeBankData> = _data.asStateFlow()

    private val _activeUri = MutableStateFlow<Uri?>(null)
    val activeUri: StateFlow<Uri?> = _activeUri.asStateFlow()

    private val _isDirty = MutableStateFlow(false)
    val isDirty: StateFlow<Boolean> = _isDirty.asStateFlow()

    fun loadData(newData: HomeBankData, uri: Uri?) {
        _data.value = newData
        _activeUri.value = uri
        _isDirty.value = false
    }

    suspend fun reloadCurrentFile(context: android.content.Context) {
        val uri = _activeUri.value
        if (uri != null) {
            try {
                val parsed = com.iamvitaljt.bancosteno.data.local.saf.StorageManager.readHomeBankFile(context, uri)
                if (parsed != null) {
                    _data.value = parsed
                    _isDirty.value = false
                }
            } catch (e: Exception) {
                // Retain current state on error
            }
        } else {
            _data.value = _data.value.copy()
        }
    }

    fun newFile() {
        val defaultData = HomeBankData(
            accounts = listOf(
                Account(key = 1, name = "Banco Principal", type = Account.TYPE_BANK, initial = 0.0),
                Account(key = 2, name = "Efectivo", type = Account.TYPE_CASH, initial = 0.0)
            ),
            categories = listOf(
                Category(key = 1, name = "Alimentación", flags = 0),
                Category(key = 2, name = "Salario", flags = Category.FLAG_INCOME)
            )
        )
        _data.value = defaultData
        _activeUri.value = null
        _isDirty.value = false
    }

    private fun markDirty() {
        _isDirty.value = true
    }

    fun nextKey(list: List<Int>): Int {
        return (list.maxOrNull() ?: 0) + 1
    }

    // Account CRUD
    fun saveAccount(account: Account) {
        val current = _data.value
        val list = current.accounts.toMutableList()
        val index = list.indexOfFirst { it.key == account.key }
        if (index >= 0) {
            list[index] = account
        } else {
            val key = if (account.key == 0) nextKey(list.map { it.key }) else account.key
            list.add(account.copy(key = key))
        }
        _data.value = current.copy(accounts = list)
        markDirty()
    }

    fun deleteAccount(key: Int) {
        val current = _data.value
        _data.value = current.copy(
            accounts = current.accounts.filterNot { it.key == key },
            transactions = current.transactions.filterNot { it.account == key || it.dst_account == key }
        )
        markDirty()
    }

    // Category CRUD & Merge
    fun saveCategory(category: Category): Category {
        val current = _data.value
        val list = current.categories.toMutableList()
        val index = list.indexOfFirst { it.key == category.key }
        val saved: Category
        if (index >= 0) {
            saved = category
            list[index] = saved
        } else {
            val key = if (category.key == 0) nextKey(list.map { it.key }) else category.key
            saved = category.copy(key = key)
            list.add(saved)
        }
        _data.value = current.copy(categories = list)
        markDirty()
        return saved
    }

    fun deleteCategory(key: Int) {
        val current = _data.value
        _data.value = current.copy(
            categories = current.categories.filterNot { it.key == key },
            transactions = current.transactions.map { if (it.category == key) it.copy(category = 0) else it }
        )
        markDirty()
    }

    fun mergeCategories(sourceKey: Int, targetKey: Int, includeSubcategories: Boolean = true) {
        val current = _data.value
        val updatedTransactions = current.transactions.map { ope ->
            if (ope.category == sourceKey) ope.copy(category = targetKey) else ope
        }
        val updatedPayees = current.payees.map { pay ->
            if (pay.category == sourceKey) pay.copy(category = targetKey) else pay
        }
        val updatedScheduled = current.scheduled.map { sch ->
            if (sch.category == sourceKey) sch.copy(category = targetKey) else sch
        }

        val updatedCategories = current.categories.filterNot { it.key == sourceKey }.map { cat ->
            if (cat.parent == sourceKey) {
                if (includeSubcategories) {
                    cat.copy(parent = targetKey)
                } else {
                    cat.copy(parent = 0)
                }
            } else {
                cat
            }
        }

        _data.value = current.copy(
            categories = updatedCategories,
            transactions = updatedTransactions,
            payees = updatedPayees,
            scheduled = updatedScheduled
        )
        markDirty()
    }

    // Payee CRUD
    fun savePayee(payee: Payee): Payee {
        val current = _data.value
        val list = current.payees.toMutableList()
        val index = list.indexOfFirst { it.key == payee.key }
        val saved: Payee
        if (index >= 0) {
            saved = payee
            list[index] = saved
        } else {
            val key = if (payee.key == 0) nextKey(list.map { it.key }) else payee.key
            saved = payee.copy(key = key)
            list.add(saved)
        }
        _data.value = current.copy(payees = list)
        markDirty()
        return saved
    }

    fun deletePayee(key: Int) {
        val current = _data.value
        _data.value = current.copy(
            payees = current.payees.filterNot { it.key == key },
            transactions = current.transactions.map { if (it.payee == key) it.copy(payee = 0) else it }
        )
        markDirty()
    }

    // Transaction CRUD & Inherit & Status Update
    fun saveTransaction(transaction: Transaction): Transaction {
        val current = _data.value
        val list = current.transactions.toMutableList()
        val resultTx: Transaction

        if (transaction.isTransfer && transaction.dst_account != 0) {
            val srcKey = if (transaction.key == 0) nextKey(list.map { it.key }) else transaction.key
            val dstKey = if (transaction.kxfer != 0) transaction.kxfer else nextKey(list.map { it.key } + srcKey)

            val (srcTx, dstTx) = TransferManager.createTransferPair(
                srcKey = srcKey,
                dstKey = dstKey,
                date = transaction.date,
                amount = transaction.amount,
                srcAccount = transaction.account,
                dstAccount = transaction.dst_account,
                payee = transaction.payee,
                category = transaction.category,
                status = transaction.st,
                flags = transaction.flags,
                notes = transaction.memo,
                tags = transaction.tags
            )

            val srcIdx = list.indexOfFirst { it.key == srcKey }
            if (srcIdx >= 0) list[srcIdx] = srcTx else list.add(srcTx)

            val dstIdx = list.indexOfFirst { it.key == dstKey }
            if (dstIdx >= 0) list[dstIdx] = dstTx else list.add(dstTx)
            resultTx = srcTx
        } else {
            val key = if (transaction.key == 0) nextKey(list.map { it.key }) else transaction.key
            val savedTx = transaction.copy(key = key)
            val index = list.indexOfFirst { it.key == key }
            if (index >= 0) {
                list[index] = savedTx
            } else {
                list.add(savedTx)
            }
            resultTx = savedTx
        }

        _data.value = current.copy(transactions = list)
        markDirty()
        return resultTx
    }

    fun updateTransactionStatus(key: Int, newStatus: Int) {
        val current = _data.value
        val list = current.transactions.map { ope ->
            if (ope.key == key) {
                ope.copy(st = newStatus)
            } else if (ope.kxfer == key) {
                ope.copy(st = newStatus)
            } else {
                ope
            }
        }
        _data.value = current.copy(transactions = list)
        markDirty()
    }

    fun inheritTransaction(transaction: Transaction) {
        val current = _data.value
        val todayRataDie = RataDieConverter.toRataDie(LocalDate.now())
        val newKey = nextKey(current.transactions.map { it.key })
        val cloned = transaction.copy(
            key = newKey,
            date = todayRataDie,
            st = Transaction.STATUS_NONE,
            kxfer = 0
        )
        saveTransaction(cloned)
    }

    fun deleteTransaction(key: Int) {
        val current = _data.value
        val target = current.transactions.find { it.key == key }
        val toDeleteKeys = mutableSetOf(key)
        if (target != null && target.kxfer != 0) {
            toDeleteKeys.add(target.kxfer)
        }
        _data.value = current.copy(
            transactions = current.transactions.filterNot { it.key in toDeleteKeys }
        )
        markDirty()
    }

    // Scheduled & Templates CRUD & Actions
    fun saveScheduled(scheduledItem: Scheduled) {
        val current = _data.value
        val list = current.scheduled.toMutableList()
        val index = list.indexOfFirst { it.key == scheduledItem.key }
        if (index >= 0) {
            list[index] = scheduledItem
        } else {
            val key = if (scheduledItem.key == 0) nextKey(list.map { it.key }) else scheduledItem.key
            list.add(scheduledItem.copy(key = key))
        }
        _data.value = current.copy(scheduled = list)
        markDirty()
    }

    fun deleteScheduled(key: Int) {
        val current = _data.value
        _data.value = current.copy(
            scheduled = current.scheduled.filterNot { it.key == key }
        )
        markDirty()
    }

    fun toggleScheduledTemplate(key: Int) {
        val current = _data.value
        val list = current.scheduled.map { sch ->
            if (sch.key == key) {
                val newFlags = sch.flags xor Scheduled.FLAG_TEMPLATE
                sch.copy(flags = newFlags)
            } else sch
        }
        _data.value = current.copy(scheduled = list)
        markDirty()
    }

    fun computeNextMatchDate(currentDate: LocalDate, everyMonths: Int, wday: Int, mpos: Int): LocalDate {
        val targetMonthDate = currentDate.plusMonths(everyMonths.toLong())
        val year = targetMonthDate.year
        val month = targetMonthDate.month
        val lengthOfMonth = targetMonthDate.lengthOfMonth()

        if (wday == 8) { // Relative day of month
            val dayNumber = when (mpos) {
                0 -> 1
                1 -> 2
                2 -> 3
                3 -> 4
                4 -> lengthOfMonth // Last day of month
                else -> 1
            }
            val safeDay = dayNumber.coerceAtMost(lengthOfMonth)
            return LocalDate.of(year, month, safeDay)
        } else if (wday in 1..7) { // Day of week (1=Lunes .. 7=Domingo)
            val targetDayOfWeek = java.time.DayOfWeek.of(wday)
            val matchingDays = (1..lengthOfMonth).map { day ->
                LocalDate.of(year, month, day)
            }.filter { it.dayOfWeek == targetDayOfWeek }

            if (matchingDays.isEmpty()) return targetMonthDate

            return when (mpos) {
                0 -> matchingDays.first()
                1 -> matchingDays.getOrElse(1) { matchingDays.last() }
                2 -> matchingDays.getOrElse(2) { matchingDays.last() }
                3 -> matchingDays.getOrElse(3) { matchingDays.last() }
                4 -> matchingDays.last()
                else -> matchingDays.first()
            }
        }

        return targetMonthDate
    }

    fun advanceScheduledNextDate(sch: Scheduled): Scheduled? {
        val currentDate = if (sch.nextdate != 0L) RataDieConverter.fromRataDie(sch.nextdate) else LocalDate.now()
        val everyVal = if (sch.every > 0) sch.every else 1
        val nextLocalDate = when (sch.unit) {
            0 -> currentDate.plusDays(everyVal.toLong())
            1 -> currentDate.plusWeeks(everyVal.toLong())
            2 -> {
                if (sch.wday > 0) {
                    computeNextMatchDate(currentDate, everyVal, sch.wday, sch.mpos)
                } else {
                    currentDate.plusMonths(everyVal.toLong())
                }
            }
            3 -> currentDate.plusYears(everyVal.toLong())
            else -> currentDate.plusMonths(everyVal.toLong())
        }
        val nextRata = RataDieConverter.toRataDie(nextLocalDate)

        val newLimit = if (sch.limit > 0) sch.limit - 1 else sch.limit
        if (sch.limit > 0 && newLimit <= 0) {
            return null // Limit reached, mark for removal
        }

        return sch.copy(next = nextRata, date = nextRata, limit = newLimit)
    }

    fun skipScheduled(sch: Scheduled) {
        val updated = advanceScheduledNextDate(sch)
        if (updated == null) {
            deleteScheduled(sch.key)
        } else {
            saveScheduled(updated)
        }
    }

    fun postScheduledTransaction(sch: Scheduled, customTransaction: Transaction? = null) {
        val txToSave = customTransaction ?: Transaction(
            key = 0,
            date = if (sch.nextdate != 0L) sch.nextdate else RataDieConverter.toRataDie(LocalDate.now()),
            amount = sch.amount,
            account = sch.account,
            dst_account = sch.dst_account,
            payee = sch.payee,
            category = sch.category,
            paymode = sch.paymode,
            flags = (sch.flags and Transaction.FLAG_REMINDER),
            st = sch.st,
            memo = sch.name.ifEmpty { sch.memo },
            tags = sch.tags
        )
        saveTransaction(txToSave)
        skipScheduled(sch)
    }
}
