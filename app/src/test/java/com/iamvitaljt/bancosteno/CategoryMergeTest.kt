package com.iamvitaljt.bancosteno

import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.HomeBankData
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.data.repository.HomeBankRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryMergeTest {

    @Test
    fun testMergeCategoriesReassignsTransactions() {
        val repo = HomeBankRepository()
        val initialData = HomeBankData(
            categories = listOf(
                Category(key = 1, name = "Groceries"),
                Category(key = 2, name = "Food & Dining")
            ),
            transactions = listOf(
                Transaction(key = 10, category = 1, amount = -50.0),
                Transaction(key = 11, category = 2, amount = -20.0),
                Transaction(key = 12, category = 1, amount = -15.0)
            )
        )
        repo.loadData(initialData, null)

        // Merge Category 1 into Category 2
        repo.mergeCategories(sourceKey = 1, targetKey = 2)

        val updatedData = repo.data.value
        assertEquals(1, updatedData.categories.size)
        assertEquals("Food & Dining", updatedData.categories[0].name)

        assertNull(updatedData.categories.find { it.key == 1 })
        assertEquals(3, updatedData.transactions.size)
        assertEquals(2, updatedData.transactions[0].category)
        assertEquals(2, updatedData.transactions[1].category)
        assertEquals(2, updatedData.transactions[2].category)
    }
}
