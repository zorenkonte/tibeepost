package com.zorenkonte.tibeepost.bridge

import android.os.Handler
import android.os.Looper
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

object MainThread {
    private const val REPLY_TIMEOUT_S = 2L
    private val handler = Handler(Looper.getMainLooper())

    fun <T> call(block: () -> T): T? {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        val task = FutureTask(block)
        handler.post(task)
        return try {
            task.get(REPLY_TIMEOUT_S, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            null
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }
}
