package com.gravity.browser.extensions

import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.zip.ZipInputStream

/**
 * Native Android port of Chromium's `components/crx_file` package verification and extraction.
 * Supports:
 *  - CRX3 (`Cr24`, version 3) with protobuf CrxFileHeader parsing, strict RSA/ECDSA proof
 *    verification against the CRX3 SignedData prefix, and cryptographic binding between
 *    `signed_header_data.crx_id` and the verified publisher public key.
 *  - CRX2 (`Cr24`, version 2) with strict SHA1withRSA verification and public-key SHA-256 ID derivation.
 *  - Standard unpacked Chrome extension `.zip` archives with Zip Slip protection, decompressed
 *    size limits, and automatic single-root folder flattening (e.g., uBlock0.chromium.zip).
 */
object CrxPackageVerifier {

    private const val CRX_MAGIC = 0x34327243 // "Cr24" little-endian
    private val CRX3_SIGNED_DATA_PREFIX = "CRX3 SignedData\u0000".toByteArray(Charsets.US_ASCII)
    private const val MAX_ARCHIVE_BYTES = 64 * 1024 * 1024 // 64 MB compressed cap
    private const val MAX_EXTRACTED_BYTES = 128L * 1024L * 1024L // 128 MB decompressed zip-bomb cap
    private const val MAX_EXTRACTED_FILES = 5000

