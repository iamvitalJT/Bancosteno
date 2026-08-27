package com.iamvitaljt.bancosteno.data.model

/**
 * Maps HomeBank XML <cat> element.
 * parent: 0 if root category, or key of parent category.
 * flags bitmask:
 *   Bit 0 (1): FLAG_SUB -> Set if subcategory (parent != 0)
 *   Bit 1 (2): FLAG_INCOME -> Set if income category
 */
data class Category(
    val key: Int,
    val parent: Int = 0,
    val flags: Int = 0,
    val name: String = ""
) {
    val isSubcategory: Boolean get() = parent != 0 || (flags and FLAG_SUB) != 0
    val isIncome: Boolean get() = (flags and FLAG_INCOME) != 0

    val computedFlags: Int
        get() {
            val subBit = if (parent != 0) FLAG_SUB else 0
            val incomeBit = if (isIncome) FLAG_INCOME else 0
            return subBit or incomeBit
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
    }
}
