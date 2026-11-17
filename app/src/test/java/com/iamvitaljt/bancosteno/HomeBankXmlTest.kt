package com.iamvitaljt.bancosteno

import com.iamvitaljt.bancosteno.data.local.xml.HomeBankXmlParser
import com.iamvitaljt.bancosteno.data.local.xml.HomeBankXmlWriter
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.CalculateBalances
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream

class HomeBankXmlTest {

    @Test
    fun testXmlParsingAndWritingRoundTrip() {
        val sampleXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <homebank v="1.3" d="050000">
              <properties title="Test Budget" car_cat="0" auto_amount="0"/>
              <cur iso="EUR" sym="€" dec="," grp="."/>
              <account key="1" flags="0" pos="1" type="1" curr="1" name="Checking Account" number="DE123" bank="MyBank" initial="500.00" minimum="0.00" maximum="0.00"/>
              <cat key="1" flags="0" name="Food"/>
              <pay key="1" name="Supermarket" category="1" paymode="6"/>
              <ope key="1" date="739850" amount="-45.50" account="1" dst_account="0" payee="1" category="1" paymode="6" flags="1" st="1" kxfer="0" tags="groceries" info="" memo="Weekly food"/>
              <sch key="1" flags="0" date="739850" amount="-100.00" account="1" dst_account="0" payee="1" category="1" paymode="1" limit="0" every="1" unit="2" auto="0" next="739880" name="Rent" memo="" tags=""/>
            </homebank>
        """.trimIndent()

        val parsedData = HomeBankXmlParser.parse(ByteArrayInputStream(sampleXml.toByteArray(Charsets.UTF_8)))

        assertEquals("1.3", parsedData.version)
        assertEquals("Test Budget", parsedData.properties.title)
        assertEquals("EUR", parsedData.currency.iso)
        assertEquals(1, parsedData.accounts.size)
        assertEquals("Checking Account", parsedData.accounts[0].name)
        assertEquals(500.00, parsedData.accounts[0].initial, 0.001)
        assertEquals(1, parsedData.categories.size)
        assertEquals(1, parsedData.payees.size)
        assertEquals(1, parsedData.transactions.size)
        assertEquals(-45.50, parsedData.transactions[0].amount, 0.001)
        assertEquals(1, parsedData.transactions[0].flags) // Bell reminder flag
        assertEquals(1, parsedData.scheduled.size)

        val outputStream = ByteArrayOutputStream()
        HomeBankXmlWriter.write(parsedData, outputStream)
        val generatedXml = outputStream.toString("UTF-8")

        val reParsedData = HomeBankXmlParser.parse(ByteArrayInputStream(generatedXml.toByteArray(Charsets.UTF_8)))
        assertEquals(parsedData.properties.title, reParsedData.properties.title)
        assertEquals(parsedData.accounts.size, reParsedData.accounts.size)
        assertEquals(parsedData.transactions.size, reParsedData.transactions.size)
        assertEquals(parsedData.transactions[0].amount, reParsedData.transactions[0].amount, 0.001)
    }

    @Test
    fun testParseContabilidadXhbFile() {
        val contabilidadFile = File("Ejemplo/contabilidad.xhb")
        if (!contabilidadFile.exists()) return

        val parsedData = HomeBankXmlParser.parse(FileInputStream(contabilidadFile))

        assertEquals("Jhon Torres", parsedData.properties.title)
        assertEquals("COP", parsedData.currency.iso)
        assertEquals("$", parsedData.currency.symbol)
        assertEquals(4, parsedData.accounts.size)
        assertEquals("BBVA", parsedData.accounts[0].name)
        assertEquals("BBVA", parsedData.accounts[0].bank)

        assertTrue("Categories should not be empty", parsedData.categories.isNotEmpty())
        assertTrue("Payees should not be empty", parsedData.payees.isNotEmpty())
        assertTrue("Transactions should not be empty", parsedData.transactions.isNotEmpty())

        // Verify that wording (notes) is parsed for transactions
        val firstTxWithWording = parsedData.transactions.find { it.memo.isNotEmpty() }
        assertTrue("Transaction wording memo should be populated", firstTxWithWording != null)
    }

    @Test
    fun testSubcategoryFormattingAndReminderFlags() {
        val parentCat = Category(key = 9, name = "Servicios publicos")
        val childCat = Category(key = 13, parent = 9, name = "Electricidad")
        val allCats = listOf(parentCat, childCat)

        assertEquals("Servicios publicos", parentCat.getFormattedName(allCats))
        assertEquals("Servicios publicos:Electricidad", childCat.getFormattedName(allCats))

        val txWithReminder32 = Transaction(key = 1, flags = 32)
        val txWithoutReminder = Transaction(key = 2, flags = 0)
        assertTrue(txWithReminder32.hasReminder)
        assertTrue(!txWithoutReminder.hasReminder)
    }

    @Test
    fun testFavTagParsingForTemplatesAndScheduled() {
        val favXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <homebank v="1.3" d="050000">
              <fav key="1" amount="-348589.43" paymode="4" st="1" payee="10" category="180" wording="ahora_de_chambear" nextdate="739849" every="1" unit="2"/>
              <fav key="2" amount="-1200.00" paymode="1" st="1" payee="5" category="12" wording="alquiler" recflg="1" nextdate="739849" every="1" unit="2"/>
            </homebank>
        """.trimIndent()

        val parsedData = HomeBankXmlParser.parse(ByteArrayInputStream(favXml.toByteArray(Charsets.UTF_8)))
        assertEquals(2, parsedData.scheduled.size)

        val tmpl = parsedData.scheduled[0]
        assertTrue(tmpl.isTemplate)
        assertEquals("ahora_de_chambear", tmpl.name)
        assertEquals(-348589.43, tmpl.amount, 0.01)

        val sch = parsedData.scheduled[1]
        assertTrue(!sch.isTemplate)
        assertEquals("alquiler", sch.name)
        assertEquals(-1200.00, sch.amount, 0.01)
    }

