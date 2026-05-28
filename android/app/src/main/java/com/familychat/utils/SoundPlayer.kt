package com.familychat.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

class SoundPlayer(private val context: Context) {

    private var toneGenerator: ToneGenerator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ringingRunnable: Runnable? = null

    fun playRinging() {
        stopRinging()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
        ringtone.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .build()
        ringingRunnable = Runnable {
            if (!ringtone.isPlaying) ringtone.play()
            handler.postDelayed(ringingRunnable!!, 2800)
        }
        handler.post(ringingRunnable!!)
    }

    fun stopRinging() {
        ringingRunnable?.let { handler.removeCallbacks(it) }
        ringingRunnable = null
    }

    fun playConnected() {
        toneGenerator?.release()
        toneGenerator = ToneGenerator(android.media.AudioManager.STREAM_VOICE_CALL, 80)
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 200)
    }

    fun playEnded() {
        toneGenerator?.release()
        toneGenerator = ToneGenerator(android.media.AudioManager.STREAM_VOICE_CALL, 60)
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 300)
    }

    fun release() {
        stopRinging()
        toneGenerator?.release()
        toneGenerator = null
    }
}
