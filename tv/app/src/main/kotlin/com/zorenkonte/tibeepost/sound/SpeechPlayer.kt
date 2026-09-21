package com.zorenkonte.tibeepost.sound

import android.content.Context
import com.zorenkonte.tibeepost.settings.Settings

class SpeechPlayer(context: Context) {
    enum class Source { SERVER, DEVICE }

    private val settings = Settings(context)
    private val speaker = Speaker(context)
    private val fetcher = SpeechFetcher(context.applicationContext.cacheDir)
    private val filePlayer = UrlSoundPlayer()
    private var generation = 0

    fun speak(text: String, onSource: (Source) -> Unit = {}) {
        stop()
        val server = SpeechServer.parse(settings.speechServer)
        if (server == null) {
            speaker.speak(text)
            onSource(Source.DEVICE)
            return
        }
        val current = ++generation
        fetcher.fetch(server, text) { file ->
            if (current != generation) return@fetch
            if (file == null) {
                speaker.speak(text)
                onSource(Source.DEVICE)
            } else {
                filePlayer.play(file.absolutePath) {}
                onSource(Source.SERVER)
            }
        }
    }

    fun stop() {
        generation++
        filePlayer.stop()
        speaker.stop()
    }

    fun release() {
        stop()
        fetcher.shutdown()
        speaker.release()
    }
}
