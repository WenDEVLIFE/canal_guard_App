package com.wendev.canalguard.repository

import com.google.firebase.Timestamp
import com.wendev.canalguard.features.records.LocalScanRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InspectionPayloadTest {

    private fun damageRecord(
        photoPath: String? = "file:///data/user/0/com.wendev.canalguard/files/photos/inspection-damage.jpg",
    ): LocalScanRecordEntity = LocalScanRecordEntity(
        id = "inspection-damage",
        assignmentId = "assignment-1",
        locationId = "location-1",
        canalId = "canal-1",
        canalName = "Main canal",
        locationName = "Bridge north",
        photoPath = photoPath,
        verdict = "Possible visible structural damage detected.",
        severity = "Moderate",
        status = "POSSIBLE_DAMAGE_DETECTED",
        mode = "Damage",
        detections = 3,
        coverage = 0.125,
        recommendation = "Inspect visible concrete cracks.",
        action = "STRUCTURAL_INSPECTION",
        note = "  Crack on left wall  ",
        feedbackScore = 8,
        feedbackComment = "Useful result",
        schemaVersion = "1",
        modelVersion = "damage_dynamic_int8.tflite",
        appVersion = "1.2.3",
        createdAtMillis = 1_700_000_000_000L,
        syncState = "pending",
        lastError = null,
        detectionBoxes = "0.1,0.2,0.3,0.4",
    )

    private fun wasteRecord(): LocalScanRecordEntity = damageRecord().copy(
        id = "inspection-waste",
        verdict = "Possible waste or vegetation detected.",
        severity = "Severe",
        status = "POSSIBLE_WASTE_DETECTED",
        mode = "Waste",
        detections = 1,
        coverage = 0.4,
        recommendation = "Inspect and assess floating debris accumulation.",
        action = "CLEANING_ASSESSMENT",
        note = "Debris near the outlet",
        feedbackScore = 9,
        feedbackComment = "Clear result",
        modelVersion = "waste_dynamic_int8.tflite",
        createdAtMillis = 1_700_000_100_000L,
    )

    @Test
    fun damageRecord_buildsFullAssessmentAndModePayload() {
        val record = damageRecord()
        val fields = buildInspectionFields(record, "worker-uid")

        assertEquals("worker-uid", fields["worker_id"])
        assertEquals("assignment-1", fields["investigation_id"])
        assertEquals("location-1", fields["location_id"])
        assertEquals(record.createdAtMillis, (fields["captured_at"] as Timestamp).toDate().time)
        assertEquals("Crack on left wall", fields["worker_note"])
        assertEquals("synced", fields["sync_state"])
        assertEquals(true, fields["has_photo"])
        assertEquals("canal-1", fields["canal_id"])
        assertEquals("Main canal", fields["canal_name"])
        assertEquals("Bridge north", fields["location_name"])
        assertEquals("damage", fields["mode"])
        assertEquals("1", fields["schema_version"])
        assertEquals("damage_dynamic_int8.tflite", fields["model_version"])
        assertEquals("1.2.3", fields["app_version"])
        assertEquals(8, fields["feedback_score"])
        assertEquals("Useful result", fields["feedback_comment"])

        val assessment = fields["assessment"] as Map<*, *>
        assertEquals("moderate", assessment["severity"])
        assertEquals("POSSIBLE_DAMAGE_DETECTED", assessment["status"])
        assertEquals("Inspect visible concrete cracks.", assessment["recommendation"])
        assertEquals(3, assessment["detections"])
        assertEquals(0.125, assessment["coverage_ratio"] as Double, 0.0)
    }

    @Test
    fun wasteRecord_buildsFullAssessmentAndModePayload() {
        val record = wasteRecord()
        val fields = buildInspectionFields(record, "worker-uid")

        assertEquals("inspection-waste", record.id)
        assertEquals("waste", fields["mode"])
        assertEquals(true, fields["has_photo"])
        assertEquals(9, fields["feedback_score"])
        assertEquals("Clear result", fields["feedback_comment"])
        assertEquals("waste_dynamic_int8.tflite", fields["model_version"])

        val assessment = fields["assessment"] as Map<*, *>
        assertEquals("severe", assessment["severity"])
        assertEquals("POSSIBLE_WASTE_DETECTED", assessment["status"])
        assertEquals("Inspect and assess floating debris accumulation.", assessment["recommendation"])
        assertEquals(1, assessment["detections"])
        assertEquals(0.4, assessment["coverage_ratio"] as Double, 0.0)
    }

    @Test
    fun photoPath_isNeverIncluded_onlyHasPhotoFlag() {
        val record = damageRecord()
        val fields = buildInspectionFields(record, "worker-uid")

        assertFalse(fields.containsKey("photo_path"))
        assertFalse(fields.containsKey("photoPath"))
        assertFalse(fields.containsKey("photo_uri"))
        assertFalse(fields.containsKey("photo_bytes"))
        assertEquals(1, fields.keys.count { it.contains("photo") })
        assertTrue(fields.keys.contains("has_photo"))
        assertTrue(
            fields.values.filterIsInstance<String>().none { it.contains("file://") },
        )
        assertTrue(
            fields.values.filterIsInstance<String>().none { it.contains(record.photoPath!!) },
        )
        val assessment = fields["assessment"] as Map<*, *>
        assertFalse(assessment.containsKey("boxes"))
        assertTrue(
            assessment.values.filterIsInstance<String>().none { it.contains("file://") },
        )
    }

    @Test
    fun detectionBoxes_areNeverIncludedInPayload() {
        val record = damageRecord()
        val fields = buildInspectionFields(record, "worker-uid")
        val assessment = fields["assessment"] as Map<*, *>

        assertFalse(fields.containsKey("boxes"))
        assertFalse(fields.containsKey("detection_boxes"))
        assertFalse(fields.containsKey("detectionBoxes"))
        assertFalse(assessment.containsKey("boxes"))
        assertFalse(assessment.containsKey("detection_boxes"))
        assertFalse(assessment.containsKey("detectionBoxes"))
        assertTrue(
            fields.values.filterIsInstance<String>().none {
                it == record.detectionBoxes || it.contains(record.detectionBoxes!!)
            },
        )
        assertTrue(
            assessment.values.filterIsInstance<String>().none {
                it == record.detectionBoxes || it.contains(record.detectionBoxes!!)
            },
        )
    }

    @Test
    fun missingPhoto_hasPhotoFalse() {
        val fields = buildInspectionFields(damageRecord(photoPath = null), "worker-uid")
        assertEquals(false, fields["has_photo"])
    }

    @Test
    fun blankOptionalFields_areOmitted() {
        val record = damageRecord(photoPath = null).copy(
            canalId = null,
            canalName = "   ",
            locationName = null,
            severity = null,
            status = null,
            mode = null,
            detections = null,
            coverage = null,
            recommendation = null,
            action = null,
            note = "   ",
            feedbackScore = null,
            feedbackComment = " ",
            schemaVersion = null,
            modelVersion = null,
            appVersion = " ",
        )

        val fields = buildInspectionFields(record, "worker-uid")

        assertNull(fields["worker_note"])
        assertEquals(false, fields["has_photo"])
        assertFalse(fields.containsKey("canal_id"))
        assertFalse(fields.containsKey("canal_name"))
        assertFalse(fields.containsKey("location_name"))
        assertFalse(fields.containsKey("assessment"))
        assertFalse(fields.containsKey("mode"))
        assertFalse(fields.containsKey("schema_version"))
        assertFalse(fields.containsKey("model_version"))
        assertFalse(fields.containsKey("app_version"))
        assertFalse(fields.containsKey("feedback_score"))
        assertFalse(fields.containsKey("feedback_comment"))
    }
}
