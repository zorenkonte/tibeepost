package com.zorenkonte.tibeepost.bridge

import com.zorenkonte.tibeepost.fish.FishReply
import com.zorenkonte.tibeepost.fish.FishSink
import com.zorenkonte.tibeepost.fish.FishVisit

class MainThreadFish(private val fish: FishSink) : FishSink {
    override fun enter(visit: FishVisit) = ask { fish.enter(visit) }
    override fun recall() = ask { fish.recall() }
    override fun state() = ask { fish.state() }
    override fun mark(x: Float, tankWidth: Float, seconds: Float) = ask { fish.mark(x, tankWidth, seconds) }
    override fun unmark() = ask { fish.unmark() }

    private fun ask(block: () -> FishReply): FishReply = MainThread.call(block) ?: FishReply(FishReply.Result.FAILED)
}
