package org.relay.mesh.sdk.internal.triage

import org.relay.mesh.sdk.internal.model.MessageCategory
import org.relay.mesh.sdk.internal.model.UrgencyLevel

data class ClassificationResult(
    val category: MessageCategory,
    val urgency: Int,
    val matchedKeywords: List<String> = emptyList(),
    val explanation: String = ""
)

object KeywordTriageEngine {

    private data class Rule(
        val category: MessageCategory,
        val defaultUrgency: Int,
        val pattern: Regex
    )

    private val RULES = listOf(
        Rule(
            MessageCategory.MEDICAL,
            3,
            Regex("\\b(bleed|bleeding|breath|breathing|unconscious|insulin|pregnant|pregnancy|injur|injured|injury|heart|medicine|doctor|ambulance|fracture|burn|wound)\\b", RegexOption.IGNORE_CASE)
        ),
        Rule(
            MessageCategory.RESCUE,
            3,
            Regex("\\b(trapped|stranded|flood|flooding|drown|drowning|collapse|collapsed|fire|boat|roof|landslide|rubble|stuck)\\b", RegexOption.IGNORE_CASE)
        ),
        Rule(
            MessageCategory.FOOD_WATER,
            2,
            Regex("\\b(food|water|hungry|starving|thirst|thirsty|milk|baby|rations|drinking)\\b", RegexOption.IGNORE_CASE)
        ),
        Rule(
            MessageCategory.SHELTER,
            1,
            Regex("\\b(shelter|blanket|cold|freezing|homeless|camp|tent|tarp|warmth)\\b", RegexOption.IGNORE_CASE)
        )
    )

    private val URGENCY_BOOST_PATTERN = Regex("\\b(sos|urgent|urgently|emergency|help|danger|critical)\\b", RegexOption.IGNORE_CASE)
    private val LIFE_THREATENING_PATTERN = Regex("\\b(dying|not breathing|can't breathe|cannot breathe|fatal|suffocating)\\b", RegexOption.IGNORE_CASE)

    /**
     * Triage input text into a recommended category and urgency.
     * Guaranteed to be non-blocking and safe for any input text.
     */
    fun triage(text: String): ClassificationResult {
        if (text.isBlank()) {
            return ClassificationResult(MessageCategory.INFO, 0, explanation = "Default info")
        }

        var selectedCategory = MessageCategory.INFO
        var maxUrgency = 0
        val matched = mutableListOf<String>()

        for (rule in RULES) {
            val match = rule.pattern.find(text)
            if (match != null) {
                matched.add(match.value)
                if (rule.defaultUrgency > maxUrgency) {
                    selectedCategory = rule.category
                    maxUrgency = rule.defaultUrgency
                }
            }
        }

        // Apply critical boost modifiers
        if (URGENCY_BOOST_PATTERN.containsMatchIn(text)) {
            val boostMatch = URGENCY_BOOST_PATTERN.find(text)
            if (boostMatch != null) matched.add(boostMatch.value)
            if (maxUrgency < 2) maxUrgency = 2
        }

        if (LIFE_THREATENING_PATTERN.containsMatchIn(text)) {
            val fatalMatch = LIFE_THREATENING_PATTERN.find(text)
            if (fatalMatch != null) matched.add(fatalMatch.value)
            maxUrgency = 3
        }

        val explanation = when {
            maxUrgency == 3 -> "High priority life-safety request"
            maxUrgency == 2 -> "Urgent assistance needed"
            maxUrgency == 1 -> "Displaced or essential comfort need"
            else -> "General situational information"
        }

        return ClassificationResult(
            category = selectedCategory,
            urgency = maxUrgency,
            matchedKeywords = matched.distinct(),
            explanation = explanation
        )
    }
}

