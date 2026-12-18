package com.wendev.canalguard.worker

import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.ScanRecord
import com.wendev.canalguard.ui.components.DetectionMode

sealed interface WorkerScreen {
    data object Loading : WorkerScreen
    data class SignIn(val message: String? = null) : WorkerScreen
    data class Dashboard(val message: String? = null) : WorkerScreen
    data object Assignments : WorkerScreen
    data object ScanEntry : WorkerScreen
    data object Records : WorkerScreen
    data object Settings : WorkerScreen
    data object About : WorkerScreen
    data object Profile : WorkerScreen
    data object ChangePassword : WorkerScreen
    data class Detail(val assignment: Assignment) : WorkerScreen
    data class Camera(
        val assignment: Assignment,
        val mode: DetectionMode = DetectionMode.Damage,
    ) : WorkerScreen
    data class Result(
        val assignment: Assignment,
        val inspectionId: String,
        val photoPath: String?,
        val mode: DetectionMode = DetectionMode.Damage,
    ) : WorkerScreen
    data class Scan(val assignment: Assignment) : WorkerScreen
    data class RecordDetail(val record: ScanRecord) : WorkerScreen
}
