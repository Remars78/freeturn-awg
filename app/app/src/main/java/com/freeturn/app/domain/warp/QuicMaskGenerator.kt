package com.freeturn.app.domain.warp

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Порт quic.js из https://warp-generation-config.github.io/ (level = 3).
 * Генерирует зашифрованный QUIC Initial пакет с указанным SNI для параметра I1.
 */
object QuicMaskGenerator {
    private val QUIC_V1_INITIAL_SALT = byteArrayOf(
        0x38, 0x76, 0x2c, 0xf7.toByte(), 0xf5.toByte(), 0x59, 0x34, 0xb3.toByte(),
        0x4d, 0x17, 0x9a.toByte(), 0xe6.toByte(), 0xa4.toByte(), 0xc8.toByte(),
        0x0c, 0xad.toByte(), 0xcc.toByte(), 0xbb.toByte(), 0x7f, 0x0a
    )

    private val secureRandom = SecureRandom()

    fun generateI1(sni: String, random: ByteArray? = null, dcid: ByteArray? = null): String {
        val hex = generatePacketHex(sni.trim(), random, dcid)
        return "I1 = <b 0x$hex>"
    }

    fun generatePacketHex(sni: String, random: ByteArray? = null, dcid: ByteArray? = null): String {
        val dcidBytes = dcid ?: ByteArray(1).also { secureRandom.nextBytes(it) }
        val scidBytes = ByteArray(0)
        val tokenBytes = ByteArray(0)
        val pknBytes = byteArrayOf(0x00)
        val clientHello = tlsClientHelloSniOnly(sni, random)
        // level = 3 из generateQuicMask() в script.js: [0, 1, 38, Infinity]
        val payload = concat(
            cryptoFrame(clientHello.copyOfRange(0, 1), offset = 0),
            cryptoFrame(clientHello.copyOfRange(38, clientHello.size), offset = 38)
        )
        val packet = quicInitial(dcidBytes, scidBytes, tokenBytes, pknBytes, payload, padTo = 0)
        return packet.toHex()
    }

    private fun quicInitial(
        dcid: ByteArray,
        scid: ByteArray,
        token: ByteArray,
        pkn: ByteArray,
        payload: ByteArray,
        padTo: Int
    ): ByteArray {
        val paddingLength = measurePadding(dcid.size, scid.size, token.size, pkn.size, payload.size, padTo)
        val header = concat(
            byteArrayOf((0xC0 or (pkn.size - 1)).toByte(), 0, 0, 0, 1),
            str8(dcid),
            str8(scid),
            str8(token),
            varint(pkn.size + payload.size + paddingLength + 16),
            pkn
        )

        val initSecret = hmacSha256(QUIC_V1_INITIAL_SALT, dcid)
        val clientSecret = hkdfExpandLabel(initSecret, 32, "client in")
        val quicKey = hkdfExpandLabel(clientSecret, 16, "quic key")
        val quicIv = hkdfExpandLabel(clientSecret, 12, "quic iv")
        val quicHp = hkdfExpandLabel(clientSecret, 16, "quic hp")

        for (i in pkn.indices) {
            quicIv[12 - pkn.size + i] = (quicIv[12 - pkn.size + i].toInt() xor pkn[i].toInt()).toByte()
        }

        val paddedPayload = if (paddingLength > 0) payload + ByteArray(paddingLength) else payload
        val encrypted = encryptAesGcm(quicKey, paddedPayload, quicIv, header)

        val sampleStart = 4 - pkn.size
        val sample = encrypted.copyOfRange(sampleStart, sampleStart + 16)
        val mask = deriveHpMask(quicHp, sample)
        mask[0] = (mask[0].toInt() and 0x0F).toByte()

        header[0] = (header[0].toInt() xor mask[0].toInt()).toByte()
        val pknOffset = header.size - pkn.size
        for (i in pkn.indices) {
            header[pknOffset + i] = (header[pknOffset + i].toInt() xor mask[1 + i].toInt()).toByte()
        }

        return concat(header, encrypted)
    }

    private fun measurePadding(
        dcidLength: Int,
        scidLength: Int,
        tokenLength: Int,
        pknLength: Int,
        payloadLength: Int,
        padTo: Int
    ): Int {
        val baseHeader = 8 + dcidLength + scidLength + tokenLength + pknLength
        val tagLength = 16
        var padding = 0
        fun overall() = baseHeader +
            varintLength(pknLength + payloadLength + padding + tagLength) +
            payloadLength + padding + tagLength

        var total = overall()
        if (total < padTo) {
            padding = padTo - total
            while (padding > 0 && overall() > padTo) padding--
            if (overall() < padTo) padding++
        }
        if (pknLength + payloadLength + padding + tagLength < 20) {
            padding = 20 - pknLength - payloadLength - tagLength
        }
        return padding
    }

