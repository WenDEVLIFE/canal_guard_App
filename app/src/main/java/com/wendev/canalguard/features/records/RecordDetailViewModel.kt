package com.wendev.canalguard.features.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.ScanRecord
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecordDetailUiState(
    val record: ScanRecord,
    val photoDeleted: Boolean = false,
)

class RecordDetailViewModel(
    record: ScanRecord,
    private val recordRepository: RecordRepository,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecordDetailUiState(record = record))
    val uiState: StateFlow<RecordDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val overlaid = recordRepository.overlayLocalPhoto(record)
            _uiState.update { state ->
                if (state.photoDeleted || state.record.id != overlaid.id) {
                    state
                } else {
                    state.copy(record = overlaid)
                }
            }
        }
    }

    fun back() = navigator.backToRecords()

    fun deletePhoto() {
        val recordId = _uiState.value.record.id
        viewModelScope.launch {
            recordRepository.deleteLocalPhoto(recordId)
            _uiState.update { state ->
                state.copy(
                    record = state.record.copy(photoPath = null),
                    photoDeleted = true,
                )
            }
        }
    }
}