    @Test
    fun testContabilidadHoyBalances() {
        val file = File("Ejemplo/Contabilidad hoy.xhb")
        if (!file.exists()) return
        val parsed = HomeBankXmlParser.parse(FileInputStream(file))
        parsed.accounts.forEach { acc ->
            val cleared = CalculateBalances.calculateAccountClearedBalance(acc, parsed.transactions)
            val rec = CalculateBalances.calculateAccountReconciledBalance(acc, parsed.transactions)
            val cur = CalculateBalances.calculateAccountCurrentBalance(acc, parsed.transactions)

            if (acc.name == "BBVA") {
                assertEquals(502648.0, rec, 0.1)
                assertEquals(119194.0, cleared, 1.0)
                assertEquals(119194.0, cur, 1.0)
            }
            if (acc.name == "Nequi") {
                assertEquals(87.25, cleared, 1.0)
                assertEquals(87.25, cur, 1.0)
            }
            if (acc.name == "Dale") {
                assertEquals(406179.55, cleared, 1.0)
                assertEquals(406179.55, cur, 1.0)
            }
            if (acc.name == "Efectivo") {
                assertEquals(217000.0, cleared, 1.0)
                assertEquals(217000.0, cur, 1.0)
            }
        }
    }

    @Test
    fun testStatusAndReminderPersistenceForTransactionsAndScheduled() {
        val favXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <homebank v="1.3" d="050000">
              <fav key="1" amount="-150.00" paymode="1" st="2" flags="32" wording="Subscripción" recflg="1" nextdate="739850" every="1" unit="2"/>
            </homebank>
        """.trimIndent()

        val parsedData = HomeBankXmlParser.parse(ByteArrayInputStream(favXml.toByteArray(Charsets.UTF_8)))
        assertEquals(1, parsedData.scheduled.size)
        val sch = parsedData.scheduled[0]
        assertEquals(2, sch.st)
        assertEquals(32, sch.flags and 32)

        val outputStream = ByteArrayOutputStream()
        HomeBankXmlWriter.write(parsedData, outputStream)
        val generatedXml = outputStream.toString("UTF-8")

        assertTrue(generatedXml.contains("st=\"2\""))
        assertTrue(generatedXml.contains("flags=\"32\""))
    }

    @Test
    fun testMatchRuleNextDateCalculationAndXmlRoundTrip() {
        val repo = com.iamvitaljt.bancosteno.data.repository.HomeBankRepository()

        // 1. Last + Day (wday=8, mpos=4) from Jan 15 -> Feb (Leap year 2028: Feb 29)
        val jan15_2028 = java.time.LocalDate.of(2028, 1, 15)
        val nextDateFebLeap = repo.computeNextMatchDate(jan15_2028, 1, 8, 4)
        assertEquals(java.time.LocalDate.of(2028, 2, 29), nextDateFebLeap)

        // 2. Last + Day from Jan 15 -> Feb (Non-leap year 2027: Feb 28)
        val jan15_2027 = java.time.LocalDate.of(2027, 1, 15)
        val nextDateFebNonLeap = repo.computeNextMatchDate(jan15_2027, 1, 8, 4)
        assertEquals(java.time.LocalDate.of(2027, 2, 28), nextDateFebNonLeap)

        // 3. First + Friday (wday=5, mpos=0) in March 2026 -> First Friday of April 2026 (April 3, 2026)
        val mar15_2026 = java.time.LocalDate.of(2026, 3, 15)
        val firstFridayApril = repo.computeNextMatchDate(mar15_2026, 1, 5, 0)
        assertEquals(java.time.LocalDate.of(2026, 4, 3), firstFridayApril)

        // 4. Test XML Parsing and Writing for wday and mpos
        val favXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <homebank v="1.3" d="050000">
              <fav key="1" amount="-100.00" unit="2" every="1" wday="8" mpos="4" wording="Servicio" recflg="1"/>
            </homebank>
        """.trimIndent()

        val parsed = HomeBankXmlParser.parse(ByteArrayInputStream(favXml.toByteArray(Charsets.UTF_8)))
        val sch = parsed.scheduled[0]
        assertEquals(8, sch.wday)
        assertEquals(4, sch.mpos)

        val outputStream = ByteArrayOutputStream()
        HomeBankXmlWriter.write(parsed, outputStream)
        val generatedXml = outputStream.toString("UTF-8")
        assertTrue(generatedXml.contains("wday=\"8\""))
        assertTrue(generatedXml.contains("mpos=\"4\""))
    }

