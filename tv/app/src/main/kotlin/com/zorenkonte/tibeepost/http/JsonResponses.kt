package com.zorenkonte.tibeepost.http

import org.json.JSONObject

object JsonResponses {
    fun overlayHint(packageName: String) =
        "overlay permission missing; run: adb shell appops set $packageName SYSTEM_ALERT_WINDOW allow"

    fun ok(body: JSONObject, headers: Map<String, String> = emptyMap()) = HttpResult(200, body.toString(), headers)

    fun error(status: Int, message: String, headers: Map<String, String> = emptyMap()) =
        HttpResult(status, JSONObject().put("error", message).toString(), headers)
}
