package com.wendev.canalguard.features.records

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.repository.RecordFilter
import com.wendev.canalguard.repository.RecordSyncState
import com.wendev.canalguard.repository.ScanRecord
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardFilterChip
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardRecordRow
import com.wendev.canalguard.ui.components.CanalGuardSecondaryButton
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTextField
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.SeverityLevel
import com.wendev.canalguard.ui.components.SyncPillState
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewScanRecords
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.linear.DocumentText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
public fun RecordsScreen(
    records: List<ScanRecord> = emptyList(),
    filter: RecordFilter = RecordFilter(),
    isLoading: Boolean = false,
    error: String? = null,
    showingCachedRecords: Boolean = false,
    pendingRecordCount: Int = 0,
    onQueryChange: (String) -> Unit = {},
    onFromDateChange: (Long?) -> Unit = {},
    onToDateChange: (Long?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onRetry: () -> Unit = {},
    onOpenRecord: (ScanRecord) -> Unit = {},
    onScan: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val context = LocalContext.current
    val activeFilters = filter.query.isNotBlank() ||
        filter.fromEpochDay != null ||
        filter.toEpochDay != null
    val filteredRecords = remember(records, filter) { filterRecords(records, filter) }
    val groupedRecords = remember(filteredRecords) {
        filteredRecords.groupBy { formatRecordDay(it.capturedAtMillis) }
    }

    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Records")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(
                    horizontal = CanalGuardSpacing.md,
                    vertical = CanalGuardSpacing.sm,
                ),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
                ) {
                    CanalGuardMetaText(
                        text = when (filteredRecords.size) {
                            0 -> "No records"
                            1 -> "1 record"
                            else -> "${filteredRecords.size} records"
                        },
                        color = colors.inkMuted,
                    )
                    if (showingCachedRecords || pendingRecordCount > 0) {
                        CanalGuardSyncPill(
                            state = SyncPillState.Offline,
                            text = if (showingCachedRecords) {
                                "Offline · $pendingRecordCount pending"
                            } else {
                                "$pendingRecordCount pending"
                            },
                        )
                    }
                }
                CanalGuardTextButton(
                    text = "Refresh",
                    onClick = onRefresh,
                )
            }

            CanalGuardTextField(
                value = filter.query,
                onValueChange = onQueryChange,
                label = "Canal ID or name",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CanalGuardFilterChip(
                    label = filter.fromEpochDay?.let(::formatFilterDate) ?: "From date",
                    selected = filter.fromEpochDay != null,
                    onClick = {
                        openRecordDatePicker(context, filter.fromEpochDay, onFromDateChange)
                    },
                )
                CanalGuardFilterChip(
                    label = filter.toEpochDay?.let(::formatFilterDate) ?: "To date",
                    selected = filter.toEpochDay != null,
                    onClick = {
                        openRecordDatePicker(context, filter.toEpochDay, onToDateChange)
                    },
                )
                if (activeFilters) {
                    CanalGuardTextButton(
                        text = "Clear",
                        onClick = onClearFilters,
                    )
                }
            }

            if (error != null && records.isNotEmpty()) {
                CanalGuardMetaText(
                    text = error,
                    color = colors.severe,
                )
            }

            when {
                isLoading && records.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                    ) {
                        CircularProgressIndicator(color = colors.waterInk)
                        CanalGuardMetaText(
                            text = "Loading records…",
                            color = colors.inkMuted,
                        )
                    }
                }
                error != null && records.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                    ) {
                        CanalGuardMetaText(
                            text = error,
                            color = colors.severe,
                            textAlign = TextAlign.Center,
                        )
                        CanalGuardSecondaryButton(
                            text = "Try again",
                            onClick = onRetry,
                        )
                    }
                }
                filteredRecords.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (activeFilters) {
                        CanalGuardEmptyState(
                            icon = SolarIcons.Linear.DocumentText,
                            title = "No matching scans",
                            message = "Try changing the canal search or date range.",
                            actionText = "Clear filters",
                            onAction = onClearFilters,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        CanalGuardEmptyState(
                            icon = SolarIcons.Linear.DocumentText,
                            title = "No scans yet",
                            message = "Your saved scans will appear here. Start with Scan canal.",
                            actionText = "Scan canal",
                            onAction = onScan,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                else -> {
                    if (isLoading) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = colors.waterInk,
                                strokeWidth = 2.dp,
                            )
                            CanalGuardMetaText(
                                text = "Refreshing records…",
                                color = colors.inkMuted,
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = CanalGuardSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                    ) {
                        groupedRecords.forEach { (dayLabel, dayRecords) ->
                            item(key = "day-$dayLabel") {
                                CanalGuardMetaText(
                                    text = dayLabel,
                                    color = colors.inkMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                                )
                            }
                            items(
                                items = dayRecords,
                                key = { record -> record.id },
                            ) { record ->
                                CanalGuardRecordRow(
                                    canalName = record.displayCanalName,
                                    timestamp = formatRecordTime(record.capturedAtMillis),
                                    severity = record.severity ?: SeverityLevel.Inconclusive,
                                    severityLabel = recordSeverityLabel(record.severity),
                                    syncText = recordSyncStateLabel(record.syncState),
                                    syncState = recordSyncPillState(record.syncState),
                                    onClick = { onOpenRecord(record) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun filterRecords(records: List<ScanRecord>, filter: RecordFilter): List<ScanRecord> {
    val query = filter.query.trim()
    val fromDay = filter.fromEpochDay
    val toDay = filter.toEpochDay
    val zone = ZoneId.systemDefault()
    return records.filter { record ->
        val matchesQuery = query.isEmpty() || listOf(
            record.canalId,
            record.canalName,
            record.locationId,
            record.locationName,
            record.id,
        ).any { value -> value.contains(query, ignoreCase = true) }
        if (!matchesQuery) return@filter false
        if (fromDay == null && toDay == null) return@filter true
        val capturedDay = record.capturedAtMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()
        } ?: return@filter false
        val matchesFrom = fromDay == null || capturedDay >= fromDay
        val matchesTo = toDay == null || capturedDay <= toDay
        matchesFrom && matchesTo
    }
}

private fun openRecordDatePicker(
    context: Context,
    initialEpochDay: Long?,
    onDateSelected: (Long?) -> Unit,
) {
    val initial = initialEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            onDateSelected(LocalDate.of(year, month + 1, dayOfMonth).toEpochDay())
        },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    ).show()
}

internal fun formatRecordDay(millis: Long?): String {
    if (millis == null) return "Unknown date"
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
}

internal fun formatRecordTime(millis: Long?): String {
    if (millis == null) return "Unknown time"
    val time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
    return time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
}

internal fun formatFilterDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ISO_LOCAL_DATE)

internal fun recordSeverityLabel(severity: SeverityLevel?): String = when (severity) {
    SeverityLevel.Severe -> "Severe"
    SeverityLevel.Moderate -> "Moderate"
    SeverityLevel.Minor -> "Minor"
    SeverityLevel.Inconclusive, null -> "Inconclusive"
}

internal fun recordSyncStateLabel(state: RecordSyncState): String = when (state) {
    RecordSyncState.Pending -> "Pending"
    RecordSyncState.Synced -> "Synced"
    RecordSyncState.Failed -> "Failed"
}

internal fun recordSyncPillState(state: RecordSyncState): SyncPillState = when (state) {
    RecordSyncState.Pending -> SyncPillState.Offline
    RecordSyncState.Synced -> SyncPillState.Synced
    RecordSyncState.Failed -> SyncPillState.Failed
}

@Preview(name = "Records", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RecordsScreenPreview() {
    PreviewSurface {
        RecordsScreen(onScan = {})
    }
}

@Preview(name = "Records – populated", showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun RecordsScreenPopulatedPreview() {
    PreviewSurface {
        RecordsScreen(
            records = previewScanRecords(),
            showingCachedRecords = true,
            pendingRecordCount = 1,
        )
    }
}

@Preview(name = "Records – loading", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RecordsScreenLoadingPreview() {
    PreviewSurface {
        RecordsScreen(isLoading = true)
    }
}

@Preview(name = "Records – filtered empty", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RecordsScreenFilteredEmptyPreview() {
    PreviewSurface {
        RecordsScreen(
            records = previewScanRecords(),
            filter = RecordFilter(
                query = "canal-999",
                fromEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                toEpochDay = LocalDate.of(2026, 12, 31).toEpochDay(),
            ),
        )
    }
}

@Preview(name = "Records – error", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RecordsScreenErrorPreview() {
    PreviewSurface {
        RecordsScreen(error = "Could not load records. Try again.")
    }
}
