package io.github.alissonjr98.mklist.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alissonjr98.mklist.data.local.db.MKListDatabase
import io.github.alissonjr98.mklist.domain.repository.WidgetRefresher
import javax.inject.Inject
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MKListWidgetEntryPoint {
    fun database(): MKListDatabase
}

@Singleton
class AndroidWidgetRefresher @Inject constructor(
    @param:ApplicationContext private val context: Context
) : WidgetRefresher {

    override fun refreshWidgets() {
        notifyWidgetsUpdated(context)
    }

    companion object {
        fun notifyWidgetsUpdated(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, MKListAppWidgetProvider::class.java)
                val widgetIds = manager.getAppWidgetIds(component)
                if (widgetIds.isEmpty()) return

                val updateIntent = Intent(appContext, MKListAppWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
                }
                appContext.sendBroadcast(updateIntent)
            }
        }
    }
}
