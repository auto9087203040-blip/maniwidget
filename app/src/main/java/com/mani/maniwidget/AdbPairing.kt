package com.mani.maniwidget

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.IBinder
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import org.bouncycastle.asn1.DERNull
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.AlgorithmIdentifier
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.operator.ContentSigner
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.net.NetworkInterface
import java.security.*
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import kotlin.concurrent.thread

/** Key and certificate are saved, so pairing is needed only once. */
class AdbManager private constructor(context: Context) : AbsAdbConnectionManager() {
    private val key: PrivateKey
    private val cert: Certificate

    init {
        setApi(Build.VERSION.SDK_INT)
        val keyFile = File(context.noBackupFilesDir, "adb.key")
        val certFile = File(context.noBackupFilesDir, "adb.crt")
        if (keyFile.exists() && certFile.exists()) {
            key = KeyFactory.getInstance("RSA")
                .generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
            cert = certFile.inputStream().use {
                CertificateFactory.getInstance("X.509").generateCertificate(it)
            }
        } else {
            val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
            val name = X500Name("CN=ManiWidget")
            val now = System.currentTimeMillis()
            val builder = X509v3CertificateBuilder(
                name, BigInteger.valueOf(now), Date(now - 86_400_000L),
                Date(now + 3650L * 86_400_000L), name,
                SubjectPublicKeyInfo.getInstance(pair.public.encoded)
            )
            // Sign with Android's own Signature class
            val signer = object : ContentSigner {
                private val data = ByteArrayOutputStream()
                override fun getAlgorithmIdentifier() =
                    AlgorithmIdentifier(PKCSObjectIdentifiers.sha256WithRSAEncryption, DERNull.INSTANCE)
                override fun getOutputStream() = data
                override fun getSignature(): ByteArray = Signature.getInstance("SHA256withRSA").run {
                    initSign(pair.private)
                    update(data.toByteArray())
                    sign()
                }
            }
            key = pair.private
            cert = CertificateFactory.getInstance("X.509")
                .generateCertificate(builder.build(signer).encoded.inputStream())
            keyFile.writeBytes(key.encoded)
            certFile.writeBytes(cert.encoded)
        }
    }

    override fun getPrivateKey() = key
    override fun getCertificate() = cert
    override fun getDeviceName() = "ManiWidget"

    companion object {
        @Volatile private var instance: AdbManager? = null
        fun get(context: Context): AdbManager = instance ?: synchronized(this) {
            instance ?: AdbManager(context.applicationContext).also { instance = it }
        }

        /** Call from a background thread. */
        fun shell(context: Context, command: String) {
            val adb = get(context)
            if (!adb.isConnected) adb.connectTls(context.applicationContext, 10_000)
            adb.openStream("shell:$command").use { it.openInputStream().readBytes() }
        }
    }
}

/** Shows a notification where the 6-digit pairing code is typed. */
class PairingService : Service() {
    private val nsd by lazy { getSystemService(NsdManager::class.java) }
    private var listener: NsdManager.DiscoveryListener? = null
    @Volatile private var port = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.let { RemoteInput.getResultsFromIntent(it) }
            ?.getCharSequence(KEY_CODE)?.toString()?.trim()
        if (code == null) {
            val channel = NotificationChannel(CHANNEL, "Pairing", NotificationManager.IMPORTANCE_HIGH)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            val n = build("Open 'Pair device with pairing code'", false)
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            } else startForeground(ID, n)
            discover()
        } else if (port == 0) {
            show("Pairing port not found. Keep the pairing dialog open and retry", true)
        } else {
            show("Pairing…", false)
            thread {
                try {
                    check(AdbManager.get(this).pair("127.0.0.1", port, code)) { "Wrong code?" }
                    getSharedPreferences("mani_widget_setup_prefs", Context.MODE_PRIVATE).edit()
                        .putBoolean("step_9", true).putBoolean("step_10", true)
                        .putBoolean("helper_ready", true).apply()
                    finish("Paired successfully")
                } catch (e: Throwable) {
                    show("Failed: ${e.javaClass.simpleName}: ${e.message}", true)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun discover() {
        if (listener != null) return
        val found = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                @Suppress("DEPRECATION")
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(s: NsdServiceInfo, error: Int) {}
                    override fun onServiceResolved(s: NsdServiceInfo) {
                        // Accept only this phone, not another device on the same Wi-Fi
                        if (s.host != null && NetworkInterface.getByInetAddress(s.host) != null) {
                            port = s.port
                            show("Pairing service found. Enter the code", true)
                        }
                    }
                })
            }
            override fun onServiceLost(info: NsdServiceInfo) { port = 0 }
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, error: Int) {}
            override fun onStopDiscoveryFailed(type: String, error: Int) {}
        }
        listener = found
        nsd.discoverServices("_adb-tls-pairing._tcp", NsdManager.PROTOCOL_DNS_SD, found)
    }

    private fun build(text: String, input: Boolean): Notification {
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Mani Widget pairing")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
        if (input) {
            val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val reply = PendingIntent.getService(
                this, 1, Intent(this, PairingService::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or mutable
            )
            builder.addAction(
                Notification.Action.Builder(null, "Enter code", reply)
                    .addRemoteInput(RemoteInput.Builder(KEY_CODE).setLabel("6-digit code").build())
                    .build()
            )
        }
        return builder.build()
    }

    private fun show(text: String, input: Boolean) =
        getSystemService(NotificationManager::class.java).notify(ID, build(text, input))

    private fun finish(text: String) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        show(text, false)
        stopSelf()
    }

    override fun onDestroy() {
        listener?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        listener = null
    }

    private companion object {
        const val CHANNEL = "pairing"
        const val KEY_CODE = "code"
        const val ID = 41
    }
}
