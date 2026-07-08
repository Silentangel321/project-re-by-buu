package com.honneybuu.tool.ui.utils

import android.content.Context
import android.net.Uri
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Locale

data class CertificateSummary(
    val alias: String,
    val subject: String,
    val issuer: String,
    val validFrom: String,
    val validTo: String,
    val signatureAlgorithm: String,
    val sha1: String,
    val sha256: String
)

data class KeystoreSummary(
    val type: String,
    val aliasCount: Int,
    val aliases: List<String>,
    val certificates: List<CertificateSummary>
)

fun loadKeystoreSummary(
    context: Context,
    uriString: String,
    password: CharArray,
    explicitType: String? = null
): KeystoreSummary {
    val uri = Uri.parse(uriString)
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Keystore konnte nicht gelesen werden")

    val type = explicitType ?: inferKeystoreType(uriString)
    val keystore = KeyStore.getInstance(type)
    keystore.load(bytes.inputStream(), password)

    val aliases = buildList {
        val enumeration = keystore.aliases()
        while (enumeration.hasMoreElements()) {
            add(enumeration.nextElement())
        }
    }.sorted()
    val factory = CertificateFactory.getInstance("X.509")
    val certificates = aliases.mapNotNull { alias ->
        val cert = keystore.getCertificate(alias) ?: return@mapNotNull null
        val x509 = factory.generateCertificate(cert.encoded.inputStream()) as? X509Certificate ?: return@mapNotNull null
        CertificateSummary(
            alias = alias,
            subject = x509.subjectX500Principal.name,
            issuer = x509.issuerX500Principal.name,
            validFrom = formatDate(x509.notBefore.time),
            validTo = formatDate(x509.notAfter.time),
            signatureAlgorithm = x509.sigAlgName,
            sha1 = digestBytes(cert.encoded, "SHA-1"),
            sha256 = digestBytes(cert.encoded, "SHA-256")
        )
    }

    return KeystoreSummary(
        type = type,
        aliasCount = aliases.size,
        aliases = aliases,
        certificates = certificates
    )
}

private fun inferKeystoreType(uriString: String): String {
    val lower = uriString.lowercase(Locale.ROOT)
    return when {
        lower.endsWith(".p12") || lower.endsWith(".pfx") -> "PKCS12"
        lower.endsWith(".bks") -> "BKS"
        else -> "JKS"
    }
}

private fun formatDate(time: Long): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(time)
}

private fun digestBytes(bytes: ByteArray, algorithm: String): String {
    val digest = MessageDigest.getInstance(algorithm)
    digest.update(bytes)
    return digest.digest().joinToString("") { "%02x".format(it) }
}
