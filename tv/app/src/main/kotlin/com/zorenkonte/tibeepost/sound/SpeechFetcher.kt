package com.zorenkonte.tibeepost.sound

import android.os.Handler
import android.os.Looper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class SpeechFetcher(private val cacheDir: File) {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainThread = Handler(Looper.getMainLooper())
    private var lastFile: File? = null

    fun fetch(server: SpeechServer, text: String, onResult: (File?) -> Unit) {
        executor.execute {
            val file = try {
                download(server.request(text))
            } catch (_: Exception) {
                null
            }
            mainThread.post {
                lastFile?.delete()
                lastFile = file
                onResult(file)
            }
        }
    }

    fun shutdown() {
        executor.shutdownNow()
        lastFile?.delete()
        lastFile = null
    }

    private fun download(request: SpeechServer.Request): File? {
        val connection = URL(request.url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.instanceFollowRedirects = true
        try {
            if (request is SpeechServer.Request.PostJson) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(request.body.toByteArray()) }
            }
            if (connection.responseCode !in 200..299) return null
            if (connection.contentLengthLong > MAX_BYTES) return null
            val target = File(cacheDir, "speech-${System.nanoTime()}.audio")
            var total = 0L
            target.outputStream().use { output ->
                connection.inputStream.use { input ->
                    val chunk = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(chunk)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) {
                            target.delete()
                            return null
                        }
                        output.write(chunk, 0, read)
                    }
                }
            }
            if (total == 0L) {
                target.delete()
                return null
            }
            return target
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 8_000
        const val MAX_BYTES = 5L * 1024 * 1024
    }
}
