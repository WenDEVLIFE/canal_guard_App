package com.wendev.canalguard.features.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.RecordFilter
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.RecordSyncState
import com.wendev.canalguard.repository.ScanRecord
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecordsUiState(
    val records: List<ScanRecord> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val showingCachedRecords: Boolean = false,
    val pendingRecordCount: Int = 0,
    val filter: RecordFilter = RecordFilter(),
)

class RecordsViewModel(
    private val recordRepository: RecordRepository,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecordsUiState())
    val uiState: StateFlow<RecordsUiState> = _uiState.asStateFlow()

    init {
        loadRecords()
    }

    private fun loadRecords() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val result = recordRepository.loadRecords()
                _uiState.update {
                    it.copy(
                        records = result.records,
                        isLoading = false,
                        error = null,
                        showingCachedRecords = result.fromCache,
                        pendingRecordCount = result.records.count { record ->
                            record.syncState == RecordSyncState.Pending
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "Could not load records. Try again.")
                }
            }
        }
    }

    fun refreshRecords() = loadRecords()

    fun retryRecords() = loadRecords()

    fun setRecordFilterQuery(query: String) {
        _uiState.update {
            it.copy(filter = it.filter.copy(query = query))
        }
    }

    fun setRecordFilterFromDate(epochDay: Long?) {
        _uiState.update {
            it.copy(filter = it.filter.copy(fromEpochDay = epochDay))
        }
    }

    fun setRecordFilterToDate(epochDay: Long?) {
        _uiState.update {
            it.copy(filter = it.filter.copy(toEpochDay = epochDay))
        }
    }

    fun clearRecordFilters() {
        _uiState.update {
            it.copy(filter = RecordFilter())
        }
    }

    fun openRecord(record: ScanRecord) = navigator.openRecord(record)

    fun onScan() = navigator.openScanTab()
}
