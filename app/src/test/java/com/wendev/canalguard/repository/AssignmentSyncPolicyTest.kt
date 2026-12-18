package com.wendev.canalguard.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssignmentSyncPolicyTest {
    @Test
    fun isSyncableTaskStatus_null_isNotSyncable() {
        assertFalse(isSyncableTaskStatus(null))
    }

    @Test
    fun isSyncableTaskStatus_open_isSyncable() {
        assertTrue(isSyncableTaskStatus("open"))
    }

    @Test
    fun isSyncableTaskStatus_inProgress_isSyncable() {
        assertTrue(isSyncableTaskStatus("in_progress"))
    }

    @Test
    fun isSyncableTaskStatus_submitted_isSyncable() {
        assertTrue(isSyncableTaskStatus("submitted"))
    }

    @Test
    fun isSyncableTaskStatus_cancelled_isNotSyncable() {
        assertFalse(isSyncableTaskStatus("cancelled"))
    }

    @Test
    fun isSyncableTaskStatus_done_isNotSyncable() {
        assertFalse(isSyncableTaskStatus("done"))
    }
}
