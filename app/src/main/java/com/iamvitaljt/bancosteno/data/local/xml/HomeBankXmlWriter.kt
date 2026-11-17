package com.iamvitaljt.bancosteno.data.local.xml

import com.iamvitaljt.bancosteno.data.model.HomeBankData
import com.iamvitaljt.bancosteno.data.model.Scheduled
import java.io.OutputStream
import java.util.Locale

object HomeBankXmlWriter {

    fun write(data: HomeBankData, outputStream: OutputStream) {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\"?>\n")
        sb.append("<homebank v=\"").append(escapeXml(data.version.ifEmpty { "1.6" })).append("\" d=\"").append(escapeXml(data.d.ifEmpty { "051002" })).append("\">\n")

        // <properties>
        sb.append("<properties title=\"").append(escapeXml(data.properties.title)).append("\"")
            .append(" curr=\"").append(if (data.properties.curr != 0) data.properties.curr else 1).append("\"")
            .append(" auto_smode=\"").append(data.properties.auto_smode).append("\"")
            .append(" auto_weekday=\"").append(data.properties.auto_weekday).append("\"")
            .append(" auto_nbmonths=\"").append(data.properties.auto_nbmonths).append("\"")
            .append(" earnbyh=\"").append(data.properties.earnbyh).append("\"")
            .append("/>\n")

        // <cur>
        val c = data.currency
        sb.append("<cur key=\"").append(if (c.key != 0) c.key else 1).append("\"")
            .append(" flags=\"").append(c.flags).append("\"")
            .append(" iso=\"").append(escapeXml(c.iso.ifBlank { "EUR" })).append("\"")
            .append(" name=\"").append(escapeXml(c.name.ifBlank { "Euro" })).append("\"")
            .append(" symb=\"").append(escapeXml(c.symbol.ifBlank { "€" })).append("\"")
            .append(" syprf=\"").append(c.syprf).append("\"")
            .append(" dchar=\"").append(escapeXml(c.decimalChar.ifBlank { "," })).append("\"")
            .append(" gchar=\"").append(escapeXml(c.groupingChar.ifBlank { "." })).append("\"")
            .append(" frac=\"").append(if (c.frac != 0) c.frac else 2).append("\"")
            .append(" rate=\"").append(formatDouble(c.rate)).append("\"")
            .append(" mdate=\"").append(c.mdate).append("\"")
            .append("/>\n")

        // <account>
        data.accounts.forEach { acc ->
            sb.append("<account key=\"").append(acc.key).append("\"")
            if (acc.flags != 0) sb.append(" flags=\"").append(acc.flags).append("\"")
            sb.append(" pos=\"").append(acc.pos).append("\"")
                .append(" type=\"").append(acc.type).append("\"")
                .append(" curr=\"").append(if (acc.curr != 0) acc.curr else 1).append("\"")
                .append(" name=\"").append(escapeXml(acc.name)).append("\"")
            if (acc.number.isNotEmpty()) sb.append(" number=\"").append(escapeXml(acc.number)).append("\"")
            if (acc.bank.isNotEmpty()) sb.append(" bank=\"").append(escapeXml(acc.bank)).append("\"")
            if (acc.grp != 0) sb.append(" grp=\"").append(acc.grp).append("\"")
            sb.append(" initial=\"").append(formatDouble(acc.initial)).append("\"")
                .append(" minimum=\"").append(formatDouble(acc.minimum)).append("\"")
                .append(" maximum=\"").append(formatDouble(acc.maximum)).append("\"/>\n")
        }

        // <cat>
        data.categories.forEach { cat ->
            val flags = cat.computedFlags
            sb.append("<cat key=\"").append(cat.key).append("\"")
            if (cat.parent != 0) sb.append(" parent=\"").append(cat.parent).append("\"")
            if (flags != 0) sb.append(" flags=\"").append(flags).append("\"")
            sb.append(" name=\"").append(escapeXml(cat.name)).append("\"")
            if (cat.b0 != null) sb.append(" b0=\"").append(formatDouble(cat.b0)).append("\"")
            if (cat.b1 != null) sb.append(" b1=\"").append(formatDouble(cat.b1)).append("\"")
            sb.append("/>\n")
        }

