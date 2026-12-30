package com.zorenkonte.tibeepost.support

import com.zorenkonte.tibeepost.fish.FishReply
import com.zorenkonte.tibeepost.fish.FishSink
import com.zorenkonte.tibeepost.fish.FishVisit

class FakeFish(var reply: FishReply = FishReply(FishReply.Result.SWIMMING, 12_500, -0.25f, 0.1f)) : FishSink {
    val visits = mutableListOf<FishVisit>()
    val marks = mutableListOf<Triple<Float, Float, Float>>()
    var recalls = 0

    override fun enter(visit: FishVisit): FishReply {
        visits += visit
        return reply
    }

    override fun recall(): FishReply {
        recalls++
        return reply
    }

    override fun state() = reply

    override fun mark(x: Float, tankWidth: Float, seconds: Float): FishReply {
        marks += Triple(x, tankWidth, seconds)
        return FishReply(FishReply.Result.MARKED)
    }

    override fun unmark() = FishReply(FishReply.Result.UNMARKED)
}
