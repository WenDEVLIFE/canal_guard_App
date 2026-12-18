package com.wendev.canalguard.features.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPermissionStateTest {

    @Test
    fun freshDeniedState_isLoadingAndShouldRequestPermission() {
        val state = CameraPermissionState()

        assertFalse(state.hasCameraPermission)
        assertFalse(state.hasRequestedPermission)
        assertFalse(state.permissionDenied)
        assertTrue(state.shouldRequestPermission)
        assertEquals(CameraPermissionStage.Loading, state.stage)
    }

    @Test
    fun initialGrantedState_isCaptureAndDoesNotRequest() {
        val state = CameraPermissionState(hasCameraPermission = true)

        assertTrue(state.hasCameraPermission)
        assertFalse(state.shouldRequestPermission)
        assertEquals(CameraPermissionStage.Capture, state.stage)
    }

    @Test
    fun onRequestStarted_marksRequestedAndStopsFurtherRequests() {
        val state = CameraPermissionState().onRequestStarted()

        assertTrue(state.hasRequestedPermission)
        assertFalse(state.shouldRequestPermission)
        assertFalse(state.permissionDenied)
        assertEquals(CameraPermissionStage.Loading, state.stage)
    }

    @Test
    fun onPermissionResult_grantedShowsCapture_andDeniedShowsPermissionDenied() {
        val requested = CameraPermissionState().onRequestStarted()

        val granted = requested.onPermissionResult(granted = true)
        assertTrue(granted.hasCameraPermission)
        assertFalse(granted.permissionDenied)
        assertTrue(granted.hasRequestedPermission)
        assertEquals(CameraPermissionStage.Capture, granted.stage)

        val denied = requested.onPermissionResult(granted = false)
        assertFalse(denied.hasCameraPermission)
        assertTrue(denied.permissionDenied)
        assertTrue(denied.hasRequestedPermission)
        assertEquals(CameraPermissionStage.PermissionDenied, denied.stage)
    }

    @Test
    fun onRequestLaunchFailedAfterRequestStarted_showsPermissionDenied() {
        val state = CameraPermissionState()
            .onRequestStarted()
            .onRequestLaunchFailed()

        assertFalse(state.hasCameraPermission)
        assertTrue(state.hasRequestedPermission)
        assertTrue(state.permissionDenied)
        assertFalse(state.shouldRequestPermission)
        assertEquals(CameraPermissionStage.PermissionDenied, state.stage)
    }

    @Test
    fun onResumeGrantedAfterDenial_returnsToCapture() {
        val denied = CameraPermissionState()
            .onRequestStarted()
            .onPermissionResult(granted = false)
        assertEquals(CameraPermissionStage.PermissionDenied, denied.stage)

        val resumed = denied.onResume(permissionGranted = true)

        assertTrue(resumed.hasCameraPermission)
        assertFalse(resumed.permissionDenied)
        assertTrue(resumed.hasRequestedPermission)
        assertEquals(CameraPermissionStage.Capture, resumed.stage)
    }

    @Test
    fun onResumeStillNotGrantedBeforeAnyRequest_staysLoadingAndNotDenied() {
        val resumed = CameraPermissionState().onResume(permissionGranted = false)

        assertFalse(resumed.hasCameraPermission)
        assertFalse(resumed.hasRequestedPermission)
        assertFalse(resumed.permissionDenied)
        assertTrue(resumed.shouldRequestPermission)
        assertEquals(CameraPermissionStage.Loading, resumed.stage)
    }

    @Test
    fun onResumeStillNotGrantedAfterRequest_showsPermissionDenied() {
        val resumed = CameraPermissionState()
            .onRequestStarted()
            .onResume(permissionGranted = false)

        assertFalse(resumed.hasCameraPermission)
        assertTrue(resumed.hasRequestedPermission)
        assertTrue(resumed.permissionDenied)
        assertEquals(CameraPermissionStage.PermissionDenied, resumed.stage)
    }

    @Test
    fun stagePrecedence_grantedWinsOverPermissionDeniedFlag() {
        val state = CameraPermissionState(
            hasCameraPermission = true,
            permissionDenied = true,
        )

        assertEquals(CameraPermissionStage.Capture, state.stage)
        assertFalse(state.shouldRequestPermission)
    }
}
