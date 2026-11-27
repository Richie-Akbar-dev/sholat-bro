package com.sholatapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.sholatapp.MainActivity
import com.sholatapp.R
import com.sholatapp.data.DzikirWidgetSelectionStore
import com.sholatapp.model.DzikirItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home-screen list Widget for the Dzikir chosen from the app. The provider only
 * renders local SharedPreferences data; it never fetches text or state over a
 * network connection.
 */
class DzikirWidgetReceiver : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                // The selected local list is deliberately redrawn at every
                // date/time boundary as a fallback to the app's midnight
                // scheduler, including after a launcher or system restart.
                refreshAsync(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // RemoteViews construction and preference reads must not use the
        // receiver main thread supplied by a launcher placement/update.
        refreshAsync(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refreshAsync(context)
    }

    private fun refreshAsync(context: Context) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DzikirWidgetReceiver::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            widgetIds.forEach { widgetId -> updateWidget(context, manager, widgetId) }
            if (widgetIds.isNotEmpty()) {
                manager.notifyAppWidgetViewDataChanged(widgetIds, R.id.dzikir_widget_list)
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val selectedCount = DzikirWidgetSelectionStore.selectedIds(context).size
            val views = RemoteViews(context.packageName, R.layout.dzikir_widget_layout)
            views.setTextViewText(
                R.id.dzikir_widget_subtitle,
                if (selectedCount == 0) {
                    "Pilih zikir dari aplikasi"
                } else {
                    "$selectedCount zikir pilihan · ketuk untuk membuka"
                }
            )
            views.setViewVisibility(
                R.id.dzikir_widget_list,
                if (selectedCount == 0) View.GONE else View.VISIBLE
            )
            views.setViewVisibility(
                R.id.dzikir_widget_empty,
                if (selectedCount == 0) View.VISIBLE else View.GONE
            )

            val remoteIntent = Intent(context, DzikirWidgetRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse("sholatapp://widget/dzikir/list/$widgetId")
            }
            views.setRemoteAdapter(R.id.dzikir_widget_list, remoteIntent)
            views.setEmptyView(R.id.dzikir_widget_list, R.id.dzikir_widget_empty)

            val openDzikir = dzikirOpenPendingIntent(context, widgetId)
            views.setOnClickPendingIntent(R.id.dzikir_widget_root, openDzikir)
            views.setPendingIntentTemplate(R.id.dzikir_widget_list, openDzikir)
            manager.updateAppWidget(widgetId, views)
        }

        private fun dzikirOpenPendingIntent(context: Context, widgetId: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", "zikir")
                data = Uri.parse("sholatapp://widget/dzikir/open/$widgetId")
            }
            return PendingIntent.getActivity(
                context,
                widgetId + 30_000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

/** Supplies one RemoteViews row per locally selected Dzikir item. */
class DzikirWidgetRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsService.RemoteViewsFactory =
        DzikirWidgetRemoteViewsFactory(applicationContext)
}

private class DzikirWidgetRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {
    private var items: List<DzikirItem> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        items = DzikirWidgetSelectionStore.selectedItems(context)
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.dzikir_widget_item)
        val item = items.getOrNull(position) ?: return views
        views.setTextViewText(R.id.dzikir_widget_item_arabic, item.arabic)
        views.setTextViewText(R.id.dzikir_widget_item_latin, item.latin)
        views.setOnClickFillInIntent(
            R.id.dzikir_widget_item_root,
            Intent().apply {
                putExtra("open_tab", "zikir")
                putExtra("dzikir_item_id", item.id)
            }
        )
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
