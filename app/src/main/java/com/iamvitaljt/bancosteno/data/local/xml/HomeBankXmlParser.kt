package com.iamvitaljt.bancosteno.data.local.xml

import com.iamvitaljt.bancosteno.data.model.*
import org.w3c.dom.Element
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

object HomeBankXmlParser {

    fun parse(inputStream: InputStream): HomeBankData {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(inputStream)
        doc.documentElement.normalize()

        val rootElement = doc.documentElement
        val version = rootElement.getAttribute("v").ifEmpty { "1.6" }
        val d = rootElement.getAttribute("d").ifEmpty { "051002" }

        var properties = Properties()
        var currency = Currency()
        val accounts = mutableListOf<Account>()
        val categories = mutableListOf<Category>()
        val payees = mutableListOf<Payee>()
        val transactions = mutableListOf<Transaction>()
        val scheduled = mutableListOf<Scheduled>()

        // <properties>
        val propList = rootElement.getElementsByTagName("properties")
        if (propList.length > 0) {
            val el = propList.item(0) as Element
            val title = el.getAttribute("title").ifEmpty { "Personal Budget" }
            val curr = el.getAttribute("curr").toIntOrNull() ?: 1
            val autoSmode = el.getAttribute("auto_smode").toIntOrNull() ?: 0
            val autoWeekday = el.getAttribute("auto_weekday").toIntOrNull() ?: 1
            val autoNbmonths = el.getAttribute("auto_nbmonths").toIntOrNull() ?: 1
            val earnbyh = el.getAttribute("earnbyh").toIntOrNull() ?: 0
            val carCat = el.getAttribute("car_cat").toIntOrNull() ?: 0
            val autoAmount = el.getAttribute("auto_amount").toIntOrNull() ?: 0
            properties = Properties(title, curr, autoSmode, autoWeekday, autoNbmonths, earnbyh, carCat, autoAmount)
        }

        // <cur>
        val curList = rootElement.getElementsByTagName("cur")
        if (curList.length > 0) {
            val el = curList.item(0) as Element
            val key = el.getAttribute("key").toIntOrNull() ?: 1
            val flags = el.getAttribute("flags").toIntOrNull() ?: 0
            val iso = el.getAttribute("iso").ifEmpty { "USD" }
            val name = el.getAttribute("name").ifEmpty { "Dólar" }
            val symbol = (if (el.hasAttribute("symb")) el.getAttribute("symb") else el.getAttribute("sym")).ifEmpty { "$" }
            val syprf = el.getAttribute("syprf").toIntOrNull() ?: 1
            val decimalChar = (if (el.hasAttribute("dchar")) el.getAttribute("dchar") else el.getAttribute("dec")).ifEmpty { "." }
            val groupingChar = (if (el.hasAttribute("gchar")) el.getAttribute("gchar") else el.getAttribute("grp")).ifEmpty { "," }
            val frac = el.getAttribute("frac").toIntOrNull() ?: 2
            val rate = el.getAttribute("rate").toDoubleOrNull() ?: 0.0
            val mdate = el.getAttribute("mdate").toLongOrNull() ?: 0L
            currency = Currency(key, flags, iso, name, symbol, syprf, decimalChar, groupingChar, frac, rate, mdate)
        }

        // <account>
        val accList = rootElement.getElementsByTagName("account")
        for (i in 0 until accList.length) {
            val el = accList.item(i) as Element
            val key = el.getAttribute("key").toIntOrNull() ?: (i + 1)
            val name = el.getAttribute("name")
            val type = el.getAttribute("type").toIntOrNull() ?: 1
            val pos = el.getAttribute("pos").toIntOrNull() ?: 0
            val flags = el.getAttribute("flags").toIntOrNull() ?: 0
            val curr = el.getAttribute("curr").toIntOrNull() ?: 1
            val number = el.getAttribute("number")
            val bank = if (el.hasAttribute("bankname")) el.getAttribute("bankname") else el.getAttribute("bank")
            val initial = el.getAttribute("initial").toDoubleOrNull() ?: 0.0
            val minimum = el.getAttribute("minimum").toDoubleOrNull() ?: 0.0
            val maximum = el.getAttribute("maximum").toDoubleOrNull() ?: 0.0
            val grp = el.getAttribute("grp").toIntOrNull() ?: 0
            accounts.add(Account(key, name, type, pos, flags, curr, number, bank, initial, minimum, maximum, grp))
        }

        // <cat>
        val catList = rootElement.getElementsByTagName("cat")
        for (i in 0 until catList.length) {
            val el = catList.item(i) as Element
            val key = el.getAttribute("key").toIntOrNull() ?: (i + 1)
            val parent = el.getAttribute("parent").toIntOrNull() ?: 0
            val flags = el.getAttribute("flags").toIntOrNull() ?: 0
            val name = el.getAttribute("name")
            val b0 = if (el.hasAttribute("b0")) el.getAttribute("b0").toDoubleOrNull() else null
            val b1 = if (el.hasAttribute("b1")) el.getAttribute("b1").toDoubleOrNull()
                     else if (el.hasAttribute("a0")) el.getAttribute("a0").toDoubleOrNull()
                     else null
            categories.add(Category(key, parent, flags, name, b0, b1))
        }

        // <pay>
        val payList = rootElement.getElementsByTagName("pay")
        for (i in 0 until payList.length) {
            val el = payList.item(i) as Element
            val key = el.getAttribute("key").toIntOrNull() ?: (i + 1)
            val name = el.getAttribute("name")
            val cat = (if (el.hasAttribute("category")) el.getAttribute("category") else el.getAttribute("cat")).toIntOrNull() ?: 0
            val paymode = el.getAttribute("paymode").toIntOrNull() ?: 0
            payees.add(Payee(key, name, cat, paymode))
        }

        // <ope>
        val opeList = rootElement.getElementsByTagName("ope")
        for (i in 0 until opeList.length) {
            val el = opeList.item(i) as Element
            val parsedKey = el.getAttribute("key").toIntOrNull() ?: 0
            val key = if (parsedKey == 0) (i + 1) else parsedKey
            val date = el.getAttribute("date").toLongOrNull() ?: 0L
            val amount = el.getAttribute("amount").toDoubleOrNull() ?: 0.0
            val account = el.getAttribute("account").toIntOrNull() ?: 0
            val dstAccount = el.getAttribute("dst_account").toIntOrNull() ?: 0
            val payee = el.getAttribute("payee").toIntOrNull() ?: 0
            val category = el.getAttribute("category").toIntOrNull() ?: 0
            val paymode = el.getAttribute("paymode").toIntOrNull() ?: 0
            val flags = el.getAttribute("flags").toIntOrNull() ?: 0
            val st = el.getAttribute("st").toIntOrNull() ?: 0
            val kxfer = el.getAttribute("kxfer").toIntOrNull() ?: 0
            val tags = el.getAttribute("tags")
            val info = el.getAttribute("info")
            val wording = el.getAttribute("wording")
            val memoAttr = el.getAttribute("memo")
            val memo = if (memoAttr.isNotEmpty()) memoAttr else wording

            transactions.add(Transaction(key, date, amount, account, dstAccount, payee, category, paymode, flags, st, kxfer, tags, info, memo))
        }

        // Parse both <sch> and <fav> elements for scheduled transactions and templates
        val schNodes = rootElement.getElementsByTagName("sch")
        val favNodes = rootElement.getElementsByTagName("fav")
        val allSchElements = mutableListOf<Element>()
        for (i in 0 until schNodes.length) allSchElements.add(schNodes.item(i) as Element)
        for (i in 0 until favNodes.length) allSchElements.add(favNodes.item(i) as Element)

        allSchElements.forEachIndexed { i, el ->
            val parsedKey = el.getAttribute("key").toIntOrNull() ?: 0
            val key = if (parsedKey == 0) (i + 1) else parsedKey

            val recflg = el.getAttribute("recflg").toIntOrNull() ?: 0
            val autoAttr = el.getAttribute("auto").toIntOrNull() ?: 0
            val auto = if (el.hasAttribute("recflg")) recflg else autoAttr

            // In HomeBank XML, recflg="1" is a Scheduled item. recflg missing or 0 is Template.
            val parsedFlags = el.getAttribute("flags").toIntOrNull() ?: 0
            val flags = if (el.tagName == "fav") {
                if (recflg == 0 && autoAttr == 0) Scheduled.FLAG_TEMPLATE else parsedFlags
            } else {
                parsedFlags
            }

            val dateAttr = (if (el.hasAttribute("nextdate")) el.getAttribute("nextdate") else el.getAttribute("date")).toLongOrNull() ?: 0L
            val amount = el.getAttribute("amount").toDoubleOrNull() ?: 0.0
            val account = el.getAttribute("account").toIntOrNull() ?: 0
            val dstAccount = el.getAttribute("dst_account").toIntOrNull() ?: 0
            val payee = el.getAttribute("payee").toIntOrNull() ?: 0
            val category = el.getAttribute("category").toIntOrNull() ?: 0
            val paymode = el.getAttribute("paymode").toIntOrNull() ?: 0
            val limit = el.getAttribute("limit").toIntOrNull() ?: 0
            val every = el.getAttribute("every").toIntOrNull() ?: 1
            val unit = el.getAttribute("unit").toIntOrNull() ?: 2
            val next = (if (el.hasAttribute("nextdate")) el.getAttribute("nextdate") else el.getAttribute("next")).toLongOrNull() ?: dateAttr

            val st = el.getAttribute("st").toIntOrNull() ?: 0
            val wday = el.getAttribute("wday").toIntOrNull() ?: 0
            val mpos = el.getAttribute("mpos").toIntOrNull() ?: 0
            val wording = el.getAttribute("wording")
            val nameAttr = el.getAttribute("name")
            val name = if (nameAttr.isNotEmpty()) nameAttr else wording
            val memoAttr = el.getAttribute("memo")
            val memo = if (memoAttr.isNotEmpty()) memoAttr else wording
            val tags = el.getAttribute("tags")

            scheduled.add(Scheduled(key, flags, dateAttr, amount, account, dstAccount, payee, category, paymode, limit, every, unit, auto, next, st, wday, mpos, name, memo, tags))
        }

        return HomeBankData(version, d, properties, currency, accounts, categories, payees, transactions, scheduled)
    }
}
