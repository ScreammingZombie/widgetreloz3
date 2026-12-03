package com.example.clockwidget

import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.util.TypedValue
import android.widget.RemoteViews

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) render(context, manager, id)
    }

    // Se llama cada vez que el usuario cambia el tamaño del widget
    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle?
    ) {
        render(context, manager, id)
    }

    // Si cambia el fondo de pantalla, se recalcula el color del texto
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "android.intent.action.WALLPAPER_CHANGED") {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            onUpdate(context, manager, ids)
        }
    }

    private fun render(context: Context, manager: AppWidgetManager, id: Int) {
        val opts = manager.getAppWidgetOptions(id)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val widthDp = (if (landscape) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
                       else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))
            .takeIf { it > 0 } ?: 300
        val heightDp = (if (landscape) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
                        else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
            .takeIf { it > 0 } ?: 70

        // La hora crece con el widget: la limita el alto o el ancho, lo que llegue primero
        val timeSize = minOf((heightDp - 8) / 1.15f, (widthDp - 24) / 3.0f).coerceIn(18f, 160f)
        val smallSize = (timeSize * 0.20f).coerceAtLeast(9f)
        val bigSize = (timeSize * 0.30f).coerceAtLeast(12f)
        val color = pickTextColor(context)

        val views = RemoteViews(context.packageName, R.layout.clock_widget)
        views.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_DIP, timeSize)
        views.setTextViewTextSize(R.id.dow, TypedValue.COMPLEX_UNIT_DIP, smallSize)
        views.setTextViewTextSize(R.id.day, TypedValue.COMPLEX_UNIT_DIP, bigSize)
        views.setTextViewTextSize(R.id.month, TypedValue.COMPLEX_UNIT_DIP, smallSize)
        for (v in intArrayOf(R.id.time, R.id.dow, R.id.day, R.id.month)) {
            views.setTextColor(v, color)
        }

        // Tocar el reloj abre la app de reloj del sistema (alarma, cronometro, temporizador...)
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        for (v in intArrayOf(R.id.root, R.id.time, R.id.dow, R.id.day, R.id.month)) {
            views.setOnClickPendingIntent(v, pi)
        }

        manager.updateAppWidget(id, views)
    }

    // Blanco sobre fondos oscuros, casi negro sobre fondos claros
    private fun pickTextColor(context: Context): Int {
        if (Build.VERSION.SDK_INT >= 27) {
            try {
                val colors = WallpaperManager.getInstance(context)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                if (colors != null) {
                    val list = listOfNotNull(
                        colors.primaryColor, colors.secondaryColor, colors.tertiaryColor
                    )
                    if (list.isNotEmpty()) {
                        val lum = list.map { Color.luminance(it.toArgb()) }.average()
                        return if (lum > 0.55) 0xFF101010.toInt() else Color.WHITE
                    }
                }
            } catch (e: Exception) {
                // si falla, usamos blanco
            }
        }
        return Color.WHITE
    }
}
