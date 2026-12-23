package payin.commons.service

import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory

/** Contexto TLS que confia só nos certificados do arquivo PEM. */
internal fun sslContextOf(pem: Path): SSLContext {
    val factory = CertificateFactory.getInstance("X.509")
    val certificates = Files.newInputStream(pem).use { factory.generateCertificates(it) }
    val store = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null) }
    certificates.forEachIndexed { i, certificate -> store.setCertificateEntry("ca-$i", certificate) }
    val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(store) }
    return SSLContext.getInstance("TLS").apply { init(null, trust.trustManagers, null) }
}
