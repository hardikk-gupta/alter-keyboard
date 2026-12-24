package com.aistudio.altermind.voice

/** One selected decoder. The controller owns capture, draft persistence and final insertion. */
internal interface StreamingSpeech {
    suspend fun recognize(read: suspend () -> FloatArray?, update: (String) -> Unit)
    fun close()
}
