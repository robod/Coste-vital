package com.costevital.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.costevital.app.R
import com.costevital.app.data.local.SavedEvent
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.util.formatMoney
import java.time.Instant
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Historial de ahorros: total, año, mes y lista agrupada por mes. */
@Composable
fun HistoryScreen(viewModel: CosteVitalViewModel) {
    val savedEvents by viewModel.savedEvents.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val symbol = settings.currencySymbol

    val zone = remember { ZoneId.systemDefault() }
    val today = remember { YearMonth.now(zone) }
    val currentYear = remember { Year.now(zone) }

    val total = remember(savedEvents) { savedEvents.sumOf { it.amountSaved } }
    val totalThisYear = remember(savedEvents, currentYear) {
        savedEvents
            .filter { Instant.ofEpochMilli(it.savedAtEpochMs).atZone(zone).year == currentYear.value }
            .sumOf { it.amountSaved }
    }
    val totalThisMonth = remember(savedEvents, today) {
        savedEvents
            .filter { YearMonth.from(Instant.ofEpochMilli(it.savedAtEpochMs).atZone(zone)) == today }
            .sumOf { it.amountSaved }
    }
    val groups = remember(savedEvents, zone) {
        savedEvents.groupBy { YearMonth.from(Instant.ofEpochMilli(it.savedAtEpochMs).atZone(zone)) }
    }
    val monthHeaderFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.history_total_label),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = formatMoney(total, symbol),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            R.string.history_this_year,
                            formatMoney(totalThisYear, symbol),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.history_this_month,
                            formatMoney(totalThisMonth, symbol),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Text(
                text = stringResource(R.string.history_section_title),
                style = MaterialTheme.typography.titleLarge,
            )

            if (savedEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                groups.forEach { (month, events) ->
                    MonthGroup(
                        monthLabel = capitalize(month.atDay(1).format(monthHeaderFormat)),
                        monthTotal = events.sumOf { it.amountSaved },
                        events = events,
                        symbol = symbol,
                        dateFormat = dateFormat,
                        zone = zone,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGroup(
    monthLabel: String,
    monthTotal: Double,
    events: List<SavedEvent>,
    symbol: String,
    dateFormat: DateTimeFormatter,
    zone: ZoneId,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = formatMoney(monthTotal, symbol),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                events.forEachIndexed { index, event ->
                    if (index > 0) {
                        HorizontalDivider()
                    }
                    SavedEventRow(event = event, symbol = symbol, dateFormat = dateFormat, zone = zone)
                }
            }
        }
    }
}

@Composable
private fun SavedEventRow(
    event: SavedEvent,
    symbol: String,
    dateFormat: DateTimeFormatter,
    zone: ZoneId,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = event.sourceTitle,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = Instant.ofEpochMilli(event.savedAtEpochMs).atZone(zone).format(dateFormat),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = formatMoney(event.amountSaved, symbol),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun capitalize(text: String): String =
    if (text.isEmpty()) text else text.substring(0, 1).uppercase() + text.substring(1)
