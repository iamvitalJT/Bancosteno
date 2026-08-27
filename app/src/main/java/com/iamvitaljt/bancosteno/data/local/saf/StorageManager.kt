package com.iamvitaljt.bancosteno.data.local.saf

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.iamvitaljt.bancosteno.data.local.xml.HomeBankXmlParser
import com.iamvitaljt.bancosteno.data.local.xml.HomeBankXmlWriter
import com.iamvitaljt.bancosteno.data.model.HomeBankData
import java.io.InputStream
import java.io.OutputStream

object StorageManager {

    fun takePersistableUriPermission(context: Context, uri: Uri) {
        val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun readHomeBankFile(context: Context, uri: Uri): HomeBankData? {
        takePersistableUriPermission(context, uri)
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                HomeBankXmlParser.parse(inputStream)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun writeHomeBankFile(context: Context, uri: Uri, data: HomeBankData): Boolean {
        takePersistableUriPermission(context, uri)
        return try {
            context.contentResolver.openOutputStream(uri, "wt")?.use { outputStream ->
                HomeBankXmlWriter.write(data, outputStream)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
