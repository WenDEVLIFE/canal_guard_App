package com.wendev.canalguard.security

/** Outcome of inspecting a captured photo before any AI assessment runs. */
sealed interface ScanSubjectResult {
    data object Allowed : ScanSubjectResult
    data class Blocked(val reasons: List<String>) : ScanSubjectResult
    data class Unavailable(val reason: String? = null) : ScanSubjectResult
}

/** On-device subject safety guard for captured scan photos. */
interface ScanSubjectGuard {
    /** Inspect a captured photo before assessment; never uploads or stores biometric data. */
    suspend fun inspectPhoto(photoPath: String?): ScanSubjectResult
}
