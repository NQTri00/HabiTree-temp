package com.mamxanh.shared.model

import com.mamxanh.shared.data.sql.ProgressionBackupCodec
import com.mamxanh.shared.data.sql.buildFullAccessProgressionBackup
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProgressionBackupTest {
    @Test
    fun fullAccessProgressionBackupEncodesUnreadableUnder10KbAndAcceptsPlainJson() {
        val now = 1_797_600_000_000L
        val original = buildFullAccessProgressionBackup(now)

        // 1. Default encoded .htsave format: unreadable binary + SHA-256 protected + <10 KB
        val encoded = ProgressionBackupCodec.encode(original)
        assertTrue(ProgressionBackupCodec.isEncodedSave(encoded))
        assertTrue(ProgressionBackupCodec.isProgressionPayload(encoded))
        assertFalse(ProgressionBackupCodec.isProgressionJson(encoded))
        assertTrue(encoded.size < 10_240, "Expected <10 KB, got ${encoded.size} bytes")
        // Verify payload does not expose raw readable JSON fields
        val asLatin = encoded.decodeToString(throwOnInvalidSequence = false)
        assertFalse(asLatin.contains("can_gold"), "Encoded .htsave should not expose plaintext keys")

        val decoded = ProgressionBackupCodec.decode(encoded)
        assertEquals(original.schemaVersion, decoded.schemaVersion)
        assertEquals(1_000_000, decoded.profile.coins)
        assertEquals(WateringCanTier.GOLD.itemId, decoded.profile.equippedCan)
        assertEquals(original.trees.size, decoded.trees.size)
        assertTrue(decoded.trees.size >= 16, "Expected all production species, got ${decoded.trees.size}")
        assertEquals(original.inventory, decoded.inventory)
        assertEquals(original.collection, decoded.collection)
        assertEquals(original.plots, decoded.plots)

        // Tampering 1 byte must be rejected by SHA-256 check
        val tampered = encoded.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0x01).toByte()
        assertFailsWith<IllegalArgumentException> { ProgressionBackupCodec.decode(tampered) }

        // 2. Plain JSON import still works too
        val plainJson = ProgressionBackupCodec.encodeJson(original)
        assertTrue(ProgressionBackupCodec.isProgressionJson(plainJson))
        assertEquals(decoded, ProgressionBackupCodec.decode(plainJson))

        val exportPath = System.getenv("HABITREE_EXPORT_FULLACCESS_PATH")
        if (!exportPath.isNullOrBlank()) {
            File(exportPath).apply {
                parentFile?.mkdirs()
                writeBytes(encoded)
            }
        }
    }
}
