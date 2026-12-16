package com.klaudjoshkurta.hopwise.widget

import android.content.Context
import com.klaudjoshkurta.hopwise.work.RefreshFavoritesWorker
import com.klaudjoshkurta.hopwise.data.local.dao.FavoriteDao
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.klaudjoshkurta.hopwise.MainActivity
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveFavoriteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObservePrivacyConsentUseCase
import com.klaudjoshkurta.hopwise.ui.navigation.stopDeepLinkUri
import com.klaudjoshkurta.hopwise.ui.theme.DarkOnPrimary
import com.klaudjoshkurta.hopwise.ui.theme.DarkOnPrimaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.DarkOnSecondaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.DarkOnSurface
import com.klaudjoshkurta.hopwise.ui.theme.DarkOnSurfaceVariant
import com.klaudjoshkurta.hopwise.ui.theme.DarkPrimary
import com.klaudjoshkurta.hopwise.ui.theme.DarkPrimaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.DarkSecondaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.DarkSurface
import com.klaudjoshkurta.hopwise.ui.theme.LightOnPrimary
import com.klaudjoshkurta.hopwise.ui.theme.LightOnPrimaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.LightOnSecondaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.LightOnSurface
import com.klaudjoshkurta.hopwise.ui.theme.LightOnSurfaceVariant
import com.klaudjoshkurta.hopwise.ui.theme.LightPrimary
import com.klaudjoshkurta.hopwise.ui.theme.LightPrimaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.LightSecondaryContainer
import com.klaudjoshkurta.hopwise.ui.theme.LightSurface
import com.klaudjoshkurta.hopwise.work.WidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Arrivals this close are shown in the accent colour, as in the app. */
private const val SOON_MINUTES = 2

/** Roughly the height the header and the next-bus card take, padding included. */
private val HeroLayoutHeight = 190.dp

/** Height of one "then" row, and how many of them at most. */
private val ThenRowHeight = 36.dp
private const val MAX_THEN_ROWS = 3

/**
 * The app's palette for the widget, light and dark, taken from the same values as the app theme
 * (see ui/theme/Color.kt) so the widget matches the app rather than the wallpaper.
 */
private object WidgetColors {
    val background = ColorProvider(day = LightSurface, night = DarkSurface)
    val onBackground = ColorProvider(day = LightOnSurface, night = DarkOnSurface)
    val muted = ColorProvider(day = LightOnSurfaceVariant, night = DarkOnSurfaceVariant)
    val accent = ColorProvider(day = LightPrimary, night = DarkPrimary)
    val onAccent = ColorProvider(day = LightOnPrimary, night = DarkOnPrimary)
    val card = ColorProvider(day = LightPrimaryContainer, night = DarkPrimaryContainer)
    val onCard = ColorProvider(day = LightOnPrimaryContainer, night = DarkOnPrimaryContainer)
    val icon = ColorProvider(day = LightSecondaryContainer, night = DarkSecondaryContainer)
    val onIcon = ColorProvider(day = LightOnSecondaryContainer, night = DarkOnSecondaryContainer)
}

/**
 * Glance widget: the first favourite stop and its next arrivals. A header with a bus on a tinted
 * disc, the stop's name and how fresh the data is; then the next bus as a large tinted card (line
 * number, where it's heading, minutes in big type); then, if the widget is tall enough, up to
 * three later buses. Tapping opens the stop.
 *
 * Glance looks like Compose but renders to RemoteViews, so it has its own (smaller) set of
 * composables and modifiers.
 */
class FavoriteStopWidget : GlanceAppWidget() {

    /** Re-laid out for the widget's exact size, so a taller widget shows more arrivals. */
    override val sizeMode: SizeMode = SizeMode.Exact

    /** Widgets aren't Hilt entry points, so we reach into the Hilt graph explicitly. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun favoritesDao(): FavoriteDao
        fun observeFavoriteStops(): ObserveFavoriteStopsUseCase
        fun observePrivacyConsent(): ObservePrivacyConsentUseCase
        fun telemetry(): Telemetry
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val observeFavorites = EntryPointAccessors
            .fromApplication(context, WidgetEntryPoint::class.java)
            .observeFavoriteStops()
        provideContent {
            val favorites by remember { observeFavorites() }.collectAsState(initial = null)
            WidgetContent(
                context = context,
                isLoading = favorites == null,
                favorite = favorites?.firstOrNull(),
                nowMillis = System.currentTimeMillis(),
            )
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
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.background)
            .cornerRadius(24.dp)
            .padding(20.dp)
            .clickable(actionStartActivity(openIntent)),
    ) {
        when {
            isLoading -> WidgetMessage(title = context.getString(R.string.loading), body = null)
            favorite == null -> WidgetMessage(
                title = context.getString(R.string.widget_empty_title),
                body = context.getString(R.string.widget_empty_body),
            )
            else -> WidgetStop(context, favorite, nowMillis)
        }
    }
}

/** The stop's header, the next bus as a large card, then the buses after it if there's room. */
@Composable
private fun WidgetStop(context: Context, favorite: FavoriteStop, nowMillis: Long) {
    val preferGreek = context.resources.configuration.locales[0].language == "el"
    val arrivals = favorite.nextArrivals.sortedBy { it.minutesUntilArrival }
    // Whatever height is left under the header and the next-bus card goes to "then" rows.
    val spareHeight = LocalSize.current.height - HeroLayoutHeight
    val extraRows = (spareHeight.value / ThenRowHeight.value).toInt().coerceIn(0, MAX_THEN_ROWS)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
        WidgetBusIcon()
        Spacer(GlanceModifier.width(12.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                text = favorite.stop.localizedName(preferGreek),
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, color = WidgetColors.onBackground),
                maxLines = 1,
            )
            Text(
                text = formatUpdatedAgo(context, favorite.lastUpdatedMillis, nowMillis),
                style = TextStyle(fontSize = 13.sp, color = WidgetColors.muted),
                maxLines = 1,
            )
        }
    }
    Spacer(GlanceModifier.height(14.dp))

    val next = arrivals.firstOrNull()
    if (next == null) {
        WidgetNoArrivals(context)
        return
    }
    WidgetNextBus(context, next, preferGreek)

    val then = arrivals.drop(1).take(extraRows)
    if (then.isNotEmpty()) {
        Spacer(GlanceModifier.height(14.dp))
        Text(
            text = context.getString(R.string.widget_then),
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = WidgetColors.muted),
        )
        then.forEach { arrival -> WidgetThenRow(context, arrival, preferGreek) }
    }
}

