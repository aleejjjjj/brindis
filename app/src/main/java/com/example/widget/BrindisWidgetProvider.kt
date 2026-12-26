package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.prefs.WidgetPrefsBridge

class BrindisWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BrindisWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val views = buildRemoteViews(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, BrindisWidgetProvider::class.java)
            val successIntent = Intent(context, BrindisWidgetProvider::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                successIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return manager.requestPinAppWidget(provider, null, pendingIntent)
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val snap = WidgetPrefsBridge.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_brindis)

            views.setInt(R.id.widget_root, "setBackgroundColor", snap.bgColor)
            views.setTextViewText(R.id.widget_title, snap.title)
            views.setTextColor(R.id.widget_title, snap.primaryColor)

            views.setTextViewText(R.id.widget_outings_value, snap.outings.toString())
            views.setTextColor(R.id.widget_outings_value, snap.textColor)
            views.setTextViewText(R.id.widget_outings_label, "SALIDAS / ${snap.goal}")

            if (snap.hideDrinks) {
                views.setViewVisibility(R.id.widget_drinks_container, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_drinks_container, View.VISIBLE)
                views.setTextViewText(R.id.widget_drinks_value, snap.drinks.toString())
                views.setTextColor(R.id.widget_drinks_value, snap.secondaryColor)
            }

            views.setTextViewText(R.id.widget_top_drink, "★ ${snap.topDrink}")
            views.setTextColor(R.id.widget_top_drink, snap.textColor)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            return views
        }
    }
}
