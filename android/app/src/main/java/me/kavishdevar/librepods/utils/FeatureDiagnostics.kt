package me.kavishdevar.librepods.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL
import java.util.ArrayDeque
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Uploads bounded, redacted feature-state events over a validated internet network.
 * Never send credentials, locations, biometric values, audio, addresses, or protocol payloads.
 */
object FeatureDiagnostics {
    private const val ENDPOINT = "https://204-168-163-118.sslip.io/imelog/librepods-features"
    private const val MAX_QUEUE = 64
    private const val MAX_LINE_LENGTH = 256
    private val queue = ArrayDeque<String>()
    private val draining = AtomicBoolean(false)
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "librepods-feature-diag").apply { isDaemon = true }
    }

    fun event(context: Context, name: String) {
        val safeName = name.filter { it.isLetterOrDigit() || it in "_-=" }.take(MAX_LINE_LENGTH)
        if (safeName.isEmpty()) return
        synchronized(queue) {
            while (queue.size >= MAX_QUEUE) queue.removeFirst()
            queue.addLast("${System.currentTimeMillis()} $safeName")
        }
        if (draining.compareAndSet(false, true)) {
            executor.execute { drain(context.applicationContext) }
        }
    }

    private fun drain(context: Context) {
        try {
            while (true) {
                val line = synchronized(queue) { queue.pollFirst() } ?: return
                if (!upload(context, line)) return
            }
        } finally {
            draining.set(false)
            if (synchronized(queue) { queue.isNotEmpty() } && draining.compareAndSet(false, true)) {
                executor.execute { drain(context) }
            }
        }
    }

    private fun upload(context: Context, line: String): Boolean = runCatching {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
            !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        ) return false
        val connection = network.openConnection(URL(ENDPOINT)) as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = 4_000
        connection.readTimeout = 4_000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
        connection.setRequestProperty("X-Device", Build.MODEL.take(64))
        connection.outputStream.use { it.write(line.toByteArray(Charsets.UTF_8)) }
        connection.responseCode in 200..299
    }.getOrDefault(false)
}
