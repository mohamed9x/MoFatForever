package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val category: String, // "CALM" | "FAMOUS" | "DEVICE"
    val durationSec: Int,
    val previewUrl: String? = null,
    val deviceUri: Uri? = null,
    val chordHz: List<Double> = emptyList()
)

object MusicEngine {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    val calmTracks: List<MusicTrack> = listOf(
        MusicTrack(
            id = "calm_1",
            title = "همسات القمر الهادئة",
            artist = "ألحان رومانسية",
            category = "CALM",
            durationSec = 180,
            chordHz = listOf(261.63, 329.63, 392.00, 493.88, 392.00, 329.63)
        ),
        MusicTrack(
            id = "calm_2",
            title = "نسيم حديقة الورد",
            artist = "سكينة المساء",
            category = "CALM",
            durationSec = 210,
            chordHz = listOf(220.00, 261.63, 329.63, 392.00, 329.63, 261.63)
        ),
        MusicTrack(
            id = "calm_3",
            title = "ليلة شاعرية على البيانو",
            artist = "أجواء دافئة",
            category = "CALM",
            durationSec = 195,
            chordHz = listOf(293.66, 349.23, 440.00, 523.25, 440.00, 349.23)
        ),
        MusicTrack(
            id = "calm_4",
            title = "دفء القلب والسكينة",
            artist = "موسيقى للاسترخاء",
            category = "CALM",
            durationSec = 240,
            chordHz = listOf(196.00, 246.94, 293.66, 369.99, 293.66, 246.94)
        )
    )

    suspend fun searchFamousTracks(query: String): Result<List<MusicTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query.trim().ifBlank { "Fairuz romantic" }, "UTF-8")
                val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=18"
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(Exception("تعذر جلب الأغاني (${resp.code})"))
                    }
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val results = root.getJSONArray("results")
                    val list = mutableListOf<MusicTrack>()
                    for (i in 0 until results.length()) {
                        val obj = results.getJSONObject(i)
                        val preview = obj.optString("previewUrl")
                        if (preview.isBlank()) continue
                        list.add(
                            MusicTrack(
                                id = "fam_${obj.optLong("trackId", i.toLong())}",
                                title = obj.optString("trackName", "أغنية"),
                                artist = obj.optString("artistName", "فنان"),
                                category = "FAMOUS",
                                durationSec = (obj.optLong("trackTimeMillis", 30000L) / 1000L).toInt().coerceAtLeast(1),
                                previewUrl = preview
                            )
                        )
                    }
                    Result.success(list)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

class RomanticAudioController(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun play(
        track: MusicTrack,
        scope: CoroutineScope,
        onError: (String) -> Unit,
        onCompleted: () -> Unit
    ) {
        stop()
        when (track.category) {
            "CALM" -> startAmbientSynth(track.chordHz, scope)
            "DEVICE" -> {
                val uri = track.deviceUri ?: run { onError("ملف غير صالح"); return }
                startMediaPlayer(uri = uri, url = null, onError = onError, onCompleted = onCompleted)
            }
            "FAMOUS" -> {
                val url = track.previewUrl ?: run { onError("لا يوجد معاينة صوتية"); return }
                startMediaPlayer(uri = null, url = url, onError = onError, onCompleted = onCompleted)
            }
        }
    }

    private fun startMediaPlayer(
        uri: Uri?,
        url: String?,
        onError: (String) -> Unit,
        onCompleted: () -> Unit
    ) {
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (uri != null) {
                    setDataSource(context, uri)
                } else if (url != null) {
                    setDataSource(url)
                }
                setOnPreparedListener { start() }
                setOnCompletionListener { onCompleted() }
                setOnErrorListener { _, _, _ ->
                    onError("تعذر تشغيل المقطع الصوتي")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "تعذر تشغيل الصوت")
        }
    }

    private fun startAmbientSynth(notes: List<Double>, scope: CoroutineScope) {
        if (notes.isEmpty()) return
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        synthJob = scope.launch(Dispatchers.IO) {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                audioTrack = track
                track.play()

                val chunkSamples = sampleRate / 10 // 100ms chunks
                val buffer = ShortArray(chunkSamples)
                var sampleIndex = 0L
                val noteLenSamples = sampleRate * 2 // 2 seconds per warm pad tone

                while (isActive) {
                    for (i in 0 until chunkSamples) {
                        val posInNote = (sampleIndex % noteLenSamples).toDouble() / noteLenSamples
                        val noteIdx = ((sampleIndex / noteLenSamples) % notes.size).toInt()
                        val freq = notes[noteIdx]
                        val env = sin(PI * posInNote) // smooth romantic swell
                        val t = sampleIndex.toDouble() / sampleRate
                        val wave =
                            sin(2.0 * PI * freq * t) * 0.55 +
                                sin(2.0 * PI * (freq * 1.5) * t) * 0.18 +
                                sin(2.0 * PI * (freq * 0.5) * t) * 0.22
                        val value = (wave * env * 5200.0).toInt().coerceIn(-32767, 32767)
                        buffer[i] = value.toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
                // Stopped gracefully
            }
        }
    }

    fun stop() {
        synthJob?.cancel()
        synthJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
