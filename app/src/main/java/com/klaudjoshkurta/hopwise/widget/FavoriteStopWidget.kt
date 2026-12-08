package com.klaudjoshkurta.hopwise.widget

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.klaudjoshkurta.hopwise.MainActivity
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveFavoriteStopsUseCase
import com.klaudjoshkurta.hopwise.ui.navigation.stopDeepLinkUri
import com.klaudjoshkurta.hopwise.work.WidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

/**
 * Glance widget: the first favorite stop and its next arrivals. Glance looks like Compose but
 * renders to RemoteViews, so it has its own (smaller) set of composables and modifiers.
 */
class FavoriteStopWidget : GlanceAppWidget() {

    /** Widgets aren't Hilt entry points, so we reach into the Hilt graph explicitly. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun observeFavoriteStops(): ObserveFavoriteStopsUseCase
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val observeFavorites = EntryPointAccessors
            .fromApplication(context, WidgetEntryPoint::class.java)
            .observeFavoriteStops()
        provideContent {
            val favorites by remember { observeFavorites() }.collectAsState(initial = null)
            GlanceTheme {
                WidgetContent(
                    context = context,
                    isLoading = favorites == null,
                    favorite = favorites?.firstOrNull(),
                    nowMillis = System.currentTimeMillis(),
                )
            }
        }
    }
}

@Composable
private fun WidgetContent(context: Context, isLoading: Boolean, favorite: FavoriteStop?, nowMillis: Long) {
    val openIntent = if (favorite != null) {
        Intent(Intent.ACTION_VIEW, stopDeepLinkUri(favorite.stop.code).toUri(), context, MainActivity::class.java)
    } else {
        Intent(context, MainActivity::class.java)
    }
    val preferGreek = context.resources.configuration.locales[0].language == "el"
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openIntent)),
    ) {
        when {
            isLoading -> Text(context.getString(R.string.loading), style = TextStyle(color = GlanceTheme.colors.onSurface))
            favorite == null -> {
                Text(
                    text = context.getString(R.string.widget_empty_title),
                    style = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                )
                Text(
                    text = context.getString(R.string.widget_empty_body),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                )
            }
            else -> {
                Text(
                    text = favorite.stop.localizedName(preferGreek),
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GlanceTheme.colors.onSurface),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(6.dp))
                if (favorite.nextArrivals.isEmpty()) {
                    Text(
                        text = context.getString(R.string.arrivals_empty_title),
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                    )
                }
                favorite.nextArrivals.take(3).forEach { arrival ->
                    val line = arrival.lineId ?: "—"
                    val minutes = context.resources.getQuantityString(
                        R.plurals.minutes_short, arrival.minutesUntilArrival, arrival.minutesUntilArrival,
                    )
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)
                            .semantics { contentDescription = context.getString(R.string.cd_arrival, line, minutes) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = line,
                            style = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.primary),
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        Text(
                            text = arrival.localizedRouteName(preferGreek).orEmpty(),
                            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        Text(
                            text = minutes,
                            style = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                        )
                    }
                }
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = formatUpdatedAgo(context, favorite.lastUpdatedMillis, nowMillis),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                )
            }
        }
    }
}

private fun formatUpdatedAgo(context: Context, lastUpdatedMillis: Long?, nowMillis: Long): String {
    if (lastUpdatedMillis == null) return context.getString(R.string.updated_never)
    val minutes = ((nowMillis - lastUpdatedMillis) / 60_000).toInt().coerceAtLeast(0)
    return if (minutes < 1) context.getString(R.string.updated_just_now)
    else context.resources.getQuantityString(R.plurals.updated_minutes_ago, minutes, minutes)
}

class FavoriteStopWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FavoriteStopWidget()
}

class GlanceWidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : WidgetUpdater {
    override suspend fun updateAll() = FavoriteStopWidget().updateAll(context)
}
