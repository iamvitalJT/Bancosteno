package com.iamvitaljt.bancosteno.data.local.images

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Payee
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

object TransactionImageManager {

    /**
     * Computes a deterministic SHA-256 fingerprint from the accounts and payees in the file.
     * This ensures that images for a given accounting book are securely stored in their own
     * isolated folder in Android/data/<pkg>/files/tx_images/<hash>.
     */
    fun computeFileFingerprint(accounts: List<Account>, payees: List<Payee>): String {
        val raw = buildString {
            append("accounts:")
            accounts.sortedBy { it.key }.forEach {
                append("${it.key}:${it.name.trim()};")
            }
            append("|payees:")
            payees.sortedBy { it.key }.forEach {
                append("${it.key}:${it.name.trim()};")
            }
        }

        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(raw.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Returns the dedicated directory for storing transaction images for the current file.
     * Creates the directory if it does not exist yet.
     */
    fun getImagesFolder(context: Context, accounts: List<Account>, payees: List<Payee>): File {
        val hash = computeFileFingerprint(accounts, payees)
        val baseDir = context.getExternalFilesDir("tx_images") ?: File(context.filesDir, "tx_images")
        val folder = File(baseDir, hash)
        if (!folder.exists()) {
            folder.mkdirs()
        }
        return folder
    }

    /**
     * Checks if an image exists for the given transaction ID and returns the File, or null.
     */
    fun getImageFile(folder: File?, transactionId: Int, isTemplate: Boolean = false): File? {
        if (folder == null || transactionId <= 0 || !folder.exists()) return null
        val fileName = if (isTemplate) "P$transactionId.jpg" else "$transactionId.jpg"
        val file = File(folder, fileName)
        return if (file.exists() && file.length() > 0) file else null
    }

    /**
     * Copies the image from sourceUri into the file's folder, named as <transactionId>.jpg (or P<id>.jpg for templates).
     * Replaces any existing file for this transaction.
     */
    fun saveImage(context: Context, folder: File, transactionId: Int, sourceUri: Uri, isTemplate: Boolean = false): Boolean {
        if (transactionId <= 0) return false
        return try {
            if (!folder.exists()) folder.mkdirs()
            val fileName = if (isTemplate) "P$transactionId.jpg" else "$transactionId.jpg"
            val targetFile = File(folder, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Deletes the image associated with the transaction ID, if one exists.
     */
    fun deleteImage(folder: File?, transactionId: Int, isTemplate: Boolean = false): Boolean {
        if (folder == null || transactionId <= 0 || !folder.exists()) return false
        val fileName = if (isTemplate) "P$transactionId.jpg" else "$transactionId.jpg"
        val file = File(folder, fileName)
        return if (file.exists()) {
            file.delete()
        } else {
            false
        }
    }

    /**
     * Deletes all images stored in the folder for this file.
     */
    fun deleteAllImages(folder: File?): Boolean {
        if (folder == null || !folder.exists()) return false
        return try {
            folder.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Launches the system gallery or photo viewer app to view the transaction image using FileProvider.
     */
    fun openImageInGallery(context: Context, imageFile: File) {
        try {
            if (!imageFile.exists()) {
                Toast.makeText(context, context.getString(R.string.image_not_found), Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.btn_view_image)))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.image_not_found), Toast.LENGTH_SHORT).show()
        }
    }
}
