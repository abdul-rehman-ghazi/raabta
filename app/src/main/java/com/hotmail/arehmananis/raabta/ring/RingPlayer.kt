package com.hotmail.arehmananis.raabta.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.storage.RingtoneChoice
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val TAG = "RingPlayer"
private const val RING_CAP_MILLIS = 60_000L
private const val TEST_RING_MILLIS = 5_000L
private val VIBRATION_PATTERN = longArrayOf(0, 800, 800)

/**
 * Plays ring-through on the alarm stream, so it sounds while the ringer is silent. It can start from the background
 * because Android keeps Raabta's notification listener bound; Android 17 also exempts alarm-usage audio from
 * background-audio hardening for apps holding the exact-alarm permission.
 */
@Singleton
class RingPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
    settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : Ringer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val alarmAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private enum class Ringing { NONE, REAL, TEST }

    @Volatile private var ringtone: RingtoneChoice = RingtoneChoice.SystemDefault
    private var player: MediaPlayer? = null
    private var volumeBeforeRing = 0
    private var ringing = Ringing.NONE
    private val endTimer = Runnable { stopOnMain() }

    init {
        scope.launch { settings.flow.collect { ringtone = it.ringtone } }
    }

    override fun start() {
        mainHandler.post { startRealOnMain() }
    }

    override fun stop() {
        mainHandler.post { stopOnMain() }
    }

    /** A short sample from settings. It ends itself and never touches a real ring-through. */
    fun testRing() {
        mainHandler.post { startTestOnMain() }
    }

    // A call arriving during a test ring takes it over, so the test's 5 s end can't cut the real ring short.
    private fun startRealOnMain() {
        if (ringing == Ringing.REAL) return
        if (ringing == Ringing.NONE) beginRinging()
        ringing = Ringing.REAL
        endAfter(RING_CAP_MILLIS)
    }

    private fun startTestOnMain() {
        if (ringing != Ringing.NONE) return
        beginRinging()
        ringing = Ringing.TEST
        endAfter(TEST_RING_MILLIS)
    }

    private fun beginRinging() {
        raiseAlarmVolume()
        player = startPlayer()
        startVibration()
    }

    private fun endAfter(millis: Long) {
        mainHandler.removeCallbacks(endTimer)
        mainHandler.postDelayed(endTimer, millis)
    }

    private fun stopOnMain() {
        if (ringing == Ringing.NONE) return
        ringing = Ringing.NONE
        mainHandler.removeCallbacks(endTimer)
        player?.release()
        player = null
        vibrator().cancel()
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, volumeBeforeRing, 0)
    }

    private fun raiseAlarmVolume() {
        volumeBeforeRing = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, ringVolume(volumeBeforeRing, max), 0)
    }

    // A missing or unreadable ringtone must not stop the ring entirely; vibration still runs. Preparing can
    // read and probe the whole file, so it happens off the main thread and playback starts once it's ready.
    private fun startPlayer(): MediaPlayer? =
        try {
            MediaPlayer().apply {
                setAudioAttributes(alarmAttributes)
                setDataSource(context, ringtoneUri())
                isLooping = true
                setOnPreparedListener(MediaPlayer::start)
                setOnErrorListener { _, what, extra -> logPlaybackError(what, extra) }
                prepareAsync()
            }
        } catch (error: IOException) {
            Log.w(TAG, "Ringtone could not play", error)
            null
        } catch (error: RuntimeException) {
            // A revoked or unsupported picked ringtone throws SecurityException/IllegalStateException.
            Log.w(TAG, "Ringtone could not play", error)
            null
        }

    private fun logPlaybackError(what: Int, extra: Int): Boolean {
        Log.w(TAG, "Ringtone could not play (what=$what, extra=$extra)")
        return true
    }

    private fun ringtoneUri(): Uri = when (val choice = ringtone) {
        is RingtoneChoice.Picked -> Uri.parse(choice.uri)
        RingtoneChoice.SystemDefault ->
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    }

    private fun startVibration() {
        val effect = VibrationEffect.createWaveform(VIBRATION_PATTERN, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator().vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
            return
        }
        @Suppress("DEPRECATION")
        vibrator().vibrate(effect, alarmAttributes)
    }

    private fun vibrator(): Vibrator {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getSystemService(VibratorManager::class.java).defaultVibrator
        }
        @Suppress("DEPRECATION")
        return context.getSystemService(Vibrator::class.java)
    }
}
