package com.wendev.canalguard.security

import com.wendev.canalguard.inference.InferenceModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSubjectPolicyTest {

    @Test
    fun faceAndPersonLabels_areBlockedAsFaceOrPerson() {
        val labels = listOf(
            "Face",
            "Human face",
            "Person",
            "People",
            "Child",
            "Man",
            "Woman",
            "Selfie",
        )
        for (label in labels) {
            assertEquals(
                "Expected $label to be blocked as face/person",
                SubjectBlockReason.FaceOrPerson,
                AiSubjectPolicy.classifyLabel(label),
            )
            assertTrue(
                "Expected $label reasons to contain face_or_person",
                AiSubjectPolicy.FACE_OR_PERSON_REASON in AiSubjectPolicy.blockedLabelReasons(listOf(label)),
            )
        }
    }

    @Test
    fun animalLabels_areBlockedAsAnimal() {
        val labels = listOf(
            "Animal",
            "Dog",
            "Cat",
            "Bird",
            "Wildlife",
            "Mammal",
            "Pet",
            "Fish",
            "Insect",
        )
        for (label in labels) {
            assertEquals(
                "Expected $label to be blocked as animal",
                SubjectBlockReason.Animal,
                AiSubjectPolicy.classifyLabel(label),
            )
            assertTrue(
                "Expected $label reasons to contain animal",
                AiSubjectPolicy.ANIMAL_REASON in AiSubjectPolicy.blockedLabelReasons(listOf(label)),
            )
        }
    }

    @Test
    fun neutralLabels_areNotBlocked() {
        val labels = listOf(
            "Crack",
            "Spalling",
            "Waste",
            "Garbage",
            "Vegetation",
            "Floating debris",
            "Water",
            "Canal",
            "Canal wall",
            "Concrete",
            "Structure",
            "Building",
            "Infrastructure",
            "Drainage",
            "Management",
        )
        for (label in labels) {
            assertNull("Expected $label to be neutral", AiSubjectPolicy.classifyLabel(label))
            assertTrue(
                "Expected $label to have no blocked reasons",
                AiSubjectPolicy.blockedLabelReasons(listOf(label)).isEmpty(),
            )
        }
        // Whole-token matching: "man" must not match inside "Management".
        assertFalse("Management".contains(" man"))
    }

    @Test
    fun mixedLabels_returnDistinctReasonsInFirstSeenOrder() {
        assertEquals(
            listOf(AiSubjectPolicy.FACE_OR_PERSON_REASON, AiSubjectPolicy.ANIMAL_REASON),
            AiSubjectPolicy.blockedLabelReasons(
                listOf("Human face", "Dog", "Person", "Cat", "Face"),
            ),
        )
        assertEquals(
            listOf(AiSubjectPolicy.ANIMAL_REASON, AiSubjectPolicy.FACE_OR_PERSON_REASON),
            AiSubjectPolicy.blockedLabelReasons(
                listOf("Cat", "Dog", "Person", "Woman", "Bird"),
            ),
        )
    }

    @Test
    fun damageAllowlist_allowsOnlyDamageLabels() {
        val allowed = listOf(
            "damage_0",
            "damage_1",
            "crack",
            "Concrete Crack",
            "unclassified_damage",
        )
        for (label in allowed) {
            assertTrue(
                "Expected $label to be allowed for Damage",
                AiSubjectPolicy.isAllowedDetectionClass(InferenceModel.Damage, label),
            )
        }
        val rejected = listOf("person", "dog", "damage_2", "floater", "garbage")
        for (label in rejected) {
            assertFalse(
                "Expected $label to be rejected for Damage",
                AiSubjectPolicy.isAllowedDetectionClass(InferenceModel.Damage, label),
            )
        }
    }

    @Test
    fun wasteAllowlist_allowsOnlyWasteLabels() {
        val allowed = listOf(
            "floater",
            "floating_debris",
            "Floating debris",
            "garbage",
            "vegetation",
        )
        for (label in allowed) {
            assertTrue(
                "Expected $label to be allowed for Waste",
                AiSubjectPolicy.isAllowedDetectionClass(InferenceModel.Waste, label),
            )
        }
        val rejected = listOf("person", "animal", "damage_0", "waste_1", "crack")
        for (label in rejected) {
            assertFalse(
                "Expected $label to be rejected for Waste",
                AiSubjectPolicy.isAllowedDetectionClass(InferenceModel.Waste, label),
            )
        }
    }
}
