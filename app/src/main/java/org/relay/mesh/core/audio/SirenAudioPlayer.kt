package org.relay.mesh.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

object SirenAudioPlayer {
    private var job: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: android.media.MediaPlayer? = null
    private var toneGenerator: android.media.ToneGenerator? = null
    private var vibrator: android.os.Vibrator? = null

    fun startSiren(context: Context, scope: CoroutineScope) {
        stopSiren()

        val appContext = context.applicationContext

        // 1. Force maximum volume across all audio streams
        try {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val streams = listOf(
                AudioManager.STREAM_ALARM,
                AudioManager.STREAM_MUSIC,
                AudioManager.STREAM_RING,
                AudioManager.STREAM_NOTIFICATION
            )
            for (stream in streams) {
                try {
                    val maxVol = audioManager.getStreamMaxVolume(stream)
                    audioManager.setStreamVolume(stream, maxVol, 0)
                } catch (e: Exception) {
                    Log.w("SirenAudio", "Could not set volume for stream $stream: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.w("SirenAudio", "AudioManager access error: ${e.message}")
        }

        // 2. Hardware Alarm / Ringtone via MediaPlayer (Guaranteed loud audibility)
        try {
            val alarmUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
                ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                ?: android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI

            mediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(appContext, alarmUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                        .build()
                )
                isLooping = true
                setVolume(1.0f, 1.0f)
                prepare()
                start()
            }
            Log.i("SirenAudio", "MediaPlayer alarm started successfully")
        } catch (e: Exception) {
            Log.w("SirenAudio", "MediaPlayer alarm playback failed: ${e.message}")
        }

        // 3. High-Priority ToneGenerator
        try {
            toneGenerator = android.media.ToneGenerator(AudioManager.STREAM_ALARM, 100)
            toneGenerator?.startTone(android.media.ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 15000)
        } catch (e: Exception) {
            Log.w("SirenAudio", "ToneGenerator failed: ${e.message}")
        }

        // 4. Haptic Vibrator for tactile emergency warning
        try {
            val vib = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vibManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vibManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 600, 200, 600, 200, 1000)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.w("SirenAudio", "Vibrator failed: ${e.message}")
        }

        // 5. Dual-Tone Continuous Frequency Sweep via AudioTrack
        job = scope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 44100
                val minBufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )

                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setFlags(AudioAttributes.FLAG_AUDIBILITY_ENFORCED)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferSize * 2)
                    .build()

                audioTrack?.play()

                val buffer = ShortArray(1024)
                var phase = 0.0
                var freq = 750.0
                var ascending = true

                while (isActive) {
                    if (ascending) {
                        freq += 25.0
                        if (freq >= 1600.0) ascending = false
                    } else {
                        freq -= 25.0
                        if (freq <= 750.0) ascending = true
                    }

                    for (i in buffer.indices) {
                        phase += 2.0 * Math.PI * freq / sampleRate
                        if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI
                        buffer[i] = (sin(phase) * 32767).toInt().toShort()
                    }

                    audioTrack?.write(buffer, 0, buffer.size)
                }
            } catch (e: Exception) {
                Log.e("SirenAudio", "AudioTrack synthesis error: ${e.message}")
            }
        }
    }

    fun stopSiren() {
        job?.cancel()
        job = null

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.w("SirenAudio", "Error stopping mediaPlayer: ${e.message}")
        }
        mediaPlayer = null

        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (e: Exception) {
            Log.w("SirenAudio", "Error stopping toneGenerator: ${e.message}")
        }
        toneGenerator = null

        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.w("SirenAudio", "Error cancelling vibrator: ${e.message}")
        }
        vibrator = null

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.w("SirenAudio", "Error stopping audioTrack: ${e.message}")
        }
        audioTrack = null
    }
}
