package com.wendev.canalguard.worker

import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.ScanRecord

/** Navigation surface implemented by the app shell ViewModel and called by screen ViewModels. */
interface AppNavigator {
    fun openSignIn(message: String? = null)
    fun openDashboard(message: String? = null)
    fun openHome()
    fun openAssignments()
    fun openScanTab()
    fun openRecords()
    fun openSettings()
    fun openAbout()
    fun openProfile()
    fun openChangePassword()
    fun backToSettings()
    fun openAssignment(assignment: Assignment)
    fun backToAssignments()
    fun startScan(assignment: Assignment)
    fun completeCapture(assignment: Assignment, photoPath: String)
    fun retakeScan(assignment: Assignment)
    fun backToDetail(assignment: Assignment)
    fun openRecord(record: ScanRecord)
    fun backToRecords()
}