    private fun tlsClientHelloSniOnly(sni: String, predefinedRandom: ByteArray?): ByteArray {
        val randomBytes = predefinedRandom ?: ByteArray(32).also { secureRandom.nextBytes(it) }
        require(randomBytes.size == 32) { "TLS random must be 32 bytes" }
        val body = concat(
            byteArrayOf(0x03, 0x03),
            randomBytes,
            byteArrayOf(0, 0, 0, 0),
            str16(tlsExtSni(sni))
        )
        val out = ByteArray(4 + body.size)
        ByteBuffer.wrap(out).putInt(0, body.size)
        out[0] = 0x01
        System.arraycopy(body, 0, out, 4, body.size)
        return out
    }

    private fun tlsExtSni(sni: String): ByteArray {
        val sniBuf = str16(sni.toByteArray(Charsets.UTF_8))
        val ext = ByteArray(3 + sniBuf.size)
        ByteBuffer.wrap(ext).putShort(0, (sniBuf.size + 1).toShort())
        ext[2] = 0
        System.arraycopy(sniBuf, 0, ext, 3, sniBuf.size)
        return tlsExt(0, ext)
    }

    private fun tlsExt(code: Int, content: ByteArray): ByteArray {
        val out = ByteArray(4 + content.size)
        val bb = ByteBuffer.wrap(out)
        bb.putShort(0, code.toShort())
        bb.putShort(2, content.size.toShort())
        System.arraycopy(content, 0, out, 4, content.size)
        return out
    }

    private fun cryptoFrame(data: ByteArray, offset: Int): ByteArray = concat(
        byteArrayOf(0x06),
        varint(offset),
        varint(data.size),
        data
    )

    private fun str8(data: ByteArray): ByteArray {
        val out = ByteArray(1 + data.size)
        out[0] = data.size.toByte()
        System.arraycopy(data, 0, out, 1, data.size)
        return out
    }

    private fun str16(data: ByteArray): ByteArray {
        val out = ByteArray(2 + data.size)
        ByteBuffer.wrap(out).putShort(0, data.size.toShort())
        System.arraycopy(data, 0, out, 2, data.size)
        return out
    }

    private fun varint(x: Int): ByteArray = when {
        x < 0x40 -> byteArrayOf(x.toByte())
        x < 0x4000 -> ByteArray(2).also {
            ByteBuffer.wrap(it).putShort(0, x.toShort())
            it[0] = (it[0].toInt() or 0x40).toByte()
        }
        else -> ByteArray(4).also {
            ByteBuffer.wrap(it).putInt(0, x)
            it[0] = (it[0].toInt() or 0x80).toByte()
        }
    }

    private fun varintLength(x: Int): Int = when {
        x < 0x40 -> 1
        x < 0x4000 -> 2
        x < 0x40000000 -> 4
        else -> 8
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun hkdfExpandLabel(key: ByteArray, length: Int, label: String): ByteArray {
        val labelBytes = str8("tls13 $label".toByteArray(Charsets.UTF_8))
        val contextBytes = str8(ByteArray(0))
        val info = ByteArray(2 + labelBytes.size + contextBytes.size + 1)
        ByteBuffer.wrap(info).putShort(0, length.toShort())
        System.arraycopy(labelBytes, 0, info, 2, labelBytes.size)
        System.arraycopy(contextBytes, 0, info, 2 + labelBytes.size, contextBytes.size)
        info[info.lastIndex] = 0x01
        return hmacSha256(key, info).copyOfRange(0, length)
    }

    private fun encryptAesGcm(key: ByteArray, payload: ByteArray, iv: ByteArray, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(payload)
    }

    private fun deriveHpMask(key: ByteArray, sample: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        return cipher.doFinal(sample)
    }

    private fun concat(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(parts.sumOf { it.size })
        parts.forEach { out.write(it) }
        return out.toByteArray()
    }

    private fun ByteArray.toHex(): String {
        val hex = CharArray(size * 2)
        val chars = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            hex[i * 2] = chars[v ushr 4]
            hex[i * 2 + 1] = chars[v and 0x0F]
        }
        return String(hex)
    }
}
