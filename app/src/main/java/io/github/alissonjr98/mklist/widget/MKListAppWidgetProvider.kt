package io.github.alissonjr98.mklist.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.net.toUri
import dagger.hilt.android.EntryPointAccessors
import io.github.alissonjr98.mklist.MainActivity
import io.github.alissonjr98.mklist.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget interativo na tela inicial do Android:
 * - Exibe os itens pendentes da lista de compras ativa mais recente.
 * - Permite tocar em qualquer item para marca-lo como comprado sem abrir o app.
 */
class MKListAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_ITEM) {
            val itemId = intent.getLongExtra(EXTRA_ITEM_ID, 0L)
            if (itemId <= 0L) return
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val db = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        MKListWidgetEntryPoint::class.java
                    ).database()
                    val item = db.shoppingItemDao().getById(itemId)
                    if (item != null) {
                        val now = System.currentTimeMillis()
                        db.shoppingItemDao().setChecked(itemId, !item.isChecked, now)
                        db.shoppingListDao().touchUpdatedAt(item.listId, now)
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, MKListAppWidgetProvider::class.java)
                    )
                    updateAllWidgets(context, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun updateAllWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val db = runCatching {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                MKListWidgetEntryPoint::class.java
            ).database()
        }.getOrNull() ?: return

        val activeList = db.shoppingListDao().getMostRecentActiveList()
        val items = activeList?.let { db.shoppingItemDao().getByListId(it.id) }.orEmpty()
        val pendingCount = items.count { !it.isChecked }
        val totalCount = items.size

        val title = activeList?.name ?: context.getString(R.string.app_name)
        val subtitle = when {
            activeList == null -> context.getString(R.string.widget_no_list_subtitle)
            totalCount == 0 -> context.getString(R.string.widget_empty_list_subtitle)
            pendingCount == 0 -> context.getString(R.string.widget_all_done_subtitle)
            else -> context.getString(R.string.widget_pending_subtitle, pendingCount, totalCount)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleTemplateIntent = Intent(context, MKListAppWidgetProvider::class.java).apply {
            action = ACTION_TOGGLE_ITEM
        }
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val toggleTemplatePendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            toggleTemplateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
        )

        for (widgetId in appWidgetIds) {
            val serviceIntent = Intent(context, MKListWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                // URI unica garante que o launcher crie uma Factory independente por widget
                data = "mklist://widget/$widgetId".toUri()
            }

            val views = RemoteViews(context.packageName, R.layout.widget_mklist).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_subtitle, subtitle)
                setOnClickPendingIntent(R.id.widget_header, openAppPendingIntent)
                setOnClickPendingIntent(R.id.widget_empty_view, openAppPendingIntent)
                @Suppress("DEPRECATION")
                setRemoteAdapter(R.id.widget_list_view, serviceIntent)
                setEmptyView(R.id.widget_list_view, R.id.widget_empty_view)
                setPendingIntentTemplate(R.id.widget_list_view, toggleTemplatePendingIntent)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }

        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list_view)
    }

    companion object {
        const val ACTION_TOGGLE_ITEM = "io.github.alissonjr98.mklist.widget.ACTION_TOGGLE_ITEM"
        const val EXTRA_ITEM_ID = "extra_item_id"
    }
}
