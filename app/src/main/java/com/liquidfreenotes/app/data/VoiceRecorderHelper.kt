package com.liquidfreenotes.app.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentPath: String? = null
    private var startMs: Long = 0L

    fun startRecording(): Result<String> = runCatching {
        stopRecording()
        val dir = File(context.filesDir, "voice_memos").apply { mkdirs() }
        val file = File(dir, "memo_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(64_000) // Lightweight & battery-friendly voice bitrate
        mr.setAudioSamplingRate(32_000)
        mr.setOutputFile(file.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        currentPath = file.absolutePath
        startMs = System.currentTimeMillis()
        file.absolutePath
    }

    fun stopRecording(): Pair<String, Int>? {
        val path = currentPath ?: return null
        val durationSec = ((System.currentTimeMillis() - startMs) / 1000L).toInt().coerceAtLeast(1)
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        currentPath = null
        return path to durationSec
    }

    fun play(path: String, onDone: () -> Unit = {}) {
        stopPlayback()
        if (path.isBlank() || !File(path).exists()) {
            onDone()
            return
        }
        runCatching {
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                    onDone()
                }
                start()
            }
        }.onFailure { onDone() }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}
