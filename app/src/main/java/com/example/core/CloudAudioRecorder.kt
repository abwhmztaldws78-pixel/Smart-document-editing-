package com.example.core

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.util.UUID

private const val TAG = "CloudAudioRecorder"
private const val SAMPLE_RATE_HZ = 16_000
private const val BIT_RATE_BPS = 32_000
const val MAX_CLOUD_RECORDING_SECONDS = 120

/**
 * Lightweight, independent audio recorder dedicated to AI Assistant cloud voice input.
 * Captures compact MPEG-4/AAC audio (~240 KB/min) into a temporary cache file and always
 * deletes the file immediately after reading bytes or cancelling.
 */
class CloudAudioRecorder(
    context: Context
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var elapsedSeconds: Int = 0
    private var isActive: Boolean = false
    private var tickRunnable: Runnable? = null

    val isRecording: Boolean
        get() = isActive

    fun startRecording(
        onTick: (Int) -> Unit,
        onAutoStopped: (ByteArray) -> Unit,
        onError: (String?) -> Unit
    ): Boolean {
        if (isActive) return true

        val tempFile = File(appContext.cacheDir, "ai_voice_${UUID.randomUUID()}.m4a")
        val mediaRecorder = createMediaRecorder()
        return try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(SAMPLE_RATE_HZ)
                setAudioEncodingBitRate(BIT_RATE_BPS)
                setMaxDuration(MAX_CLOUD_RECORDING_SECONDS * 1000)
                setOutputFile(tempFile.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED && isActive) {
                        val bytes = stopAndReadBytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            onAutoStopped(bytes)
                        }
                    }
                }
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = tempFile
            elapsedSeconds = 0
            isActive = true
            onTick(0)

            val runnable = object : Runnable {
                override fun run() {
                    if (!isActive) return
                    elapsedSeconds += 1
                    onTick(elapsedSeconds)
                    if (elapsedSeconds >= MAX_CLOUD_RECORDING_SECONDS) {
                        val bytes = stopAndReadBytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            onAutoStopped(bytes)
                        }
                    } else {
                        mainHandler.postDelayed(this, 1000L)
                    }
                }
            }
            tickRunnable = runnable
            mainHandler.postDelayed(runnable, 1000L)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start cloud audio recording", e)
            runCatching { mediaRecorder.release() }
            runCatching { tempFile.delete() }
            clearState()
            onError(e.localizedMessage)
            false
        }
    }

    /**
     * Stops recording, reads the recorded AAC/MP4 bytes, releases the MediaRecorder,
     * and deletes the temporary audio file from cache immediately.
     */
    fun stopAndReadBytes(): ByteArray? {
        stopTimer()
        val currentRecorder = recorder
        val currentFile = outputFile
        isActive = false
        recorder = null
        outputFile = null

        var bytes: ByteArray? = null
        try {
            if (currentRecorder != null) {
                runCatching { currentRecorder.stop() }
                    .onFailure { Log.w(TAG, "MediaRecorder stop threw (likely very short clip)", it) }
                runCatching { currentRecorder.release() }
            }
            if (currentFile != null && currentFile.exists() && currentFile.length() > 0L) {
                bytes = currentFile.readBytes()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading recorded audio bytes", e)
        } finally {
            runCatching { currentFile?.delete() }
            elapsedSeconds = 0
        }
        return bytes
    }

    fun cancel() {
        stopTimer()
        val currentRecorder = recorder
        val currentFile = outputFile
        clearState()
        if (currentRecorder != null) {
            runCatching { currentRecorder.stop() }
            runCatching { currentRecorder.release() }
        }
        runCatching { currentFile?.delete() }
    }

    private fun stopTimer() {
        tickRunnable?.let { mainHandler.removeCallbacks(it) }
        tickRunnable = null
    }

    private fun clearState() {
        stopTimer()
        recorder = null
        outputFile = null
        elapsedSeconds = 0
        isActive = false
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            MediaRecorder()
        }
    }
}
