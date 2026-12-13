package io.github.alissonjr98.mklist.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SemVerAndSha256Test {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun semVerComparator_comparesTagsCorrectly() {
        assertTrue(SemVerComparator.isRemoteNewer("v1.0.0", "0.1.0-debug"))
        assertTrue(SemVerComparator.isRemoteNewer("v1.10.0", "1.2.0"))
        assertTrue(SemVerComparator.isRemoteNewer("1.2.1", "v1.2.0"))
        assertFalse(SemVerComparator.isRemoteNewer("v1.2.0", "1.2.0"))
        assertFalse(SemVerComparator.isRemoteNewer("v1.1.9", "1.2.0"))
        assertFalse(SemVerComparator.isRemoteNewer("invalid-tag", "1.0.0"))
    }

    @Test
    fun sha256Verifier_extractsAndVerifiesFileIntegrity() {
        val sampleFile = File(tempFolder.root, "sample.apk").apply {
            writeText("MKlist test payload")
        }
        val expectedHash = Sha256Verifier.computeFileSha256(sampleFile)

        assertEquals(64, expectedHash.length)
        assertEquals(
            expectedHash,
            Sha256Verifier.extractExpectedHash("$expectedHash  mklist-v1.0.0.apk\n")
        )
        assertTrue(Sha256Verifier.verifyFile(sampleFile, "$expectedHash  mklist-v1.0.0.apk"))
        assertFalse(Sha256Verifier.verifyFile(sampleFile, "0".repeat(64)))
        assertNull(Sha256Verifier.extractExpectedHash("not-a-hash"))
    }
}
