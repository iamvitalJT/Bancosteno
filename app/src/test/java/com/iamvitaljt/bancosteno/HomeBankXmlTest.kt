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
}