        // <pay>
        data.payees.forEach { pay ->
            sb.append("<pay key=\"").append(pay.key).append("\"")
                .append(" name=\"").append(escapeXml(pay.name)).append("\"")
            if (pay.category != 0) sb.append(" category=\"").append(pay.category).append("\"")
            if (pay.paymode != 0) sb.append(" paymode=\"").append(pay.paymode).append("\"")
            sb.append("/>\n")
        }

        // <ope>
        data.transactions.forEach { ope ->
            sb.append("<ope key=\"").append(ope.key).append("\"")
                .append(" date=\"").append(ope.date).append("\"")
                .append(" amount=\"").append(formatDouble(ope.amount)).append("\"")
                .append(" account=\"").append(ope.account).append("\"")
            if (ope.dst_account != 0) sb.append(" dst_account=\"").append(ope.dst_account).append("\"")
            if (ope.payee != 0) sb.append(" payee=\"").append(ope.payee).append("\"")
            if (ope.category != 0) sb.append(" category=\"").append(ope.category).append("\"")
            if (ope.paymode != 0) sb.append(" paymode=\"").append(ope.paymode).append("\"")
            if (ope.flags != 0) sb.append(" flags=\"").append(ope.flags).append("\"")
            if (ope.st != 0) sb.append(" st=\"").append(ope.st).append("\"")
            if (ope.kxfer != 0) sb.append(" kxfer=\"").append(ope.kxfer).append("\"")
            if (ope.tags.isNotEmpty()) sb.append(" tags=\"").append(escapeXml(ope.tags)).append("\"")
            if (ope.info.isNotEmpty()) sb.append(" info=\"").append(escapeXml(ope.info)).append("\"")
            val wording = ope.memo
            if (wording.isNotEmpty()) sb.append(" wording=\"").append(escapeXml(wording)).append("\"")
            sb.append("/>\n")
        }

        // <fav> for templates and scheduled transactions
        data.scheduled.forEach { sch ->
            sb.append("<fav key=\"").append(sch.key).append("\"")
            sb.append(" amount=\"").append(formatDouble(sch.amount)).append("\"")
            if (sch.account != 0) sb.append(" account=\"").append(sch.account).append("\"")
            if (sch.dst_account != 0) sb.append(" dst_account=\"").append(sch.dst_account).append("\"")
            if (sch.payee != 0) sb.append(" payee=\"").append(sch.payee).append("\"")
            if (sch.category != 0) sb.append(" category=\"").append(sch.category).append("\"")
            if (sch.paymode != 0) sb.append(" paymode=\"").append(sch.paymode).append("\"")
            val wordingText = sch.name.ifEmpty { sch.memo }
            if (wordingText.isNotEmpty()) sb.append(" wording=\"").append(escapeXml(wordingText)).append("\"")
            val isScheduled = (sch.flags and Scheduled.FLAG_TEMPLATE) == 0
            if (isScheduled) sb.append(" recflg=\"1\"")
            if (sch.flags != 0) sb.append(" flags=\"").append(sch.flags).append("\"")
            if (sch.st != 0) sb.append(" st=\"").append(sch.st).append("\"")
            if (sch.next != 0L || sch.date != 0L) {
                val d = if (sch.next != 0L) sch.next else sch.date
                sb.append(" nextdate=\"").append(d).append("\"")
            }
            sb.append(" every=\"").append(if (sch.every > 0) sch.every else 1).append("\"")
            sb.append(" unit=\"").append(if (sch.unit >= 0) sch.unit else 2).append("\"")
            if (sch.wday != 0) sb.append(" wday=\"").append(sch.wday).append("\"")
            if (sch.wday != 0) sb.append(" mpos=\"").append(sch.mpos).append("\"")
            if (sch.limit != 0) sb.append(" limit=\"").append(sch.limit).append("\"")
            if (sch.tags.isNotEmpty()) sb.append(" tags=\"").append(escapeXml(sch.tags)).append("\"")
            sb.append("/>\n")
        }

        sb.append("</homebank>\n")
        outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun escapeXml(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun formatDouble(value: Double): String {
        if (value == 0.0) return "0"
        val formatted = String.format(Locale.US, "%.2f", value)
        return if (formatted.endsWith(".00")) {
            formatted.substring(0, formatted.length - 3)
        } else {
            formatted
        }
    }
}
