package com.iamvitaljt.bancosteno

import com.iamvitaljt.bancosteno.data.local.images.TransactionImageManager
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Payee
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TransactionImageManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testComputeFingerprintIsConsistentAndDistinct() {
        val accounts1 = listOf(
            Account(key = 1, name = "Banco"),
            Account(key = 2, name = "Efectivo")
        )
        val payees1 = listOf(
            Payee(key = 1, name = "Supermercado")
        )

        val hash1 = TransactionImageManager.computeFileFingerprint(accounts1, payees1)
        val hash2 = TransactionImageManager.computeFileFingerprint(accounts1, payees1)
        assertEquals(hash1, hash2)
        assertEquals(64, hash1.length) // SHA-256 hex string

        val accounts2 = listOf(
            Account(key = 1, name = "Otro Banco")
        )
        val hash3 = TransactionImageManager.computeFileFingerprint(accounts2, payees1)
        assertNotEquals(hash1, hash3)
    }

    @Test
    fun testFileOperations() {
        val root = tempFolder.newFolder("tx_images")
        val txFolder = File(root, "test_hash")
        txFolder.mkdirs()

        // Initially no image
        assertNull(TransactionImageManager.getImageFile(txFolder, 42))

        // Create an image file directly
        val imgFile = File(txFolder, "42.jpg")
        imgFile.writeText("fake-image-bytes")

        val found = TransactionImageManager.getImageFile(txFolder, 42)
        assertNotNull(found)
        assertEquals(imgFile.absolutePath, found?.absolutePath)

        // Delete image
        val deleted = TransactionImageManager.deleteImage(txFolder, 42)
        assertTrue(deleted)
        assertNull(TransactionImageManager.getImageFile(txFolder, 42))

        // Deleting non-existent returns false
        assertFalse(TransactionImageManager.deleteImage(txFolder, 42))
    }
}
