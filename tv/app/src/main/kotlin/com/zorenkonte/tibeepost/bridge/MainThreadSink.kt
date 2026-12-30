package com.zorenkonte.tibeepost.bridge

import com.zorenkonte.tibeepost.model.Notification
import com.zorenkonte.tibeepost.overlay.OverlayController
import com.zorenkonte.tibeepost.queue.DismissResult
import com.zorenkonte.tibeepost.queue.NotificationSink
import com.zorenkonte.tibeepost.queue.SubmitResult

class MainThreadSink(private val controller: OverlayController) : NotificationSink {
    override fun submit(notification: Notification): SubmitResult =
        MainThread.call { controller.submit(notification) } ?: SubmitResult.QUEUED

    override fun dismiss(id: String): DismissResult =
        MainThread.call { controller.dismiss(id) } ?: DismissResult.UNKNOWN
}
