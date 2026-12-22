package com.aistudio.altermind.voice

import android.media.AudioFormat
import android.os.ParcelFileDescriptor
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

internal class MlKitSpeech(private val client: SpeechRecognizer) : StreamingSpeech {
    companion object {
        suspend fun open(hindi: Boolean, allowDownload: Boolean): MlKitSpeech {
            val client = SpeechRecognition.getClient(speechRecognizerOptions {
                locale = if (hindi) Locale.forLanguageTag("hi-IN") else Locale.US
                preferredMode = SpeechRecognizerOptions.Mode.MODE_BASIC
            })
            try {
                if (allowDownload && client.checkStatus() == FeatureStatus.DOWNLOADABLE) {
                    client.download().collect {}
                }
                check(client.checkStatus() == FeatureStatus.AVAILABLE) {
                    "ML Kit Basic is unavailable for this language. Check the system speech service or select another model."
                }
                return MlKitSpeech(client)
            } catch (e: Throwable) {
                client.close()
                throw e
            }
        }
    }

    override suspend fun recognize(read: suspend () -> FloatArray?, update: (String) -> Unit) = coroutineScope {
        val format = AudioFormat.Builder().setSampleRate(16000)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
        val (input, output) = ParcelFileDescriptor.createPipe()
        input.use {
            ParcelFileDescriptor.AutoCloseOutputStream(output).use { sink ->
                AudioSource.fromPfd(input, AudioSource.Mode.STREAMING, format).use { source ->
                    val reachedEnd = AtomicBoolean(false)
                    val writer = launch(Dispatchers.IO) {
                        sink.use {
                            while (true) {
                                val samples = read()
                                if (samples == null) {
                                    reachedEnd.set(true)
                                    break
                                }
                                val bytes = ByteArray(samples.size * 2)
                                samples.forEachIndexed { i, value ->
                                    val pcm = (value * 32768).toInt().coerceIn(-32768, 32767)
                                    bytes[2 * i] = pcm.toByte()
                                    bytes[2 * i + 1] = (pcm shr 8).toByte()
                                }
                                sink.write(bytes)
                            }
                        }
                    }
                    val finalized = mutableListOf<String>()
                    try {
                        client.startRecognition(speechRecognizerRequest { audioSource = source }).collect { response ->
                            when (response) {
                                is SpeechRecognizerResponse.FinalTextResponse -> {
                                    finalized.add(response.text)
                                    update(finalized.joinToString(" "))
                                }
                                is SpeechRecognizerResponse.PartialTextResponse -> update((finalized + response.text).joinToString(" "))
                                is SpeechRecognizerResponse.ErrorResponse -> throw response.e
                                else -> Unit
                            }
                        }
                        check(reachedEnd.get()) { "ML Kit ended before all recorded audio was processed." }
                        update(finalized.joinToString(" "))
                    } finally {
                        writer.cancel()
                    }
                }
            }
        }
    }

    override fun close() = client.close()
}
