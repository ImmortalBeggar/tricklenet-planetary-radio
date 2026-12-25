package com.tera.radio.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tera.radio.MainActivity
import com.tera.radio.R

/**
 * Home-screen widget displaying the active Tricklenet Planetary Radio station
 * and providing a quick-launch action to open or control playback.
 */
class RadioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stationName = prefs.getString(KEY_STATION, null) ?: "Tap to open & tune in"
        val isPlaying = prefs.getBoolean(KEY_PLAYING, false)
        appWidgetIds.forEach { id ->
            updateAppWidget(context, appWidgetManager, id, stationName, isPlaying)
        }
    }

    companion object {
        private const val PREFS_NAME = "tricklenet_widget_prefs"
        private const val KEY_STATION = "station_name"
        private const val KEY_PLAYING = "is_playing"

        fun updateState(context: Context, stationName: String?, isPlaying: Boolean) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_STATION, stationName ?: "Tap to open & tune in")
                .putBoolean(KEY_PLAYING, isPlaying)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RadioWidgetProvider::class.java))
            ids.forEach { id ->
                updateAppWidget(
                    context,
                    manager,
                    id,
                    stationName ?: "Tap to open & tune in",
                    isPlaying
                )
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            stationName: String,
            isPlaying: Boolean,
        ) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_radio).apply {
                setTextViewText(
                    R.id.widget_status,
                    if (isPlaying) "LIVE • TRICKLENET RADIO" else "TRICKLENET RADIO"
                )
                setTextViewText(R.id.widget_station, stationName)
                setTextViewText(R.id.widget_play_btn, if (isPlaying) "Playing" else "Open")
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                setOnClickPendingIntent(R.id.widget_play_btn, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
