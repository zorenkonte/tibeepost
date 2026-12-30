package com.zorenkonte.tibeepost.fish

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import com.zorenkonte.tibeepost.overlay.OverlayWindowParams

class FishController(private val context: Context) : FishSink {
    private val params = OverlayWindowParams(context)
    private val windowContext = params.windowContext()
    private val windowManager = windowContext.getSystemService(WindowManager::class.java)
    private var view: FishView? = null
    private var motion: FishMotion? = null

    override fun enter(visit: FishVisit): FishReply {
        if (!Settings.canDrawOverlays(context)) return FishReply(FishReply.Result.NO_OVERLAY_PERMISSION)
        if (!context.getSystemService(PowerManager::class.java).isInteractive) return FishReply(FishReply.Result.ASLEEP)
        present()?.let { return leavingReply(FishReply.Result.ALREADY_HERE, it) }
        val window = window() ?: return FishReply(FishReply.Result.FAILED)
        val fish = FishMotion(visit, System.nanoTime())
        motion = fish
        window.unmark()
        window.enter(fish, visit.x, visit.tankWidth)
        return leavingReply(FishReply.Result.SWIMMING, fish)
    }

    override fun recall(): FishReply {
        val fish = present() ?: return FishReply(FishReply.Result.AWAY)
        fish.goHome()
        return leavingReply(FishReply.Result.LEAVING, fish)
    }

    override fun state(): FishReply =
        present()?.let { leavingReply(FishReply.Result.SWIMMING, it) } ?: FishReply(FishReply.Result.AWAY)

    override fun mark(x: Float, tankWidth: Float, seconds: Float): FishReply {
        if (!Settings.canDrawOverlays(context)) return FishReply(FishReply.Result.NO_OVERLAY_PERMISSION)
        val window = window() ?: return FishReply(FishReply.Result.FAILED)
        window.mark(x, tankWidth, (seconds * 1000).toLong())
        return FishReply(FishReply.Result.MARKED)
    }

    override fun unmark(): FishReply {
        view?.unmark()
        return FishReply(FishReply.Result.UNMARKED)
    }

    fun clear() {
        motion = null
        view?.let(::remove)
    }

    private fun present() = motion?.takeUnless { it.hasLeft() }

    private fun leavingReply(result: FishReply.Result, fish: FishMotion): FishReply {
        val exit = fish.exit()
        return FishReply(result, (exit.inSeconds * 1000).toLong(), exit.lean, exit.across)
    }

    private fun window(): FishView? {
        view?.let { return it }
        val created = FishView(windowContext) { onEmpty() }
        return try {
            windowManager.addView(created, params.fullScreen())
            view = created
            created
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun onEmpty() {
        view?.takeIf { it.isIdle }?.let(::remove)
    }

    private fun remove(old: FishView) {
        view = null
        try {
            windowManager.removeViewImmediate(old)
        } catch (_: RuntimeException) {
        }
    }
}
