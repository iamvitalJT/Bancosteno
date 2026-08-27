package com.iamvitaljt.bancosteno.domain.usecase

import com.iamvitaljt.bancosteno.data.model.Transaction
import kotlin.math.abs

object TransferManager {

    /**
     * Creates or updates a paired mirrored transfer transaction.
     * Returns Pair<SourceTransaction, DestinationTransaction>.
     */
    fun createTransferPair(
        srcKey: Int,
        dstKey: Int,
        date: Long,
        amount: Double,
        srcAccount: Int,
        dstAccount: Int,
        payee: Int,
        category: Int,
        status: Int,
        flags: Int,
        notes: String,
        tags: String
    ): Pair<Transaction, Transaction> {
        val transferAmount = abs(amount)

        val srcTransaction = Transaction(
            key = srcKey,
            date = date,
            amount = -transferAmount,
            account = srcAccount,
            dst_account = dstAccount,
            payee = payee,
            category = category,
            paymode = Transaction.PAYMODE_INTERNAL_TRANSFER,
            flags = flags,
            st = status,
            kxfer = dstKey,
            tags = tags,
            info = "",
            memo = notes
        )

        val dstTransaction = Transaction(
            key = dstKey,
            date = date,
            amount = transferAmount,
            account = dstAccount,
            dst_account = srcAccount,
            payee = payee,
            category = category,
            paymode = Transaction.PAYMODE_INTERNAL_TRANSFER,
            flags = flags,
            st = status,
            kxfer = srcKey,
            tags = tags,
            info = "",
            memo = notes
        )

        return Pair(srcTransaction, dstTransaction)
    }
}