    fun unpackAndVerify(
        inputStream: InputStream,
        sourceFileName: String,
        stagingRootDir: File
    ): Pair<CrxUnpackResult, File> {
        val rawBytes = readBounded(inputStream, MAX_ARCHIVE_BYTES)
        if (rawBytes.size < 12) {
            throw IllegalArgumentException("File is too small to be a valid CRX or ZIP extension.")
        }

        val magic = ByteBuffer.wrap(rawBytes, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val format: ExtensionPackageFormat
        val extensionId: String
        val signatureVerified: Boolean
        val verificationNote: String
        val zipOffset: Int

        if (magic == CRX_MAGIC) {
            val version = ByteBuffer.wrap(rawBytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            when (version) {
                3 -> {
                    format = ExtensionPackageFormat.CRX3
                    val headerSize = ByteBuffer.wrap(rawBytes, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    if (headerSize <= 0 || 12L + headerSize >= rawBytes.size) {
                        throw IllegalArgumentException("Invalid CRX3 header length.")
                    }
                    zipOffset = 12 + headerSize
                    val headerBytes = rawBytes.copyOfRange(12, zipOffset)
                    val parsed = parseCrx3Header(headerBytes)
                    val verified = verifyCrx3Proofs(parsed, rawBytes, zipOffset)
                    if (!verified) {
                        throw SecurityException(
                            "CRX3 cryptographic signature verification failed (invalid proof or crx_id mismatch)."
                        )
                    }
                    val crxIdBytes = parsed.crxId
                        ?: throw SecurityException("CRX3 signed_header_data is missing crx_id.")
                    extensionId = bytesToChromiumId(crxIdBytes)
                    signatureVerified = true
                    verificationNote = "CRX3 cryptographic signature verified (${parsed.proofs.size} proof(s))"
                }

                2 -> {
                    format = ExtensionPackageFormat.CRX2
                    if (rawBytes.size < 16) {
                        throw IllegalArgumentException("Truncated CRX2 header.")
                    }
                    val pubKeyLen = ByteBuffer.wrap(rawBytes, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    val sigLen = ByteBuffer.wrap(rawBytes, 12, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    if (pubKeyLen <= 0 || sigLen <= 0 || 16L + pubKeyLen + sigLen >= rawBytes.size) {
                        throw IllegalArgumentException("Invalid CRX2 key/signature lengths.")
                    }
                    val pubKey = rawBytes.copyOfRange(16, 16 + pubKeyLen)
                    val sig = rawBytes.copyOfRange(16 + pubKeyLen, 16 + pubKeyLen + sigLen)
                    zipOffset = 16 + pubKeyLen + sigLen
                    extensionId = publicKeyToChromiumId(pubKey)
                    val verified = verifyRsaSignature(
                        algorithm = "SHA1withRSA",
                        publicKeyDer = pubKey,
                        signatureBytes = sig,
                        payload = rawBytes,
                        payloadOffset = zipOffset
                    )
                    if (!verified) {
                        throw SecurityException("CRX2 RSA signature verification failed.")
                    }
                    signatureVerified = true
                    verificationNote = "CRX2 SHA1withRSA signature verified"
                }

                else -> throw IllegalArgumentException("Unsupported CRX version: $version")
            }
        } else if (rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()) {
            // Standard unsigned ZIP package ("PK") — developer / sideloaded archive
            format = ExtensionPackageFormat.ZIP
            zipOffset = 0
            extensionId = sha256ToChromiumId("zip:$sourceFileName".toByteArray(Charsets.UTF_8))
            signatureVerified = false
            verificationNote = "Unsigned ZIP extension archive"
        } else {
            throw IllegalArgumentException("Unsupported package format. Select a .crx or .zip Chrome extension.")
        }

        val targetDir = File(stagingRootDir, "staging_${extensionId}_${System.currentTimeMillis()}").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        val extractedCount = extractZipSafely(
            zipBytes = rawBytes,
            offset = zipOffset,
            destDir = targetDir
        )
        if (extractedCount == 0) {
            targetDir.deleteRecursively()
            throw IllegalArgumentException("Archive contains no extractable extension files.")
        }

        // Flatten single wrapper directory if manifest.json sits one level down (e.g., uBlock0.chromium/manifest.json)
        val normalizedRoot = locateManifestRoot(targetDir)
            ?: run {
                targetDir.deleteRecursively()
                throw IllegalArgumentException("No manifest.json found inside this extension archive.")
            }

        val result = CrxUnpackResult(
            extensionId = extensionId,
            format = format,
            signatureVerified = signatureVerified,
            verificationNote = verificationNote,
            extractedFileCount = extractedCount
        )
        return result to normalizedRoot
    }

    private data class Crx3Proof(
        val publicKey: ByteArray,
        val signature: ByteArray,
        val isEcdsa: Boolean
    )

    private data class ParsedCrx3Header(
        val proofs: List<Crx3Proof>,
        val signedHeaderData: ByteArray?,
        val crxId: ByteArray?
    )

    /**
     * Minimal protobuf wire parser for Chromium's `crx_file.CrxFileHeader`:
     *   field 2 (bytes): sha256_with_rsa AsymmetricKeyProof (field 1: public_key, field 2: signature)
     *   field 3 (bytes): sha256_with_ecdsa AsymmetricKeyProof
     *   field 10000 (bytes): signed_header_data (SignedData -> field 1: crx_id)
     */
    private fun parseCrx3Header(headerBytes: ByteArray): ParsedCrx3Header {
        val proofs = mutableListOf<Crx3Proof>()
        var signedHeaderData: ByteArray? = null
        var pos = 0

        while (pos < headerBytes.size) {
            val (tag, nextPos) = readVarint(headerBytes, pos) ?: break
            pos = nextPos
            val fieldNumber = (tag ushr 3).toInt()
            val wireType = (tag and 0x7L).toInt()

            when (wireType) {
                0 -> {
                    val (_, afterVal) = readVarint(headerBytes, pos) ?: break
                    pos = afterVal
                }

                2 -> {
                    val (lenLong, afterLen) = readVarint(headerBytes, pos) ?: break
                    val len = lenLong.toInt()
                    if (len < 0 || afterLen + len > headerBytes.size) break
                    val slice = headerBytes.copyOfRange(afterLen, afterLen + len)
                    pos = afterLen + len

                    when (fieldNumber) {
                        2 -> parseKeyProof(slice, isEcdsa = false)?.let { proofs.add(it) }
                        3 -> parseKeyProof(slice, isEcdsa = true)?.let { proofs.add(it) }
                        10000 -> signedHeaderData = slice
                    }
                }

                1 -> pos += 8
                5 -> pos += 4
                else -> break
            }
        }

        val crxId = signedHeaderData?.let { parseSignedDataCrxId(it) }
        return ParsedCrx3Header(proofs = proofs, signedHeaderData = signedHeaderData, crxId = crxId)
    }

    private fun parseKeyProof(bytes: ByteArray, isEcdsa: Boolean): Crx3Proof? {
        var pubKey: ByteArray? = null
        var sig: ByteArray? = null
        var pos = 0
        while (pos < bytes.size) {
            val (tag, nextPos) = readVarint(bytes, pos) ?: break
            pos = nextPos
            val fieldNumber = (tag ushr 3).toInt()
            val wireType = (tag and 0x7L).toInt()
            if (wireType == 2) {
                val (lenLong, afterLen) = readVarint(bytes, pos) ?: break
                val len = lenLong.toInt()
                if (len < 0 || afterLen + len > bytes.size) break
                val slice = bytes.copyOfRange(afterLen, afterLen + len)
                pos = afterLen + len
                if (fieldNumber == 1) pubKey = slice
                else if (fieldNumber == 2) sig = slice
            } else {
                break
            }
        }
        return if (pubKey != null && sig != null) Crx3Proof(pubKey, sig, isEcdsa) else null
    }

    private fun parseSignedDataCrxId(bytes: ByteArray): ByteArray? {
        var pos = 0
        while (pos < bytes.size) {
            val (tag, nextPos) = readVarint(bytes, pos) ?: break
            pos = nextPos
            val fieldNumber = (tag ushr 3).toInt()
            val wireType = (tag and 0x7L).toInt()
            if (wireType == 2) {
                val (lenLong, afterLen) = readVarint(bytes, pos) ?: break
                val len = lenLong.toInt()
                if (len < 0 || afterLen + len > bytes.size) break
                val slice = bytes.copyOfRange(afterLen, afterLen + len)
                pos = afterLen + len
                if (fieldNumber == 1) return slice
            } else {
                break
            }
        }
        return null
    }

    private fun readVarint(bytes: ByteArray, start: Int): Pair<Long, Int>? {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < bytes.size && shift < 64) {
            val b = bytes[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        return null
    }

    /**
     * Strict Chromium CRX3 verification (`components/crx_file/crx_verifier.cc`):
     *  1. `signed_header_data` and 16-byte `crx_id` must be present.
     *  2. Every AsymmetricKeyProof in `header.proofs` must cryptographically verify over
     *     `"CRX3 SignedData\0" + LE32(signed_header_data.size) + signed_header_data + zip`.
     *  3. At least one verified proof's public key must hash (`SHA-256(key)[0..15]`) to `crx_id`,
     *     preventing extension-ID spoofing attacks.
     */
    private fun verifyCrx3Proofs(
        header: ParsedCrx3Header,
        fullBytes: ByteArray,
        zipOffset: Int
    ): Boolean {
        val signedData = header.signedHeaderData ?: return false
        val expectedCrxId = header.crxId ?: return false
        if (expectedCrxId.size != 16 || header.proofs.isEmpty()) return false

        val lenLe = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(signedData.size).array()
        var matchedCrxIdKey = false

        for (proof in header.proofs) {
            val valid = runCatching {
                val keyAlg = if (proof.isEcdsa) "EC" else "RSA"
                val sigAlg = if (proof.isEcdsa) "SHA256withECDSA" else "SHA256withRSA"
                val pubKey = KeyFactory.getInstance(keyAlg).generatePublic(X509EncodedKeySpec(proof.publicKey))
                val verifier = Signature.getInstance(sigAlg)
                verifier.initVerify(pubKey)
                verifier.update(CRX3_SIGNED_DATA_PREFIX)
                verifier.update(lenLe)
                verifier.update(signedData)
                verifier.update(fullBytes, zipOffset, fullBytes.size - zipOffset)
                verifier.verify(proof.signature)
            }.getOrDefault(false)

            if (!valid) return false

            val keyHash16 = MessageDigest.getInstance("SHA-256")
                .digest(proof.publicKey)
                .copyOfRange(0, 16)
            if (MessageDigest.isEqual(keyHash16, expectedCrxId)) {
                matchedCrxIdKey = true
            }
        }
        return matchedCrxIdKey
    }

    private fun verifyRsaSignature(
        algorithm: String,
        publicKeyDer: ByteArray,
        signatureBytes: ByteArray,
        payload: ByteArray,
        payloadOffset: Int
    ): Boolean = runCatching {
        val pubKey = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(publicKeyDer))
        val verifier = Signature.getInstance(algorithm)
        verifier.initVerify(pubKey)
        verifier.update(payload, payloadOffset, payload.size - payloadOffset)
        verifier.verify(signatureBytes)
    }.getOrDefault(false)

    private fun extractZipSafely(
        zipBytes: ByteArray,
        offset: Int,
        destDir: File
    ): Int {
        val canonicalRoot = destDir.canonicalPath + File.separator
        var count = 0
        var totalExtractedBytes = 0L
        val buffer = ByteArray(16 * 1024)

        ZipInputStream(ByteArrayInputStream(zipBytes, offset, zipBytes.size - offset)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null && count < MAX_EXTRACTED_FILES) {
                val rawName = entry.name.replace('\\', '/').trimStart('/')
                val segments = rawName.split('/').filter { it.isNotEmpty() }
                val unsafe = segments.isEmpty() || segments.any { it == ".." || it == "." }
                if (!unsafe) {
                    val outFile = File(destDir, segments.joinToString(File.separator))
                    val canonicalOut = outFile.canonicalPath
                    if (canonicalOut.startsWith(canonicalRoot)) {
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { out ->
                                while (true) {
                                    val n = zis.read(buffer)
                                    if (n <= 0) break
                                    totalExtractedBytes += n
                                    if (totalExtractedBytes > MAX_EXTRACTED_BYTES) {
                                        throw SecurityException("Extension archive exceeds 128 MB unpacked size limit.")
                                    }
                                    out.write(buffer, 0, n)
                                }
                            }
                            count++
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return count
    }

    private fun locateManifestRoot(dir: File): File? {
        if (File(dir, "manifest.json").isFile) return dir
        val children = dir.listFiles()?.filter { !it.name.startsWith(".") && it.name != "__MACOSX" }.orEmpty()
        if (children.size == 1 && children.first().isDirectory) {
            val nested = children.first()
            if (File(nested, "manifest.json").isFile) return nested
        }
        return null
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
        val chunks = mutableListOf<ByteArray>()
        var total = 0
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Extension archive exceeds 64 MB safety limit.")
            }
            chunks.add(buffer.copyOf(read))
        }
        val out = ByteArray(total)
        var offset = 0
        for (chunk in chunks) {
            System.arraycopy(chunk, 0, out, offset, chunk.size)
            offset += chunk.size
        }
        return out
    }

    /** Chromium's exact `a`–`p` base-16 extension ID alphabet from first 16 bytes of SHA-256. */
    fun publicKeyToChromiumId(pubKey: ByteArray): String = sha256ToChromiumId(pubKey)

    fun sha256ToChromiumId(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return bytesToChromiumId(digest.copyOfRange(0, 16))
    }

    fun bytesToChromiumId(first16Bytes: ByteArray): String {
        val sb = StringBuilder(32)
        for (i in 0 until minOf(16, first16Bytes.size)) {
            val b = first16Bytes[i].toInt() and 0xFF
            sb.append(('a'.code + ((b ushr 4) and 0x0F)).toChar())
            sb.append(('a'.code + (b and 0x0F)).toChar())
        }
        return sb.toString()
    }
}
