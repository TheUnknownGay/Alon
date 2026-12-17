package re.alon.sorties.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class RecordedVoiceClip(
    val file: File,
    val durationSec: Int,
    val sizeBytes: Long
)

data class VoicePlaybackState(
    val playingMessageId: String? = null,
    val isPlaying: Boolean = false
)

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(outputFile: File): Result<Unit> = runCatching {
        stopSilently()
        outputFile.parentFile?.mkdirs()

        @Suppress("DEPRECATION")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96_000)
            setAudioSamplingRate(44_100)
            setMaxDuration(300_000)
            setOutputFile(outputFile.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        activeFile = outputFile
        startedAtMs = System.currentTimeMillis()
    }.onFailure {
        stopSilently()
    }

    fun stopAndFinalize(): Result<RecordedVoiceClip> = runCatching {
        val mr = checkNotNull(recorder) { "Aucun enregistrement actif." }
        val file = checkNotNull(activeFile) { "Fichier audio introuvable." }
        mr.stop()
        mr.release()
        recorder = null
        activeFile = null

        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L)
            .toInt()
            .coerceIn(1, 300)
        require(file.exists() && file.length() > 0L) { "Enregistrement audio vide." }
        RecordedVoiceClip(file = file, durationSec = elapsedSec, sizeBytes = file.length())
    }.onFailure {
        stopSilently()
    }

    fun cancelRecording() {
        val file = activeFile
        stopSilently()
        runCatching { file?.delete() }
    }

    private fun stopSilently() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        activeFile = null
    }
}

class VoicePlayerHelper {
    private var mediaPlayer: MediaPlayer? = null
    private val _playbackState = MutableStateFlow(VoicePlaybackState())
    val playbackState: StateFlow<VoicePlaybackState> = _playbackState.asStateFlow()

    fun togglePlay(messageId: String, sourcePathOrUrl: String) {
        val current = _playbackState.value
        if (current.playingMessageId == messageId && current.isPlaying) {
            stop()
            return
        }
        stop()
        if (sourcePathOrUrl.isBlank()) return

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(sourcePathOrUrl)
                setOnCompletionListener {
                    stop()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepareAsync()
                setOnPreparedListener { player ->
                    player.start()
                    _playbackState.value = VoicePlaybackState(
                        playingMessageId = messageId,
                        isPlaying = true
                    )
                }
            }
            mediaPlayer = mp
        }.onFailure {
            stop()
        }
    }

    fun stop() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _playbackState.value = VoicePlaybackState()
    }
}

object LocalImageHelper {
    suspend fun copyAndCompressToPrivateFile(
        context: Context,
        sourceUri: Uri,
        destFile: File,
        maxDimensionPx: Int = 1600
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            destFile.parentFile?.mkdirs()
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Impossible de lire l'image sélectionnée.")

            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            if (decoded == null) {
                FileOutputStream(destFile).use { it.write(rawBytes) }
                return@runCatching destFile
            }

            val maxSide = maxOf(decoded.width, decoded.height)
            val scaled = if (maxSide > maxDimensionPx) {
                val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            scaled.recycle()
            destFile
        }
    }
}
