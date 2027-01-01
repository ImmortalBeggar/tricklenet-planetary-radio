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
import com.tera.radio.player.PlaybackService

/**
 * Home-screen widget displaying the active Tricklenet Planetary Radio station
 * and providing direct Play/Pause toggle or app-launch control.
 */
class RadioWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE -> {
                val svc = Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_TOGGLE)
                runCatching { context.startService(svc) }
            }
            ACTION_WIDGET_STOP -> {
                val svc = Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_STOP)
                runCatching { context.startService(svc) }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stationName = prefs.getString(KEY_STATION, null)
        val isPlaying = prefs.getBoolean(KEY_PLAYING, false)
        appWidgetIds.forEach { id ->
            updateAppWidget(context, appWidgetManager, id, stationName, isPlaying)
        }
    }

    companion object {
        private const val PREFS_NAME = "tricklenet_widget_prefs"
        private const val KEY_STATION = "station_name"
        private const val KEY_PLAYING = "is_playing"
        private const val ACTION_WIDGET_TOGGLE = "com.tricklenet.radio.WIDGET_TOGGLE"
        private const val ACTION_WIDGET_STOP = "com.tricklenet.radio.WIDGET_STOP"

        fun updateState(context: Context, stationName: String?, isPlaying: Boolean) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_STATION, stationName)
                .putBoolean(KEY_PLAYING, isPlaying)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RadioWidgetProvider::class.java))
            ids.forEach { id ->
                updateAppWidget(context, manager, id, stationName, isPlaying)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            stationName: String?,
            isPlaying: Boolean,
        ) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPi = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val actionIntent = if (stationName != null) {
                PendingIntent.getBroadcast(
                    context,
                    1,
                    Intent(context, RadioWidgetProvider::class.java).setAction(ACTION_WIDGET_TOGGLE),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                launchPi
            }

            val views = RemoteViews(context.packageName, R.layout.widget_radio).apply {
                setTextViewText(
                    R.id.widget_status,
                    if (isPlaying) "LIVE • TRICKLENET RADIO" else "TRICKLENET RADIO"
                )
                setTextViewText(R.id.widget_station, stationName ?: "Tap to open & tune in")
                setTextViewText(
                    R.id.widget_play_btn,
                    when {
                        stationName == null -> "Open"
                        isPlaying -> "Pause"
                        else -> "Play"
                    }
                )
                setOnClickPendingIntent(R.id.widget_root, launchPi)
                setOnClickPendingIntent(R.id.widget_play_btn, actionIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
