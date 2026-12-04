package app.takes

import java.io.ByteArrayInputStream
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.spec.ECGenParameterSpec
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocketFactory

/**
 * Ephemeral self-signed TLS identity generated per AI Server session.
 * The clipboard instructions carry its public SPKI SHA-256 pin.
 */
internal class RemoteEditorIdentity private constructor(
    val socketFactory: SSLServerSocketFactory,
    val pin: String,
) {
    companion object {
        fun create(): RemoteEditorIdentity {
            val kpg = KeyPairGenerator.getInstance("EC")
            kpg.initialize(ECGenParameterSpec("secp256r1"))
            val pair = kpg.generateKeyPair()
            val spki = pair.public.encoded

            // ecdsa-with-SHA256 OID 1.2.840.10045.4.3.2
            val sigAlg = byteArrayOf(0x30, 0x0a, 0x06, 0x08, 0x2a, 0x86.toByte(), 0x48, 0xce.toByte(), 0x3d, 0x04, 0x03, 0x02)
            val cn = der(0x30, der(0x31, der(0x30, byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03) + der(0x0c, "Takes".toByteArray(Charsets.UTF_8)))))
            val clock = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val now = System.currentTimeMillis()
            val validity = der(0x30, der(0x17, clock.format(Date(now - 3_600_000L)).toByteArray()) + der(0x17, clock.format(Date(now + 7L * 86_400_000L)).toByteArray()))
            val digest = MessageDigest.getInstance("SHA-256").digest(spki)
            val serial = byteArrayOf(0x01) + digest.copyOf(15)
            val tbs = der(0x30, der(0x02, serial) + sigAlg + cn + validity + cn + spki)

            val sig = Signature.getInstance("SHA256withECDSA").apply {
                initSign(pair.private)
                update(tbs)
            }.sign()
            val certDer = der(0x30, tbs + sigAlg + der(0x03, byteArrayOf(0x00) + sig))
            val cert = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(certDer))

            val pass = CharArray(0)
            val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null, null)
                setKeyEntry("ai-server", pair.private, pass, arrayOf(cert))
            }
            val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(ks, pass) }
            val ssl = SSLContext.getInstance("TLS").apply { init(kmf.keyManagers, null, null) }
            val pin = "sha256//" + Base64.getEncoder().encodeToString(digest)
            return RemoteEditorIdentity(ssl.serverSocketFactory, pin)
        }

        private fun der(tag: Int, body: ByteArray): ByteArray {
            val len = body.size
            val lenBytes = if (len < 128) {
                byteArrayOf(len.toByte())
            } else {
                val tmp = ArrayList<Byte>(4)
                var v = len
                while (v > 0) {
                    tmp.add(0, (v and 0xFF).toByte())
                    v = v ushr 8
                }
                byteArrayOf((0x80 or tmp.size).toByte()) + tmp.toByteArray()
            }
            return byteArrayOf(tag.toByte()) + lenBytes + body
        }
    }
}