    @Test
    fun testCategoryBudgetXmlParsingAndWriting() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <homebank v="1.3" d="050000">
              <cat key="1" flags="8" name="Pan" b0="-50.58"/>
              <cat key="2" flags="8" name="Leche" b1="-25.00"/>
              <cat key="3" flags="0" name="Sin Presupuesto"/>
              <cat key="4" flags="8" name="Huevo" a0="-15.00"/>
            </homebank>
        """.trimIndent()

        val parsed = HomeBankXmlParser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        assertEquals(4, parsed.categories.size)

        val cat1 = parsed.categories[0]
        assertEquals("Pan", cat1.name)
        assertTrue(cat1.hasBudget)
        assertEquals(false, cat1.isWeeklyBudget)
        assertEquals(-50.58, cat1.b0!!, 0.001)
        assertEquals(50.58, cat1.budgetLimit!!, 0.001)
        assertEquals(8, cat1.computedFlags and Category.FLAG_BUDGET)

        val cat2 = parsed.categories[1]
        assertEquals("Leche", cat2.name)
        assertTrue(cat2.hasBudget)
        assertEquals(true, cat2.isWeeklyBudget)
        assertEquals(-25.00, cat2.b1!!, 0.001)
        assertEquals(25.00, cat2.budgetLimit!!, 0.001)
        assertEquals(8, cat2.computedFlags and Category.FLAG_BUDGET)

        val cat3 = parsed.categories[2]
        assertEquals(false, cat3.hasBudget)
        assertEquals(null, cat3.budgetLimit)

        // Test fallback from legacy a0 attribute
        val cat4 = parsed.categories[3]
        assertEquals("Huevo", cat4.name)
        assertTrue(cat4.hasBudget)
        assertEquals(true, cat4.isWeeklyBudget)
        assertEquals(-15.00, cat4.b1!!, 0.001)

        val outputStream = ByteArrayOutputStream()
        HomeBankXmlWriter.write(parsed, outputStream)
        val written = outputStream.toString("UTF-8")

        assertTrue(written.contains("b0=\"-50.58\""))
        assertTrue(written.contains("b1=\"-25\"") || written.contains("b1=\"-25.00\""))
        assertTrue(written.contains("b1=\"-15\"") || written.contains("b1=\"-15.00\""))
        assertTrue(written.contains("flags=\"8\""))

        val reParsed = HomeBankXmlParser.parse(ByteArrayInputStream(written.toByteArray(Charsets.UTF_8)))
        assertEquals(cat1.name, reParsed.categories[0].name)
        assertEquals(cat1.b0!!, reParsed.categories[0].b0!!, 0.001)
        assertEquals(cat2.name, reParsed.categories[1].name)
        assertEquals(cat2.b1!!, reParsed.categories[1].b1!!, 0.001)
    }
}
