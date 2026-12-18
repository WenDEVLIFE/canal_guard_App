package com.wendev.canalguard.assessment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ConditionAssessmentTest {

    private val engine = ConditionAssessment()
    private val delta = 1e-9

    private fun detection(className: String, confidence: Double = 0.90) =
        AssessmentDetection(className = className, confidence = confidence)

    private fun expectIllegalArgument(expectedMessage: String, block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException with message: $expectedMessage")
        } catch (error: IllegalArgumentException) {
            assertEquals(expectedMessage, error.message)
        }
    }

    // ============================================================
    // DAMSEGMENT CLASS IDS AND DAMAGE ASSESSMENT
    // ============================================================

    @Test
    fun damage_0_mapsToCrack() {
        val result = engine.assessDamage(listOf(detection("damage_0")))

        assertFalse("damage_0" in result.unrecognizedClasses)
        assertEquals(0, result.unrecognizedDetections)
        assertEquals(1, result.recognizedDetections)
        assertEquals(mapOf("crack" to 1), result.classCounts)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(AssessmentMode.Damage, result.mode)
        assertTrue(result.inspectionRecommended)
        assertFalse(result.cleaningAssessmentRecommended)
        assertEquals(listOf(MaintenanceAction.STRUCTURAL_INSPECTION), result.recommendedActions)
        assertEquals(
            "Inspect visible concrete cracks. Consult a qualified infrastructure maintenance professional.",
            result.recommendation,
        )
        assertEquals("Possible visible structural damage detected.", result.message)

        val combinedText = (result.message + " " + result.recommendation).lowercase()
        assertTrue("crack" in combinedText)
        assertFalse("spalling" in combinedText)
        assertFalse("could not be verified" in combinedText)
    }

    @Test
    fun damage_1_mapsToSpalling() {
        val result = engine.assessDamage(listOf(detection("damage_1")))

        assertFalse("damage_1" in result.unrecognizedClasses)
        assertEquals(0, result.unrecognizedDetections)
        assertEquals(1, result.recognizedDetections)
        assertEquals(mapOf("spalling" to 1), result.classCounts)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(listOf(MaintenanceAction.REPAIR_INSPECTION), result.recommendedActions)
        assertTrue(result.inspectionRecommended)
        assertTrue("spalling" in result.recommendation.lowercase())
        assertEquals(
            "Inspect possible concrete spalling. Consult a qualified infrastructure maintenance professional.",
            result.recommendation,
        )
    }

    @Test
    fun crackAndSpalling_bothRecommendInspection() {
        val result = engine.assessDamage(
            listOf(detection("crack"), detection("damage_1"))
        )

        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(
            listOf(
                MaintenanceAction.STRUCTURAL_INSPECTION,
                MaintenanceAction.REPAIR_INSPECTION,
            ),
            result.recommendedActions,
        )
        assertEquals(mapOf("crack" to 1, "spalling" to 1), result.classCounts)
        assertFalse("unclassified_damage" in result.classCounts)
        assertEquals(
            "Inspect visible concrete cracks. Inspect possible concrete spalling. " +
                "Consult a qualified infrastructure maintenance professional.",
            result.recommendation,
        )
        assertTrue(result.inspectionRecommended)
    }

    @Test
    fun classCounts_preserveFirstSeenOrderAndResolveLabels() {
        val result = engine.assessDamage(
            listOf(detection("damage_1"), detection("damage_0"), detection("damage_0"))
        )

        assertEquals(listOf("spalling", "crack"), result.classCounts.keys.toList())
        assertEquals(listOf(1, 2), result.classCounts.values.toList())
    }

    @Test
    fun detectionCounts_areHonest() {
        val detections = listOf(
            detection("damage_0"),
            detection("crack"),
            detection("banana"),
        )
        val result = engine.assessDamage(detections)

        assertEquals(detections.size, result.totalDetections)
        assertEquals(2, result.recognizedDetections)
        assertEquals(1, result.unrecognizedDetections)
        assertEquals(
            result.totalDetections,
            result.recognizedDetections + result.unrecognizedDetections,
        )
        assertEquals(mapOf("crack" to 2), result.classCounts)
        assertEquals(listOf("banana"), result.unrecognizedClasses)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(
            listOf(
                MaintenanceAction.STRUCTURAL_INSPECTION,
                MaintenanceAction.MANUAL_REVIEW,
            ),
            result.recommendedActions,
        )
        assertEquals(
            "Inspect visible concrete cracks. Review unrecognized or unsupported detections. " +
                "Consult a qualified infrastructure maintenance professional.",
            result.recommendation,
        )
        assertTrue(result.inspectionRecommended)
    }

    @Test
    fun unknownClassOnly_reportsUnrecognizedDetections() {
        val result = engine.assessDamage(listOf(detection("banana")))

        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, result.status)
        assertEquals("Unrecognized detection classes found.", result.message)
        assertEquals(
            "Review the model class mapping and inspect the canal manually.",
            result.recommendation,
        )
        assertEquals(listOf(MaintenanceAction.MANUAL_REVIEW), result.recommendedActions)
        assertEquals(listOf("banana"), result.unrecognizedClasses)
        assertEquals(1, result.totalDetections)
        assertEquals(0, result.recognizedDetections)
        assertEquals(1, result.unrecognizedDetections)
        assertTrue(result.classCounts.isEmpty())
        assertTrue(result.inspectionRecommended)
        assertFalse(result.cleaningAssessmentRecommended)
        assertNull(result.confidenceStatistics.mean)
        assertNull(result.confidenceStatistics.min)
        assertNull(result.confidenceStatistics.max)
        assertEquals(ConditionAssessment.ASSESSMENT_VERSION, result.assessmentVersion)
        assertEquals("1.0.0", result.assessmentVersion)
        assertEquals(ConditionAssessment.DEFAULT_CONFIDENCE_THRESHOLD, result.confidenceThreshold, delta)
        assertEquals(ConditionAssessment.DISCLAIMER, result.disclaimer)
        assertTrue(result.timestamp.isNotBlank())
    }

    @Test
    fun noDamage_reportsNoDamageDetected() {
        val result = engine.assessDamage(emptyList())

        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, result.status)
        assertEquals(
            "No recognized target defects were detected above the confidence threshold.",
            result.message,
        )
        assertEquals(
            "Continue routine visual monitoring. Undetected or hidden conditions cannot be ruled out.",
            result.recommendation,
        )
        assertEquals(listOf(MaintenanceAction.ROUTINE_MONITORING), result.recommendedActions)
        assertEquals(0, result.totalDetections)
        assertEquals(0, result.recognizedDetections)
        assertEquals(0, result.unrecognizedDetections)
        assertTrue(result.classCounts.isEmpty())
        assertTrue(result.unrecognizedClasses.isEmpty())
        assertFalse(result.inspectionRecommended)
        assertFalse(result.cleaningAssessmentRecommended)
        assertNull(result.confidenceStatistics.mean)
        assertNull(result.confidenceStatistics.min)
        assertNull(result.confidenceStatistics.max)
        assertEquals(
            "This assessment is based on visible AI detections only. " +
                "It does not certify structural safety or determine " +
                "the actual severity of damage or drainage obstruction.",
            result.disclaimer,
        )
    }

    @Test
    fun noWaste_reportsNoWasteDetected() {
        val result = engine.assessWaste(emptyList())

        assertEquals(AssessmentStatus.NO_WASTE_DETECTED, result.status)
        assertEquals(AssessmentMode.Waste, result.mode)
        assertEquals(
            "No recognized target defects were detected above the confidence threshold.",
            result.message,
        )
        assertEquals(
            "Continue routine visual monitoring. Undetected or hidden conditions cannot be ruled out.",
            result.recommendation,
        )
        assertEquals(listOf(MaintenanceAction.ROUTINE_MONITORING), result.recommendedActions)
        assertEquals(0, result.totalDetections)
        assertFalse(result.cleaningAssessmentRecommended)
        assertFalse(result.inspectionRecommended)
    }

    @Test
    fun lowConfidenceDetections_areFiltered() {
        val damageResult = engine.assessDamage(listOf(detection("crack", 0.10)))
        assertEquals(0, damageResult.totalDetections)
        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, damageResult.status)

        val wasteResult = engine.assessWaste(listOf(detection("garbage", 0.10)))
        assertEquals(0, wasteResult.totalDetections)
        assertEquals(AssessmentStatus.NO_WASTE_DETECTED, wasteResult.status)
    }

    @Test
    fun confidenceAtThreshold_isIncluded() {
        val damageResult = engine.assessDamage(
            listOf(detection("crack", ConditionAssessment.DEFAULT_CONFIDENCE_THRESHOLD))
        )
        assertEquals(1, damageResult.totalDetections)
        assertEquals(1, damageResult.recognizedDetections)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, damageResult.status)

        val wasteResult = engine.assessWaste(
            listOf(detection("garbage", ConditionAssessment.DEFAULT_CONFIDENCE_THRESHOLD))
        )
        assertEquals(1, wasteResult.totalDetections)
        assertEquals(1, wasteResult.recognizedDetections)
        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, wasteResult.status)
    }

    @Test
    fun invalidConfidence_isRejected() {
        val message = "Detection confidence must be a finite value between 0 and 1."
        for (confidence in listOf(-0.5, 1.5, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            expectIllegalArgument(message) {
                engine.assessDamage(listOf(detection("crack", confidence)))
            }
        }
    }

    @Test
    fun blankClassName_isRejected() {
        val message = "Detection class name cannot be empty."
        expectIllegalArgument(message) {
            engine.assessDamage(listOf(detection("", 0.90)))
        }
        expectIllegalArgument(message) {
            engine.assessDamage(listOf(detection("   ", 0.90)))
        }
        expectIllegalArgument(message) {
            engine.assessWaste(listOf(detection("\t", 0.90)))
        }
    }

    @Test
    fun insufficientVisibility_returnsRescanForBothModes() {
        val damageResult = engine.assessDamage(emptyList(), visibilityAdequate = false)
        assertEquals(AssessmentStatus.INSUFFICIENT_VISIBILITY, damageResult.status)
        assertEquals(
            "The available visual information is insufficient for assessment.",
            damageResult.message,
        )
        assertEquals(
            "Rescan the visible canal surfaces from a safe position when conditions improve.",
            damageResult.recommendation,
        )
        assertEquals(listOf(MaintenanceAction.RESCAN_REQUIRED), damageResult.recommendedActions)
        assertEquals(0, damageResult.totalDetections)
        assertTrue(damageResult.classCounts.isEmpty())
        assertFalse(damageResult.inspectionRecommended)
        assertFalse(damageResult.cleaningAssessmentRecommended)

        val wasteResult = engine.assessWaste(
            listOf(detection("garbage")),
            visibilityAdequate = false,
        )
        assertEquals(AssessmentStatus.INSUFFICIENT_VISIBILITY, wasteResult.status)
        assertEquals(
            "The available visual information is insufficient for assessment.",
            wasteResult.message,
        )
        assertEquals(
            "Rescan the visible canal surfaces from a safe position when conditions improve.",
            wasteResult.recommendation,
        )
        assertEquals(listOf(MaintenanceAction.RESCAN_REQUIRED), wasteResult.recommendedActions)
        assertEquals(0, wasteResult.totalDetections)
    }

    @Test
    fun normalizeLabel_variants() {
        assertEquals("concrete_crack", engine.normalizeLabel("Concrete Crack"))
        assertEquals("concrete_crack", engine.normalizeLabel("  Concrete-Crack  "))
        assertEquals("floater", engine.normalizeLabel("FLOATER"))
    }

    // ============================================================
    // UNCLASSIFIED DAMAGE AND CONFIDENCE STATS
    // ============================================================

    @Test
    fun unclassifiedDamageOnly_routesToUnverified() {
        val result = engine.assessDamage(listOf(detection("unclassified_damage")))

        assertEquals(AssessmentStatus.DAMAGE_TYPE_UNVERIFIED, result.status)
        assertEquals(
            "Damage was detected, but the damage type could not be verified.",
            result.message,
        )
        assertEquals(mapOf("unclassified_damage" to 1), result.classCounts)
        assertEquals(listOf(MaintenanceAction.MANUAL_REVIEW), result.recommendedActions)
        assertTrue(result.inspectionRecommended)
        assertFalse(result.cleaningAssessmentRecommended)
        assertEquals(
            "Damage was detected, but the damage type could not be verified. " +
                "A human should confirm which damage class is present. " +
                "Consult a qualified infrastructure maintenance professional.",
            result.recommendation,
        )

        val combinedText = (result.message + " " + result.recommendation).lowercase()
        assertTrue("type" in combinedText)
        assertTrue("verif" in combinedText)
        // The unverified path must not assert a specific damage type.
        assertFalse("crack" in combinedText)
        assertFalse("spalling" in combinedText)
        assertTrue(result.unrecognizedClasses.isEmpty())
        assertEquals(1, result.recognizedDetections)
        assertEquals(0, result.unrecognizedDetections)
    }

    @Test
    fun unclassifiedDamageMixedWithKnownType_keepsPossibleDamage() {
        val result = engine.assessDamage(
            listOf(detection("crack"), detection("unclassified_damage"))
        )

        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(mapOf("crack" to 1, "unclassified_damage" to 1), result.classCounts)
        assertEquals(listOf(MaintenanceAction.STRUCTURAL_INSPECTION), result.recommendedActions)
        assertEquals(
            "Inspect visible concrete cracks. " +
                "Consult a qualified infrastructure maintenance professional.",
            result.recommendation,
        )
        assertTrue(result.inspectionRecommended)
    }

    @Test
    fun unclassifiedDamageMixedWithSpalling_keepsPossibleDamage() {
        val result = engine.assessDamage(
            listOf(detection("spalling"), detection("unclassified_damage"))
        )

        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(listOf(MaintenanceAction.REPAIR_INSPECTION), result.recommendedActions)
    }

    @Test
    fun confidenceStatistics_summarizeRecognizedDetections() {
        val result = engine.assessDamage(
            listOf(
                detection("crack", 0.60),
                detection("crack", 0.90),
                detection("spalling", 0.75),
                detection("banana", 0.30),
            )
        )

        assertEquals(4, result.totalDetections)
        assertEquals(3, result.recognizedDetections)
        assertEquals(1, result.unrecognizedDetections)
        val stats = result.confidenceStatistics
        assertNotNull(stats.mean)
        assertNotNull(stats.min)
        assertNotNull(stats.max)
        assertEquals(0.75, stats.mean!!, delta)
        assertEquals(0.60, stats.min!!, delta)
        assertEquals(0.90, stats.max!!, delta)
    }

    @Test
    fun unrecognizedClasses_areSortedUnique() {
        val result = engine.assessDamage(
            listOf(detection("banana"), detection("apple"), detection("banana", 0.80))
        )

        assertEquals(listOf("apple", "banana"), result.unrecognizedClasses)
        assertEquals(3, result.unrecognizedDetections)
        assertEquals(3, result.totalDetections)
        assertEquals(0, result.recognizedDetections)
        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, result.status)

        val classification = engine.classifyDetections(
            listOf(detection("Banana"), detection("banana")),
            AssessmentMode.Damage,
        )
        assertTrue(classification.recognized.isEmpty())
        assertEquals(listOf("banana", "banana"), classification.unrecognized)
    }

    @Test
    fun classifyDetections_rejectsCombinedMode() {
        expectIllegalArgument("Unsupported assessment mode: combined") {
            engine.classifyDetections(emptyList(), AssessmentMode.Combined)
        }
    }

    // ============================================================
    // WASTE AND VEGETATION ASSESSMENT
    // ============================================================

    @Test
    fun wasteLabelSynonyms_mapToCanonicalCategories() {
        val expectations = listOf(
            "garbage" to "garbage",
            "trash" to "garbage",
            "waste" to "garbage",
            "floating_waste" to "garbage",
            "floating_garbage" to "garbage",
            "vegetation" to "vegetation",
            "aquatic_vegetation" to "vegetation",
            "floater" to "floating_debris",
            "floating_debris" to "floating_debris",
        )
        for ((synonym, canonical) in expectations) {
            val classification = engine.classifyDetections(
                listOf(detection(synonym)),
                AssessmentMode.Waste,
            )
            assertEquals(1, classification.recognized.size)
            assertEquals(canonical, classification.recognized.single().normalizedClass)
            assertTrue(classification.unrecognized.isEmpty())
        }
    }

    @Test
    fun garbageOnly_recommendsCleaningAssessment() {
        val result = engine.assessWaste(listOf(detection("garbage")))

        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, result.status)
        assertEquals(AssessmentMode.Waste, result.mode)
        assertEquals("Possible waste or vegetation detected.", result.message)
        assertEquals(mapOf("garbage" to 1), result.classCounts)
        assertEquals(listOf(MaintenanceAction.CLEANING_ASSESSMENT), result.recommendedActions)
        assertEquals("Inspect and assess visible waste accumulation.", result.recommendation)
        assertTrue(result.cleaningAssessmentRecommended)
        assertFalse(result.inspectionRecommended)
        assertEquals(1, result.totalDetections)
    }

    @Test
    fun vegetationOnly_recommendsVegetationClearing() {
        val result = engine.assessWaste(listOf(detection("vegetation", 0.88)))

        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, result.status)
        assertEquals(mapOf("vegetation" to 1), result.classCounts)
        assertEquals(listOf(MaintenanceAction.VEGETATION_CLEARING), result.recommendedActions)
        assertEquals("Assess whether vegetation obstructs water flow.", result.recommendation)
        assertTrue(result.cleaningAssessmentRecommended)
        assertFalse(result.inspectionRecommended)
    }

    @Test
    fun floaterOnly_mapsToFloatingDebrisWithoutClaimingGarbage() {
        val result = engine.assess(
            mode = AssessmentMode.Waste,
            detections = listOf(detection("floater")),
        )

        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, result.status)
        assertEquals(mapOf("floating_debris" to 1), result.classCounts)
        assertTrue(result.unrecognizedClasses.isEmpty())
        assertEquals(listOf(MaintenanceAction.CLEANING_ASSESSMENT), result.recommendedActions)
        assertTrue(result.cleaningAssessmentRecommended)
        assertFalse(result.inspectionRecommended)
        assertEquals("Inspect and assess floating debris accumulation.", result.recommendation)

        val recommendation = result.recommendation.lowercase()
        assertTrue("floating debris" in recommendation)
        assertFalse("garbage" in recommendation)
    }

    @Test
    fun floaterAndGarbage_doNotDuplicateCleaningAction() {
        val result = engine.assess(
            mode = AssessmentMode.Waste,
            detections = listOf(detection("garbage"), detection("floater")),
        )

        assertEquals(
            1,
            result.recommendedActions.count { it == MaintenanceAction.CLEANING_ASSESSMENT },
        )
        assertEquals(listOf(MaintenanceAction.CLEANING_ASSESSMENT), result.recommendedActions)
        assertEquals(
            "Inspect and assess visible waste accumulation. " +
                "Inspect and assess floating debris accumulation.",
            result.recommendation,
        )
        assertEquals(mapOf("garbage" to 1, "floating_debris" to 1), result.classCounts)
    }

    @Test
    fun floaterAndVegetation_keepBothActions() {
        val result = engine.assess(
            mode = AssessmentMode.Waste,
            detections = listOf(detection("floater"), detection("vegetation")),
        )

        assertEquals(
            listOf(
                MaintenanceAction.CLEANING_ASSESSMENT,
                MaintenanceAction.VEGETATION_CLEARING,
            ),
            result.recommendedActions,
        )
        assertEquals(
            "Inspect and assess floating debris accumulation. " +
                "Assess whether vegetation obstructs water flow.",
            result.recommendation,
        )
        assertTrue(result.cleaningAssessmentRecommended)
    }

    @Test
    fun unknownWasteClass_isUnrecognized() {
        val result = engine.assess(
            mode = AssessmentMode.Waste,
            detections = listOf(detection("banana")),
        )

        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, result.status)
        assertEquals(listOf("banana"), result.unrecognizedClasses)
        assertEquals(listOf(MaintenanceAction.MANUAL_REVIEW), result.recommendedActions)
        assertTrue(result.inspectionRecommended)
        assertFalse(result.cleaningAssessmentRecommended)
    }

    @Test
    fun wasteWithUnrecognized_keepsPossibleWasteAndAddsManualReview() {
        val result = engine.assessWaste(
            listOf(detection("garbage", 0.90), detection("banana", 0.80))
        )

        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, result.status)
        assertEquals(
            listOf(
                MaintenanceAction.CLEANING_ASSESSMENT,
                MaintenanceAction.MANUAL_REVIEW,
            ),
            result.recommendedActions,
        )
        assertEquals(
            "Inspect and assess visible waste accumulation. " +
                "Review unrecognized or unsupported detections.",
            result.recommendation,
        )
        assertEquals(2, result.totalDetections)
        assertEquals(1, result.recognizedDetections)
        assertEquals(1, result.unrecognizedDetections)
        assertEquals(mapOf("garbage" to 1), result.classCounts)
        assertEquals(listOf("banana"), result.unrecognizedClasses)
        assertTrue(result.inspectionRecommended)
        assertTrue(result.cleaningAssessmentRecommended)
    }

    // ============================================================
    // ASSESS: SEVERITY ATTACHMENT AND MODE VALIDATION
    // ============================================================

    @Test
    fun assess_attachesSeverityFromCoverage() {
        val result = engine.assess(
            mode = AssessmentMode.Damage,
            detections = listOf(detection("damage_0")),
            coverageRatio = 0.05,
        )

        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
        assertEquals(1, result.totalDetections)
        assertEquals(listOf(MaintenanceAction.STRUCTURAL_INSPECTION), result.recommendedActions)
        assertEquals("minor", result.severity)

        val detail = result.severityDetail
        assertNotNull(detail)
        detail!!
        assertEquals("minor", detail.severity)
        assertNull(detail.reason)
        assertEquals(0.05, detail.coverageRatio, delta)
        assertEquals(0.0, detail.lowerBound, delta)
        assertEquals(0.12, detail.upperBound, delta)
        assertEquals(0.07, detail.margin, delta)
    }

    @Test
    fun assess_coverageBoundaryIsInconclusive() {
        val result = engine.assess(
            mode = AssessmentMode.Damage,
            detections = listOf(detection("damage_0")),
            coverageRatio = 0.15,
        )

        assertEquals("inconclusive", result.severity)
        val detail = result.severityDetail
        assertNotNull(detail)
        assertEquals("inconclusive", detail!!.severity)
        assertEquals(0.08, detail.lowerBound, delta)
        assertEquals(0.22, detail.upperBound, delta)
    }

    @Test
    fun assess_noDetections_meansNoSeverityEvenWithCoverage() {
        val result = engine.assess(
            mode = AssessmentMode.Waste,
            detections = emptyList(),
            coverageRatio = 0.5,
        )

        assertEquals(0, result.totalDetections)
        assertEquals(AssessmentStatus.NO_WASTE_DETECTED, result.status)
        assertNull(result.severity)
        assertNull(result.severityDetail)
    }

    @Test
    fun assess_zeroCoverageOnResolvedDetection_hasNoSeverity() {
        val result = engine.assess(
            mode = AssessmentMode.Damage,
            detections = listOf(detection("damage_0")),
            coverageRatio = 0.0,
        )

        assertEquals(1, result.totalDetections)
        assertNull(result.severity)
        val detail = result.severityDetail
        assertNotNull(detail)
        assertNull(detail!!.severity)
        assertEquals("no_coverage", detail.reason)
        assertEquals(0.0, detail.coverageRatio, delta)
        assertEquals(0.0, detail.lowerBound, delta)
        assertEquals(0.07, detail.upperBound, delta)
        assertEquals(0.07, detail.margin, delta)
    }

    @Test
    fun assess_invalidCoverage_isIgnored() {
        for (coverage in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY, 1.5)) {
            val result = engine.assess(
                mode = AssessmentMode.Damage,
                detections = listOf(detection("damage_0")),
                coverageRatio = coverage,
            )

            assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.status)
            assertEquals(1, result.totalDetections)
            assertNull("coverage=$coverage", result.severity)
            assertNull("coverage=$coverage", result.severityDetail)
        }
    }

    @Test
    fun assess_unsupportedCombinedModeThrows() {
        expectIllegalArgument("Unsupported assessment mode: combined") {
            engine.assess(mode = AssessmentMode.Combined, detections = emptyList())
        }
    }

    @Test
    fun constructor_rejectsInvalidThreshold() {
        for (threshold in listOf(-0.1, 1.1, Double.NaN)) {
            expectIllegalArgument("Confidence threshold must be between 0 and 1.") {
                ConditionAssessment(confidenceThreshold = threshold)
            }
        }
        assertEquals(0.0, ConditionAssessment(confidenceThreshold = 0.0).confidenceThreshold, delta)
        assertEquals(1.0, ConditionAssessment(confidenceThreshold = 1.0).confidenceThreshold, delta)
    }

    @Test
    fun customThresholdAndLabels_areApplied() {
        val custom = ConditionAssessment(
            confidenceThreshold = 0.5,
            damageLabels = mapOf("pothole" to "crack"),
        )

        val belowThreshold = custom.assessDamage(listOf(detection("pothole", 0.4)))
        assertEquals(0, belowThreshold.totalDetections)
        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, belowThreshold.status)

        val atThreshold = custom.assessDamage(listOf(detection("pothole", 0.5)))
        assertEquals(1, atThreshold.totalDetections)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, atThreshold.status)
        assertEquals(mapOf("crack" to 1), atThreshold.classCounts)
        assertEquals(0.5, atThreshold.confidenceThreshold, delta)

        val defaultLabel = custom.assessDamage(listOf(detection("damage_0", 0.9)))
        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, defaultLabel.status)
        assertEquals(listOf("damage_0"), defaultLabel.unrecognizedClasses)
    }

    // ============================================================
    // COMBINED ASSESSMENT
    // ============================================================

    @Test
    fun combine_damageAndWaste_reportsMultipleConcerns() {
        val damageResult = engine.assessDamage(listOf(detection("crack")))
        val wasteResult = engine.assessWaste(listOf(detection("garbage")))

        val combined = engine.combineAssessments(
            damageResult = damageResult,
            wasteResult = wasteResult,
        )

        assertEquals(ConditionAssessment.ASSESSMENT_VERSION, combined.assessmentVersion)
        assertEquals("1.0.0", combined.assessmentVersion)
        assertEquals(AssessmentMode.Combined, combined.mode)
        assertEquals(AssessmentStatus.MULTIPLE_MAINTENANCE_CONCERNS, combined.status)
        assertEquals(
            listOf(AssessmentMode.Damage, AssessmentMode.Waste),
            combined.completedModes,
        )
        assertTrue(combined.incompleteModes.isEmpty())
        assertTrue(combined.allScansCompleted)
        assertFalse(combined.requiresRescan)
        assertFalse(combined.requiresManualReview)
        assertTrue(combined.damageDetected)
        assertTrue(combined.wasteDetected)
        assertEquals(
            listOf(
                MaintenanceAction.STRUCTURAL_INSPECTION,
                MaintenanceAction.CLEANING_ASSESSMENT,
            ),
            combined.recommendedActions,
        )
        assertEquals(
            damageResult.recommendation + " " + wasteResult.recommendation,
            combined.recommendation,
        )
        assertSame(damageResult, combined.damageAssessment)
        assertSame(wasteResult, combined.wasteAssessment)
        assertEquals(ConditionAssessment.DISCLAIMER, combined.disclaimer)
        assertTrue(combined.timestamp.isNotBlank())
    }

    @Test
    fun combine_damageOnly_reportsPossibleDamageAndPendingWaste() {
        val damageResult = engine.assessDamage(listOf(detection("crack")))

        val combined = engine.combineAssessments(damageResult = damageResult, wasteResult = null)

        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, combined.status)
        assertEquals(listOf(AssessmentMode.Damage), combined.completedModes)
        assertEquals(listOf(AssessmentMode.Waste), combined.incompleteModes)
        assertFalse(combined.allScansCompleted)
        assertTrue(combined.damageDetected)
        assertFalse(combined.wasteDetected)
        assertFalse(combined.requiresRescan)
        assertFalse(combined.requiresManualReview)
        assertEquals(listOf(MaintenanceAction.STRUCTURAL_INSPECTION), combined.recommendedActions)
        assertEquals(
            damageResult.recommendation + " Pending scanning modes: waste.",
            combined.recommendation,
        )
        assertSame(damageResult, combined.damageAssessment)
        assertNull(combined.wasteAssessment)
    }

    @Test
    fun combine_wasteOnly_reportsPossibleWasteAndPendingDamage() {
        val wasteResult = engine.assessWaste(listOf(detection("garbage")))

        val combined = engine.combineAssessments(damageResult = null, wasteResult = wasteResult)

        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, combined.status)
        assertEquals(listOf(AssessmentMode.Waste), combined.completedModes)
        assertEquals(listOf(AssessmentMode.Damage), combined.incompleteModes)
        assertFalse(combined.allScansCompleted)
        assertFalse(combined.damageDetected)
        assertTrue(combined.wasteDetected)
        assertEquals(listOf(MaintenanceAction.CLEANING_ASSESSMENT), combined.recommendedActions)
        assertEquals(
            wasteResult.recommendation + " Pending scanning modes: damage.",
            combined.recommendation,
        )
        assertNull(combined.damageAssessment)
        assertSame(wasteResult, combined.wasteAssessment)
    }

    @Test
    fun combine_unverifiedDamage_isStillDamageNotUnrecognized() {
        val damageResult = engine.assessDamage(listOf(detection("unclassified_damage")))

        val combined = engine.combineAssessments(damageResult = damageResult, wasteResult = null)

        assertEquals(AssessmentStatus.DAMAGE_TYPE_UNVERIFIED, combined.status)
        assertTrue(combined.damageDetected)
        assertFalse(combined.wasteDetected)
        assertTrue(combined.requiresManualReview)
        assertFalse(combined.requiresRescan)
        assertEquals(listOf(MaintenanceAction.MANUAL_REVIEW), combined.recommendedActions)
        assertEquals(listOf(AssessmentMode.Damage), combined.completedModes)
        assertEquals(listOf(AssessmentMode.Waste), combined.incompleteModes)
        assertEquals(
            damageResult.recommendation + " Pending scanning modes: waste.",
            combined.recommendation,
        )
    }

    @Test
    fun combine_verifiedDamageWinsOverUnverified() {
        val damageResult = engine.assessDamage(
            listOf(detection("crack"), detection("unclassified_damage"))
        )

        val combined = engine.combineAssessments(damageResult = damageResult, wasteResult = null)

        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, combined.status)
        assertTrue(combined.damageDetected)
        assertFalse(combined.requiresManualReview)
        assertEquals(listOf(MaintenanceAction.STRUCTURAL_INSPECTION), combined.recommendedActions)
    }

    @Test
    fun combine_unrecognizedOnly_staysUnrecognized() {
        val damageResult = engine.assessDamage(listOf(detection("banana")))

        val combined = engine.combineAssessments(damageResult = damageResult, wasteResult = null)

        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, combined.status)
        assertFalse(combined.damageDetected)
        assertFalse(combined.wasteDetected)
        assertTrue(combined.requiresManualReview)
        assertEquals(listOf(MaintenanceAction.MANUAL_REVIEW), combined.recommendedActions)
        assertEquals(listOf(AssessmentMode.Waste), combined.incompleteModes)
        assertEquals(
            damageResult.recommendation + " Pending scanning modes: waste.",
            combined.recommendation,
        )
    }

    @Test
    fun combine_emptyInputs_reportsNotAssessedWithPendingModes() {
        val combined = engine.combineAssessments()

        assertEquals(AssessmentStatus.NOT_ASSESSED, combined.status)
        assertTrue(combined.completedModes.isEmpty())
        assertEquals(
            listOf(AssessmentMode.Damage, AssessmentMode.Waste),
            combined.incompleteModes,
        )
        assertFalse(combined.allScansCompleted)
        assertFalse(combined.requiresRescan)
        assertFalse(combined.requiresManualReview)
        assertFalse(combined.damageDetected)
        assertFalse(combined.wasteDetected)
        assertTrue(combined.recommendedActions.isEmpty())
        // Python appends the pending-modes sentence before joining, so the joined
        // recommendation is non-empty and the "Perform an inspection first." fallback
        // (preserved as ifEmpty) is not selected.
        assertEquals(
            "Pending scanning modes: damage, waste.",
            combined.recommendation,
        )
        assertNull(combined.damageAssessment)
        assertNull(combined.wasteAssessment)
        assertEquals(AssessmentMode.Combined, combined.mode)
        assertEquals(ConditionAssessment.DISCLAIMER, combined.disclaimer)
    }

    @Test
    fun combine_bothCompleteNoFindings_reportsNoTargetDefects() {
        val damageResult = engine.assessDamage(emptyList())
        val wasteResult = engine.assessWaste(emptyList())

        val combined = engine.combineAssessments(
            damageResult = damageResult,
            wasteResult = wasteResult,
        )

        assertEquals(AssessmentStatus.NO_TARGET_DEFECTS_DETECTED, combined.status)
        assertTrue(combined.allScansCompleted)
        assertEquals(
            listOf(AssessmentMode.Damage, AssessmentMode.Waste),
            combined.completedModes,
        )
        assertTrue(combined.incompleteModes.isEmpty())
        assertFalse(combined.damageDetected)
        assertFalse(combined.wasteDetected)
        assertFalse(combined.requiresRescan)
        assertFalse(combined.requiresManualReview)
        assertEquals(listOf(MaintenanceAction.ROUTINE_MONITORING), combined.recommendedActions)
        assertEquals(
            damageResult.recommendation + " " + wasteResult.recommendation,
            combined.recommendation,
        )
    }

    @Test
    fun combine_removesRoutineMonitoringWhenOtherActionsExist() {
        val noDamage = engine.assessDamage(emptyList())
        val wasteDetected = engine.assessWaste(listOf(detection("garbage")))

        val combined = engine.combineAssessments(
            damageResult = noDamage,
            wasteResult = wasteDetected,
        )

        assertEquals(listOf(MaintenanceAction.CLEANING_ASSESSMENT), combined.recommendedActions)
        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, combined.status)
        assertEquals(
            noDamage.recommendation + " " + wasteDetected.recommendation,
            combined.recommendation,
        )

        val damageDetected = engine.assessDamage(listOf(detection("crack")))
        val noWaste = engine.assessWaste(emptyList())
        val combinedReverse = engine.combineAssessments(
            damageResult = damageDetected,
            wasteResult = noWaste,
        )

        assertEquals(
            listOf(MaintenanceAction.STRUCTURAL_INSPECTION),
            combinedReverse.recommendedActions,
        )
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, combinedReverse.status)
        assertEquals(
            damageDetected.recommendation + " " + noWaste.recommendation,
            combinedReverse.recommendation,
        )
    }

    @Test
    fun combine_requiresRescan_takesPrecedenceOverIncomplete() {
        val damageResult = engine.assessDamage(emptyList(), visibilityAdequate = false)

        val combined = engine.combineAssessments(damageResult = damageResult, wasteResult = null)

        assertEquals(AssessmentStatus.INSUFFICIENT_VISIBILITY, combined.status)
        assertTrue(combined.requiresRescan)
        assertFalse(combined.requiresManualReview)
        assertFalse(combined.damageDetected)
        assertFalse(combined.wasteDetected)
        assertEquals(listOf(MaintenanceAction.RESCAN_REQUIRED), combined.recommendedActions)
        assertEquals(listOf(AssessmentMode.Damage), combined.completedModes)
        assertEquals(listOf(AssessmentMode.Waste), combined.incompleteModes)
        assertEquals(
            damageResult.recommendation + " Pending scanning modes: waste.",
            combined.recommendation,
        )
    }

    @Test
    fun combine_unverifiedDamageWithWaste_isMultipleConcerns() {
        val damageResult = engine.assessDamage(listOf(detection("unclassified_damage")))
        val wasteResult = engine.assessWaste(listOf(detection("garbage")))

        val combined = engine.combineAssessments(
            damageResult = damageResult,
            wasteResult = wasteResult,
        )

        assertEquals(AssessmentStatus.MULTIPLE_MAINTENANCE_CONCERNS, combined.status)
        assertTrue(combined.damageDetected)
        assertTrue(combined.wasteDetected)
        assertTrue(combined.requiresManualReview)
        assertEquals(
            listOf(MaintenanceAction.MANUAL_REVIEW, MaintenanceAction.CLEANING_ASSESSMENT),
            combined.recommendedActions,
        )
        assertTrue(combined.allScansCompleted)
    }

    @Test
    fun combine_invalidNestedResultModeThrows() {
        val damageResult = engine.assessDamage(listOf(detection("crack")))
        val wasteResult = engine.assessWaste(listOf(detection("garbage")))

        expectIllegalArgument("Invalid assessment for damage mode.") {
            engine.combineAssessments(damageResult = wasteResult, wasteResult = null)
        }
        expectIllegalArgument("Invalid assessment for waste mode.") {
            engine.combineAssessments(damageResult = null, wasteResult = damageResult)
        }
        expectIllegalArgument("Invalid assessment for damage mode.") {
            engine.combineAssessments(damageResult = wasteResult, wasteResult = damageResult)
        }
    }
}
