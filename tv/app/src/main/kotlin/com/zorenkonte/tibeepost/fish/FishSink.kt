package com.zorenkonte.tibeepost.fish

data class FishVisit(
    val x: Float,
    val lean: Float = 0f,
    val staySeconds: Float = DEFAULT_STAY_S,
    val across: Float = 0f,
    val tankWidth: Float = DEFAULT_TANK_WIDTH,
) {
    companion object {
        const val DEFAULT_STAY_S = 12f
        const val MAX_LEAN = 0.6f
        const val DEFAULT_TANK_WIDTH = 0.05f
        const val MIN_TANK_WIDTH = 0.01f
        const val MAX_TANK_WIDTH = 0.5f
    }
}

data class FishReply(
    val result: Result,
    val returnsInMs: Long? = null,
    val lean: Float? = null,
    val across: Float? = null,
) {
    enum class Result(val wire: String) {
        SWIMMING("swimming"),
        ALREADY_HERE("already-here"),
        LEAVING("leaving"),
        AWAY("away"),
        ASLEEP("asleep"),
        MARKED("marked"),
        UNMARKED("unmarked"),
        NO_OVERLAY_PERMISSION("no-overlay-permission"),
        FAILED("failed"),
    }
}

interface FishSink {
    fun enter(visit: FishVisit): FishReply
    fun recall(): FishReply
    fun state(): FishReply

    fun mark(x: Float, tankWidth: Float, seconds: Float): FishReply
    fun unmark(): FishReply
}