/**
 * The next bus, front and centre: a tinted card with the line number on an accent block and where
 * it's heading on the left, and the minutes in large type on the right.
 */
@Composable
private fun WidgetNextBus(context: Context, arrival: Arrival, preferGreek: Boolean) {
    val line = arrival.lineId ?: "—"
    val minutes = arrival.minutesUntilArrival
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(WidgetColors.card)
            .cornerRadius(20.dp)
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .semantics { contentDescription = context.getString(R.string.cd_arrival, line, minutesText(context, minutes)) },
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.widget_next_bus),
                style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = WidgetColors.onCard),
            )
            Spacer(GlanceModifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .height(30.dp)
                        .background(WidgetColors.accent)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 10.dp),
                ) {
                    Text(
                        text = line,
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = WidgetColors.onAccent),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.width(10.dp))
                Text(
                    text = arrival.localizedRouteName(preferGreek).orEmpty(),
                    style = TextStyle(fontSize = 15.sp, color = WidgetColors.onCard),
                    maxLines = 2,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
        Spacer(GlanceModifier.width(12.dp))
        if (minutes <= 0) {
            Text(
                text = context.getString(R.string.arrival_now),
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, color = WidgetColors.onCard),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = minutes.toString(),
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 40.sp, color = WidgetColors.onCard),
                )
                Text(
                    text = context.resources.getQuantityString(R.plurals.widget_minutes_unit, minutes),
                    style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = WidgetColors.onCard),
                )
            }
        }
    }
}

/** A later bus: the line number on a soft block, where it's heading, and the minutes. */
@Composable
private fun WidgetThenRow(context: Context, arrival: Arrival, preferGreek: Boolean) {
    val line = arrival.lineId ?: "—"
    val minutes = minutesText(context, arrival.minutesUntilArrival)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .semantics { contentDescription = context.getString(R.string.cd_arrival, line, minutes) },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .width(48.dp)
                .height(28.dp)
                .background(WidgetColors.card)
                .cornerRadius(9.dp),
        ) {
            Text(
                text = line,
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WidgetColors.onCard),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.width(12.dp))
        Text(
            text = arrival.localizedRouteName(preferGreek).orEmpty(),
            style = TextStyle(fontSize = 15.sp, color = WidgetColors.onBackground),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = minutes,
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (arrival.minutesUntilArrival <= SOON_MINUTES) WidgetColors.accent else WidgetColors.onBackground,
            ),
        )
    }
}

/** In place of the next-bus card when nothing is due. */
@Composable
private fun WidgetNoArrivals(context: Context) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(WidgetColors.card)
            .cornerRadius(20.dp)
            .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
        Text(
            text = context.getString(R.string.arrivals_empty_title),
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, color = WidgetColors.onCard),
        )
    }
}

/** "Now", or "3 min" in the app's short format. */
private fun minutesText(context: Context, minutes: Int): String =
    if (minutes <= 0) context.getString(R.string.arrival_now)
    else context.resources.getQuantityString(R.plurals.minutes_short, minutes, minutes)

/** A bus on a tinted disc, as in the app's stop rows. */
@Composable
private fun WidgetBusIcon() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .size(40.dp)
            .background(WidgetColors.icon)
            .cornerRadius(20.dp),
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_bus),
            contentDescription = null,
            colorFilter = ColorFilter.tint(WidgetColors.onIcon),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

/** Loading or "add a favourite": a bus icon over a centred title and an optional line of help. */
@Composable
private fun WidgetMessage(title: String, body: String?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier.fillMaxSize(),
    ) {
        WidgetBusIcon()
        Spacer(GlanceModifier.height(8.dp))
        Text(
            text = title,
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = WidgetColors.onBackground,
                textAlign = TextAlign.Center,
            ),
        )
        if (body != null) {
            Text(
                text = body,
                style = TextStyle(fontSize = 12.sp, color = WidgetColors.muted, textAlign = TextAlign.Center),
            )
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

    /**
     * The first Hopwise widget was placed: log a bare "widget_added" (only if usage statistics are
     * allowed). The process may have just been started for this broadcast, so the stored consent
     * is applied first rather than racing the Application's own apply.
     */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val entry = EntryPointAccessors.fromApplication(context, FavoriteStopWidget.WidgetEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (entry.favoritesDao().observeAll().first().isEmpty()) RefreshFavoritesWorker.cancel(context)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshFavoritesWorker.schedule(context)
        val entryPoint = EntryPointAccessors.fromApplication(context, FavoriteStopWidget.WidgetEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val telemetry = entryPoint.telemetry()
                telemetry.applyConsent(entryPoint.observePrivacyConsent()().first())
                telemetry.logEvent(TelemetryEvent.WidgetAdded)
            } finally {
                pending.finish()
            }
        }
    }
}

class GlanceWidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : WidgetUpdater {
    override suspend fun updateAll() = FavoriteStopWidget().updateAll(context)
}
