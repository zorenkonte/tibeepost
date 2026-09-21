package com.zorenkonte.tibeepost.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechServerTest {
    @Test
    fun emptyOrBlankMeansNoServer() {
        assertNull(SpeechServer.parse(""))
        assertNull(SpeechServer.parse("   "))
    }

    @Test
    fun hostAndPortPostsJsonToSynthesize() {
        val request = SpeechServer.parse("192.168.1.10:5000")!!.request("Hello") as SpeechServer.Request.PostJson
        assertEquals("http://192.168.1.10:5000/synthesize", request.url)
        assertEquals("""{"text":"Hello"}""", request.body)
    }

    @Test
    fun schemeAndTrailingSlashAreNormalized() {
        val request = SpeechServer.parse("http://pi.local:5000/")!!.request("Hi")
        assertEquals("http://pi.local:5000/synthesize", request.url)
    }

    @Test
    fun explicitPathIsKept() {
        val request = SpeechServer.parse("http://pi:8000/api/tts/")!!.request("Hi")
        assertTrue(request is SpeechServer.Request.PostJson)
        assertEquals("http://pi:8000/api/tts", request.url)
    }

    @Test
    fun templateUsesGetWithEncodedText() {
        val request = SpeechServer.parse("http://pi:5000/?text={text}")!!.request("Hello there & bye")
        assertTrue(request is SpeechServer.Request.Get)
        assertEquals("http://pi:5000/?text=Hello+there+%26+bye", request.url)
    }

    @Test
    fun templateWithoutSchemeGetsHttp() {
        val request = SpeechServer.parse("pi:5000/?text={text}")!!.request("x")
        assertEquals("http://pi:5000/?text=x", request.url)
    }

    @Test
    fun jsonBodyEscapesQuotesAndNewlines() {
        val request = SpeechServer.parse("pi:5000")!!.request("Say \"hi\"\nnow\\") as SpeechServer.Request.PostJson
        assertEquals("""{"text":"Say \"hi\"\nnow\\"}""", request.body)
    }

    @Test
    fun displayValueShowsNormalizedUrl() {
        assertEquals("http://192.168.1.10:5000/synthesize", SpeechServer.parse("192.168.1.10:5000")!!.displayValue)
    }
}
