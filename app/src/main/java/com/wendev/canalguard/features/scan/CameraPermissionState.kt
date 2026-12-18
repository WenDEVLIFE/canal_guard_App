package com.wendev.canalguard.features.scan

/** Screen-level stage derived from the camera permission state. */
enum class CameraPermissionStage { Capture, PermissionDenied, Loading }

/**
 * Pure-Kotlin state machine for the CAMERA permission flow on [CameraScreen].
 *
 * The flow requests the permission once on first entry, shows the denied explanation
 * when the request is rejected or fails to launch, and rechecks the granted state when
 * the screen resumes (for example after returning from system settings).
 */
data class CameraPermissionState(
    val hasCameraPermission: Boolean = false,
    val hasRequestedPermission: Boolean = false,
    val permissionDenied: Boolean = false,
) {
    val shouldRequestPermission: Boolean
        get() = !hasCameraPermission && !hasRequestedPermission

    val stage: CameraPermissionStage
        get() = when {
            hasCameraPermission -> CameraPermissionStage.Capture
            permissionDenied -> CameraPermissionStage.PermissionDenied
            else -> CameraPermissionStage.Loading
        }

    fun onRequestStarted(): CameraPermissionState = copy(hasRequestedPermission = true)

    fun onPermissionResult(granted: Boolean): CameraPermissionState =
        copy(hasCameraPermission = granted, permissionDenied = !granted)

    fun onRequestLaunchFailed(): CameraPermissionState = copy(permissionDenied = true)

    fun onResume(permissionGranted: Boolean): CameraPermissionState = copy(
        hasCameraPermission = permissionGranted,
        permissionDenied = when {
            permissionGranted -> false
            hasRequestedPermission -> true
            else -> permissionDenied
        },
    )
}
