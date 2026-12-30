package com.zorenkonte.tibeepost.http

import com.zorenkonte.tibeepost.fish.FishReply
import com.zorenkonte.tibeepost.fish.FishVisit
import com.zorenkonte.tibeepost.support.FakeFish
import com.zorenkonte.tibeepost.support.testRouter
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FishRoutesTest {
    private val fish = FakeFish()
    private val router = testRouter(fish = fish)

    private fun call(method: String, path: String, body: String = "", headers: Map<String, String> = emptyMap(), on: Router = router) =
        on.handle(HttpRequest(method, path, headers, body))

    @Test
    fun aVisitReachesTheFishAndSaysWhenItReturns() {
        val result = call("POST", "/fish", """{"x":0.9,"lean":-0.16,"stay":8,"across":-0.2,"width":0.04}""")
        assertEquals(200, result.status)
        assertEquals(FishVisit(0.9f, -0.16f, 8f, -0.2f, 0.04f), fish.visits.single())
        val body = JSONObject(result.text)
        assertEquals("swimming", body.getString("result"))
        assertEquals(12_500, body.getInt("returnsInMs"))
        assertEquals(-0.25, body.getDouble("lean"), 1e-6)
        assertEquals(0.1, body.getDouble("across"), 1e-6)
    }

    @Test
    fun onlyXIsRequired() {
        assertEquals(200, call("POST", "/fish", """{"x":1}""").status)
        assertEquals(FishVisit(1f), fish.visits.single())
    }

    @Test
    fun badVisitsAre400NamingTheField() {
        for ((body, field) in listOf("{}" to "'x'", """{"x":1.2}""" to "'x'", """{"x":"a"}""" to "'x'", """{"x":0,"lean":2}""" to "'lean'", """{"x":0,"stay":0}""" to "'stay'", """{"x":0,"width":1}""" to "'width'", """{"x":0,"across":0.6}""" to "'across'", "nope" to "JSON")) {
            val result = call("POST", "/fish", body)
            assertEquals(body, 400, result.status)
            assertTrue(result.text, result.text.contains(field))
        }
        assertTrue(fish.visits.isEmpty())
    }

    @Test
    fun recallAndState() {
        assertEquals(200, call("DELETE", "/fish").status)
        assertEquals(1, fish.recalls)
        fish.reply = FishReply(FishReply.Result.AWAY)
        val body = JSONObject(call("GET", "/fish").text)
        assertEquals("away", body.getString("result"))
        assertFalse(body.has("returnsInMs"))
    }

    @Test
    fun theMarker() {
        assertEquals(200, call("POST", "/fish/marker", """{"x":0.25,"width":0.04}""").status)
        assertEquals(Triple(0.25f, 0.04f, 5f), fish.marks.single())
        assertEquals(200, call("DELETE", "/fish/marker").status)
        assertEquals(405, call("GET", "/fish/marker").status)
    }

    @Test
    fun theTokenGuardsIt() {
        val guarded = testRouter(fish = fish, token = "secret")
        assertEquals(401, call("POST", "/fish", """{"x":1}""", on = guarded).status)
        assertEquals(401, call("GET", "/fish", on = guarded).status)
        assertEquals(200, call("GET", "/fish", headers = mapOf("authorization" to "Bearer secret"), on = guarded).status)
    }

    @Test
    fun aMissingPermissionIs503WithTheCommand() {
        fish.reply = FishReply(FishReply.Result.NO_OVERLAY_PERMISSION)
        val result = call("POST", "/fish", """{"x":1}""")
        assertEquals(503, result.status)
        assertTrue(result.text.contains("SYSTEM_ALERT_WINDOW"))
    }
}
