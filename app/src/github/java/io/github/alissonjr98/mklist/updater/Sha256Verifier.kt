package io.github.alissonjr98.mklist.updater

import java.io.File
import java.security.MessageDigest

object Sha256Verifier {

    private val sha256HexRegex = Regex("""\b([a-fA-F0-9]{64})\b""")

    /**
     * Extrai o hash SHA-256 (64 caracteres hexadecimais) de um arquivo .sha256
     * (aceita formatos "<hash>  arquivo.apk" ou apenas "<hash>").
     */
    fun extractExpectedHash(rawChecksumContent: String): String? {
        return sha256HexRegex.find(rawChecksumContent)?.groupValues?.get(1)?.lowercase()
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    fun verifyFile(file: File, expectedHexHash: String): Boolean {
        val expected = extractExpectedHash(expectedHexHash) ?: return false
        val actual = computeFileSha256(file)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            expected.toByteArray(Charsets.US_ASCII)
        )
    }
}
