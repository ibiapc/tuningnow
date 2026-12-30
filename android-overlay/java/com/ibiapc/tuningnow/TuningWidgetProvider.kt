package com.ibiapc.tuningnow

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class TuningWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        const val PREFS_NAME = "tuningnow_widget_prefs"
        const val KEY_TARGET_HZ = "target_hz"
        const val KEY_TARGET_NOTE = "target_note"
        const val KEY_NOISE_ACTIVE = "noise_active"
        const val EXTRA_ACTION = "tuning_action"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TuningWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        private fun createActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_ACTION, action)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val targetHz = prefs.getString(KEY_TARGET_HZ, "175.0") ?: "175.0"
            val targetNote = prefs.getString(KEY_TARGET_NOTE, "F3") ?: "F3"
            val noiseActive = prefs.getBoolean(KEY_NOISE_ACTIVE, false)

            val views = RemoteViews(context.packageName, R.layout.tuning_widget_2x2)
            views.setTextViewText(R.id.widgetTargetHz, targetHz)
            views.setTextViewText(
                R.id.widgetTargetSub,
                if (noiseActive) "Hz · $targetNote · Ruído ✓" else "Hz · $targetNote"
            )

            // Quick-launch actions
            views.setOnClickPendingIntent(
                R.id.widgetRoot,
                createActionPendingIntent(context, "open", 100)
            )
            views.setOnClickPendingIntent(
                R.id.widgetBtnMic,
                createActionPendingIntent(context, "mic", 101)
            )
            views.setOnClickPendingIntent(
                R.id.widgetBtnNoise,
                createActionPendingIntent(context, "noise", 102)
            )
            views.setOnClickPendingIntent(
                R.id.widgetBtnCockpit,
                createActionPendingIntent(context, "cockpit", 103)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
