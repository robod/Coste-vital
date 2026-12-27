package com.costevital.app.widget

import android.content.Context
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.costevital.app.CosteVitalApp
import com.costevital.app.MainActivity
import com.costevital.app.R
import com.costevital.app.ui.util.formatMoney
import kotlinx.coroutines.flow.first

/** Colores del widget alineados con el tema de la app (Material 3). */
private val WidgetColors = ColorProviders(
    lightColorScheme(
        primary = Color(0xFF2E6B4F),
        onPrimary = Color(0xFFFFFFFF),
        surface = Color(0xFFF7FBF6),
        onSurface = Color(0xFF1A1C1A),
        onSurfaceVariant = Color(0xFF414942),
    ),
    darkColorScheme(
        primary = Color(0xFF97D7B4),
        onPrimary = Color(0xFF003824),
        surface = Color(0xFF101410),
        onSurface = Color(0xFFE1E3DF),
        onSurfaceVariant = Color(0xFFBFC9BF),
    ),
)

/**
 * Widget de pantalla de inicio: muestra el dinero evitado este año (SavedEvent del año en curso).
 * - Usuario Pro: importe formateado con el símbolo de moneda de los ajustes.
 * - Usuario gratis: aviso discreto de desbloqueo (sin romper el layout en tamaños pequeños).
 * Al pulsar en cualquier caso se abre la app.
 */
class SavedAmountWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val container = (appContext as CosteVitalApp).container
        // El estado en memoria puede no estar listo si el proceso acaba de arrancar.
        val isPro = container.billing.isPro.value ||
            container.billing.restorePurchases().getOrDefault(false)
        val totalSaved = container.repository.totalSavedThisYear()
        val symbol = container.settingsRepository.settings.first().currencySymbol

        val title = appContext.getString(R.string.widget_title)
        val lockedText = appContext.getString(R.string.widget_pro_locked)
        val amountText = formatMoney(totalSaved, symbol)

        provideContent {
            GlanceTheme(colors = WidgetColors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(16.dp)
                        .background(GlanceTheme.colors.surface)
                        .padding(12.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Column(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = title,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                        if (isPro) {
                            Text(
                                text = amountText,
                                style = TextStyle(
                                    color = GlanceTheme.colors.primary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        } else {
                            Text(
                                text = lockedText,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Receptor del widget: lo registra el manifiesto. */
class SavedAmountWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SavedAmountWidget()
}

/**
 * Actualiza todos los widgets colocados en la pantalla de inicio.
 * Se llama al registrar un SavedEvent, al cambiar la moneda y al cambiar el estado Pro.
 */
suspend fun refreshSavedAmountWidget(context: Context) {
    SavedAmountWidget().updateAll(context.applicationContext)
}
