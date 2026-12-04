// Ported from SadykovIV/headswap_desk (GPL-3.0), author Ildar Sadykov: Kadb pairing and the keystore-held ADB identity.
package org.headswap.tablet

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.flyfishxu.kadb.Kadb
import com.flyfishxu.kadb.cert.KadbCert
import com.flyfishxu.kadb.cert.KadbPrivateKeyStore
import com.flyfishxu.kadb.stream.AdbStream
import kotlinx.coroutines.runBlocking
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec


internal class TabletAdb(context: Context, host: String, port: Int): AutoCloseable {
    private val client: Kadb
    init {
        configure(context)
        client = Kadb.create(host, port, connectTimeout = 5000, socketTimeout = 0)
    }
    fun startBridge() {
        val base = "com.yegorkapomidorka.headswap"
        val profiles = listOf("$base.smoke", base)
        val user = client.shell("am get-current-user").output.trim().toIntOrNull()
            ?: throw java.io.IOException("اتصل ADB، لكن تعذّر تحديد مستخدم الهاتف الحالي.")
        val failures = mutableListOf<String>()
        for (pkg in profiles) {
            val installed = client.shell("pm path --user $user $pkg")
            if (installed.output.lineSequence().none { it.startsWith("package:") }) continue
            val result = client.shell("am start-foreground-service --user $user -n $pkg/$base.BridgeService --ez debug_tcp6 true")
            val lines = result.allOutput.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            val error = lines.firstOrNull { it.startsWith("Error", true) || it.contains("Permission Denial", true) ||
                it.contains("SecurityException") || it.contains("not allowed", true) || it.startsWith("Exception") }
            if (result.exitCode == 0 && error == null) return
            val detail = (error ?: lines.lastOrNull() ?: "exit="+result.exitCode).take(220)
            failures.add("$pkg — $detail")
        }
        if (failures.isEmpty()) throw java.io.IOException("اتصل ADB، ولم يظهر HeadSwap في حساب الهاتف الحالي. ثبّت نسخة الهاتف وافتحها.")
        throw java.io.IOException("اتصل ADB، لكن الهاتف رفض تشغيل خدمة الاختبار. ثبّت Stream-Phone-smoke.apk وافتحه أولاً. "+failures.joinToString(" / "))
    }
    class Channel(val input: java.io.InputStream,val output: java.io.OutputStream)
    fun channel(port: Int): Channel {
        val stream=client.open("tcp:$port")
        return Channel(stream.source.inputStream(),stream.sink.outputStream())
    }
    override fun close() = client.close()
    companion object {
        private var configured=false
        @Synchronized private fun configure(context: Context) {
            if (!configured) {
                KadbCert.configure(IdentityStore(context.applicationContext))
                KadbCert.ensureReady()
                configured=true
            }
        }
        @JvmStatic fun pair(context: Context,host: String,port: Int,code: String) {
            configure(context)
            PairingTunnel(host,port).use { tunnel ->
                runBlocking { Kadb.pair("127.0.0.1",tunnel.port,code,"CarLife Tablet") }
            }
        }
    }
    private class IdentityStore(context: Context) : KadbPrivateKeyStore {
        private val file = context.noBackupFilesDir.resolve("headswap-adb-identity.bin")
        private val alias = "headswap.adb.identity.v1"
        private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        private fun key(): SecretKey {
            (keyStore().getKey(alias, null) as? SecretKey)?.let { return it }
            return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
                generateKey()
            }
        }
        fun exists(): Boolean = file.exists()
        @Synchronized override fun readPrivateKeyPem(): ByteArray? {
            if (!file.exists()) return null
            val data = file.readBytes()
            require(data.size in 30..16_384 && data[0] == 1.toByte()) { "Повреждена сохранённая ADB-идентичность" }
            return Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data.copyOfRange(1, 13)))
                doFinal(data.copyOfRange(13, data.size))
            }
        }
        @Synchronized override fun writePrivateKeyPemAtomic(privateKeyPem: ByteArray) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
            val tmp = file.resolveSibling("${file.name}.tmp")
            tmp.outputStream().use { out ->
                out.write(byteArrayOf(1) + cipher.iv + cipher.doFinal(privateKeyPem))
                out.fd.sync()
            }
            check(tmp.renameTo(file)) { "Не удалось сохранить ADB-идентичность" }
        }
        @Synchronized override fun clear() {
            file.delete()
            file.resolveSibling("${file.name}.tmp").delete()
            keyStore().deleteEntry(alias)
        }
    }
}
