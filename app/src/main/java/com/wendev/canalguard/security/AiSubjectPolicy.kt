package com.wendev.canalguard.security

import com.wendev.canalguard.assessment.ConditionAssessment
import com.wendev.canalguard.inference.InferenceModel

/** Reasons a photo or detection is rejected as a non-target subject. */
enum class SubjectBlockReason(val value: String) {
    FaceOrPerson("face_or_person"),
    Animal("animal"),
}

/**
 * Pure-Kotlin subject safety policy for CanalGuard AI.
 *
 * The app only assesses canal structures, waste, and canal surfaces. Faces, people,
 * and animals are never assessed or saved. This object holds the deterministic label
 * rules and the detection-class allowlist; it has no Android dependencies so it can be
 * unit-tested on the JVM.
 */
object AiSubjectPolicy {
    const val FACE_OR_PERSON_REASON = "face_or_person"
    const val ANIMAL_REASON = "animal"

    private val FACE_OR_PERSON_TOKENS: Set<String> = setOf(
        "face",
        "faces",
        "person",
        "persons",
        "people",
        "human",
        "humans",
        "child",
        "children",
        "man",
        "woman",
        "boy",
        "girl",
        "baby",
        "kid",
        "adult",
        "body",
        "skin",
        "selfie",
    )

    private val ANIMAL_TOKENS: Set<String> = setOf(
        "animal",
        "animals",
        "wildlife",
        "mammal",
        "mammals",
        "pet",
        "pets",
        "dog",
        "dogs",
        "puppy",
        "cat",
        "cats",
        "kitten",
        "bird",
        "birds",
        "fish",
        "insect",
        "insects",
        "spider",
        "snake",
        "lizard",
        "frog",
        "turtle",
        "horse",
        "cow",
        "cattle",
        "sheep",
        "goat",
        "chicken",
        "pig",
        "duck",
        "rabbit",
        "bear",
        "lion",
        "tiger",
        "elephant",
        "monkey",
        "deer",
        "giraffe",
        "zebra",
        "rodent",
        "mouse",
        "rat",
        "reptile",
        "amphibian",
        "carnivore",
        "herbivore",
        "canine",
        "feline",
    )

    private val TOKEN_SPLIT = Regex("[^\\p{L}]+")

    /**
     * Returns face/person or animal reason based on whole-word label tokens, or null
     * when neutral.
     */
    fun classifyLabel(label: String): SubjectBlockReason? {
        val tokens = tokensOf(label)
        if (tokens.isEmpty()) return null

        // "Body of water" is a neutral scene label for canal surfaces, not a person.
        val isWaterPhrase = tokens.size == 3 &&
            tokens[0] == "body" &&
            tokens[1] == "of" &&
            tokens[2] == "water"
        if (isWaterPhrase) return null

        if (tokens.any { it in FACE_OR_PERSON_TOKENS }) return SubjectBlockReason.FaceOrPerson
        if (tokens.any { it in ANIMAL_TOKENS }) return SubjectBlockReason.Animal
        return null
    }

    /** Distinct reasons for any blocked labels (preserve first-seen deterministic order). */
    fun blockedLabelReasons(labels: List<String>): List<String> {
        val reasons = LinkedHashSet<String>()
        for (label in labels) {
            classifyLabel(label)?.let { reasons.add(it.value) }
        }
        return reasons.toList()
    }

    /**
     * True when [label] normalizes to a [ConditionAssessment] raw/canonical label for
     * [model] (target-only allowlist).
     */
    fun isAllowedDetectionClass(model: InferenceModel, label: String): Boolean {
        val normalized = normalizeLabel(label)
        val allowed = when (model) {
            InferenceModel.Damage -> ConditionAssessment.DAMAGE_LABELS.keys
            InferenceModel.Waste -> ConditionAssessment.WASTE_LABELS.keys
        }
        return normalized in allowed
    }

    private fun tokensOf(label: String): List<String> =
        label.lowercase().split(TOKEN_SPLIT).filter { it.isNotEmpty() }

    private fun normalizeLabel(label: String): String =
        label.trim().lowercase().replace("-", "_").replace(" ", "_")
}
