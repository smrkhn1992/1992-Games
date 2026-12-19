package com.sameerkhan.dotsandboxes.audio

/** Sounds and vibration for game events. [FeedbackManager] is the real one; tests use a recorder. */
interface GameFeedback {
    var soundEnabled: Boolean
    var vibrationEnabled: Boolean
    fun lineDrawn(player: Int)
    fun boxCompleted()
    fun victory()
    fun release()
}
