package com.zorenkonte.tibeepost.http

import com.zorenkonte.tibeepost.fish.FishReply
import com.zorenkonte.tibeepost.fish.FishSink
import com.zorenkonte.tibeepost.fish.FishVisit
import org.json.JSONException
import org.json.JSONObject

class FishRoutes(private val fish: FishSink, private val packageName: () -> String) {
    private class FieldError(message: String) : Exception(message)

    fun owns(path: String) = path == FISH || path == MARKER

    fun handle(request: HttpRequest, path: String): HttpResult = try {
        when {
            path == FISH && request.method == "GET" -> reply(fish.state())
            path == FISH && request.method == "POST" -> reply(fish.enter(visit(json(request))))
            path == FISH && request.method == "DELETE" -> reply(fish.recall())
            path == MARKER && request.method == "POST" -> {
                val json = json(request)
                reply(fish.mark(number(json, "x", 0.0, 1.0) ?: missing("x"), tankWidth(json), number(json, "seconds", 0.1, 600.0) ?: 5f))
            }
            path == MARKER && request.method == "DELETE" -> reply(fish.unmark())
            else -> JsonResponses.error(405, "${request.method} not allowed here")
        }
    } catch (e: FieldError) {
        JsonResponses.error(400, e.message ?: "invalid payload")
    }

    private fun visit(json: JSONObject) = FishVisit(
        x = number(json, "x", 0.0, 1.0) ?: missing("x"),
        lean = number(json, "lean", -FishVisit.MAX_LEAN.toDouble(), FishVisit.MAX_LEAN.toDouble()) ?: 0f,
        staySeconds = number(json, "stay", 2.0, 600.0) ?: FishVisit.DEFAULT_STAY_S,
        across = number(json, "across", -0.5, 0.5) ?: 0f,
        tankWidth = tankWidth(json),
    )

    private fun tankWidth(json: JSONObject) =
        number(json, "width", FishVisit.MIN_TANK_WIDTH.toDouble(), FishVisit.MAX_TANK_WIDTH.toDouble()) ?: FishVisit.DEFAULT_TANK_WIDTH

    private fun json(request: HttpRequest) = try {
        JSONObject(request.body)
    } catch (_: JSONException) {
        throw FieldError("body is not a JSON object")
    }

    private fun missing(key: String): Nothing = throw FieldError("field '$key' is required")

    private fun number(json: JSONObject, key: String, min: Double, max: Double): Float? {
        if (!json.has(key) || json.isNull(key)) return null
        val value = (json.get(key) as? Number)?.toDouble() ?: throw FieldError("field '$key' must be a number")
        if (value < min - 1e-6 || value > max + 1e-6) throw FieldError("field '$key' must be between $min and $max")
        return value.toFloat()
    }

    private fun reply(reply: FishReply): HttpResult {
        val body = JSONObject().put("result", reply.result.wire)
        reply.returnsInMs?.let { body.put("returnsInMs", it) }
        reply.lean?.let { body.put("lean", (it * 1000).toInt() / 1000.0) }
        reply.across?.let { body.put("across", (it * 1000).toInt() / 1000.0) }
        return when (reply.result) {
            FishReply.Result.NO_OVERLAY_PERMISSION -> HttpResult(503, body.put("error", JsonResponses.overlayHint(packageName())).toString())
            FishReply.Result.FAILED -> HttpResult(500, body.put("error", "could not draw the overlay").toString())
            else -> JsonResponses.ok(body)
        }
    }

    private companion object {
        const val FISH = "/fish"
        const val MARKER = "/fish/marker"
    }
}
