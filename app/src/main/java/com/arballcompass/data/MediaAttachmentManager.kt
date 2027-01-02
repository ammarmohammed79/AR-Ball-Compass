package com.arballcompass.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.io.FileOutputStream

/**
 * Local file storage & audio playback/recording helper for:
 * - #6 AR Ghost Photo Alignment reference snapshots (filesDir/ghost_refs/)
 * - #9 Waypoint & Field Log photo snapshots & voice notes (filesDir/attachments/)
 */
object MediaAttachmentManager {

    private fun ensureDir(context: Context, subDir: String): File {
        val dir = File(context.filesDir, subDir)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun saveGhostBitmap(context: Context, bitmap: Bitmap, id: String): String? {
        return runCatching {
            val file = File(ensureDir(context, "ghost_refs"), "ghost_$id.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun saveAttachmentBitmap(context: Context, bitmap: Bitmap, prefix: String = "snap"): String? {
        return runCatching {
            val file = File(ensureDir(context, "attachments"), "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun createVoiceNoteFile(context: Context, prefix: String = "voice"): File {
        return File(ensureDir(context, "attachments"), "${prefix}_${System.currentTimeMillis()}.m4a")
    }

    fun loadBitmap(path: String?, maxDim: Int = 1080): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun deleteFileSafe(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}

/**
 * Lightweight AAC (.m4a) voice note recorder for Waypoint & Field Log entries (#9).
 */
class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    val isRecording: Boolean
        get() = recorder != null

    fun start(prefix: String = "voice"): Result<File> = runCatching {
        stopAndDiscard()
        val outFile = MediaAttachmentManager.createVoiceNoteFile(context, prefix)
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioSamplingRate(22050)
        mr.setAudioEncodingBitRate(64000)
        mr.setOutputFile(outFile.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        currentFile = outFile
        outFile
    }

    fun stopAndSave(): String? {
        val mr = recorder ?: return null
        val file = currentFile
        recorder = null
        currentFile = null
        return try {
            mr.stop()
            mr.release()
            if (file != null && file.exists() && file.length() > 0L) file.absolutePath else null
        } catch (_: Throwable) {
            runCatching { mr.release() }
            runCatching { file?.delete() }
            null
        }
    }

    fun stopAndDiscard() {
        val mr = recorder
        val file = currentFile
        recorder = null
        currentFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        if (file != null) runCatching { file.delete() }
    }
}

/**
 * Lightweight voice note player with play/stop state notification (#9).
 */
class VoiceNotePlayer {
    private var player: MediaPlayer? = null
    private var playingPath: String? = null

    fun currentPlayingPath(): String? = playingPath

    fun togglePlay(path: String, onStateChanged: (String?) -> Unit) {
        if (playingPath == path) {
            stop(onStateChanged)
            return
        }
        stop(null)
        val file = File(path)
        if (!file.exists()) {
            onStateChanged(null)
            return
        }
        runCatching {
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                stop(onStateChanged)
            }
            mp.prepare()
            mp.start()
            player = mp
            playingPath = path
            onStateChanged(path)
        }.onFailure {
            stop(onStateChanged)
        }
    }

    fun stop(onStateChanged: ((String?) -> Unit)? = null) {
        val mp = player
        player = null
        playingPath = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
        onStateChanged?.invoke(null)
    }
}
