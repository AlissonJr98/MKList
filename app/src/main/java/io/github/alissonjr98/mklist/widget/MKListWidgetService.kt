package io.github.alissonjr98.mklist.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import dagger.hilt.android.EntryPointAccessors
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import kotlinx.coroutines.runBlocking

class MKListWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        MKListRemoteViewsFactory(applicationContext)
}

private class MKListRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var pendingItems: List<ShoppingItemEntity> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        pendingItems = runCatching {
            val db = EntryPointAccessors.fromApplication(
                context.applicationContext,
                MKListWidgetEntryPoint::class.java
            ).database()
            runBlocking {
                val activeList = db.shoppingListDao().getMostRecentActiveList()
                    ?: return@runBlocking emptyList()
                db.shoppingItemDao().getByListId(activeList.id)
                    .filterNot { it.isChecked }
                    .take(30)
            }
        }.getOrDefault(emptyList())
    }

    override fun onDestroy() {
        pendingItems = emptyList()
    }

    override fun getCount(): Int = pendingItems.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_mklist_item)
        val item = pendingItems.getOrNull(position) ?: return views

        val qtyText = "${Formatters.formatQuantity(item.quantity)} ${context.getString(item.unit.shortLabelRes)}"
        views.setTextViewText(R.id.widget_item_name, item.name)
        views.setTextViewText(R.id.widget_item_qty, qtyText)

        val fillInIntent = Intent().apply {
            putExtra(MKListAppWidgetProvider.EXTRA_ITEM_ID, item.id)
        }
        views.setOnClickFillInIntent(R.id.widget_item_row, fillInIntent)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = pendingItems.getOrNull(position)?.id ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
