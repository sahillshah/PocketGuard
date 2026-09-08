package com.example.pocketguard

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.provider.Settings

class AlarmController(
    private val context: Context
) {

    private var mediaPlayer: MediaPlayer? = null

    fun startAlarm() {

        if (mediaPlayer?.isPlaying == true) {
            return
        }

        try {
            val alarmUri = Settings.System.DEFAULT_ALARM_ALERT_URI

            mediaPlayer = MediaPlayer().apply {

                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(
                            AudioAttributes.CONTENT_TYPE_SONIFICATION
                        )
                        .build()
                )

                setDataSource(
                    context,
                    alarmUri
                )

                isLooping = true

                prepare()
                start()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopAlarm() {

        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }

        mediaPlayer?.release()
        mediaPlayer = null
    }
}