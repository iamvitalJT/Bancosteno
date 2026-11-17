package com.iamvitaljt.bancosteno.data.model

import kotlin.math.abs

/**
 * Maps HomeBank XML <cat> element.
 * parent: 0 if root category, or key of parent category.
 * flags bitmask:
 *   Bit 0 (1): FLAG_SUB -> Set if subcategory (parent != 0)
 *   Bit 1 (2): FLAG_INCOME -> Set if income category
 *   Bit 3 (8): FLAG_BUDGET -> Set if budget is defined
 *
 * b0: Monthly budget limit
 * b1: Weekly budget limit
 */
data class Category(
    val key: Int,
    val parent: Int = 0,
    val flags: Int = 0,
    val name: String = "",
    val b0: Double? = null,
    val b1: Double? = null
) {
    val isSubcategory: Boolean get() = parent != 0 || (flags and FLAG_SUB) != 0
    val isIncome: Boolean get() = (flags and FLAG_INCOME) != 0
    val hasBudget: Boolean get() = b0 != null || b1 != null
    val isWeeklyBudget: Boolean get() = b1 != null
    val budgetLimit: Double? get() = (b1 ?: b0)?.let { abs(it) }

    val computedFlags: Int
        get() {
            val subBit = if (parent != 0) FLAG_SUB else 0
            val incomeBit = if (isIncome) FLAG_INCOME else 0
            val budgetBit = if (hasBudget) FLAG_BUDGET else 0
            val preservedFlags = flags and (FLAG_SUB or FLAG_INCOME or FLAG_BUDGET).inv()
            return preservedFlags or subBit or incomeBit or budgetBit
        }

    fun getFormattedName(allCategories: List<Category>): String {
        if (parent != 0) {
            val parentCat = allCategories.find { it.key == parent }
            if (parentCat != null) {
                return "${parentCat.name}:$name"
            }
        }
        return name
    }

    companion object {
        const val FLAG_SUB = 1
        const val FLAG_INCOME = 2
        const val FLAG_BUDGET = 8
    }
}
