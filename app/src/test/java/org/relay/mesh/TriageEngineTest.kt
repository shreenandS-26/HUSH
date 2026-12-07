package org.relay.mesh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.triage.KeywordTriageEngine

class TriageEngineTest {

    @Test
    fun testMedicalTriageHighUrgency() {
        val result1 = KeywordTriageEngine.triage("Person is bleeding and needs doctor immediately")
        assertEquals(MessageCategory.MEDICAL, result1.category)
        assertEquals(3, result1.urgency)

        val result2 = KeywordTriageEngine.triage("Need insulin urgently for diabetic patient")
        assertEquals(MessageCategory.MEDICAL, result2.category)
        assertTrue(result2.urgency >= 3)
    }

    @Test
    fun testRescueTriageHighUrgency() {
        val result = KeywordTriageEngine.triage("Two children trapped on roof due to flood waters")
        assertEquals(MessageCategory.RESCUE, result.category)
        assertEquals(3, result.urgency)
    }

    @Test
    fun testFoodAndWaterTriage() {
        val result = KeywordTriageEngine.triage("Families need clean drinking water and baby milk rations")
        assertEquals(MessageCategory.FOOD_WATER, result.category)
        assertEquals(2, result.urgency)
    }

    @Test
    fun testShelterTriage() {
        val result = KeywordTriageEngine.triage("Looking for temporary shelter and warm blankets, very cold")
        assertEquals(MessageCategory.SHELTER, result.category)
        assertTrue(result.urgency >= 1)
    }

    @Test
    fun testDefaultInformation() {
        val result = KeywordTriageEngine.triage("Bridge is open for pedestrian traffic on north side")
        assertEquals(MessageCategory.INFO, result.category)
        assertEquals(0, result.urgency)
    }

    @Test
    fun testUrgencyBoosters() {
        val sosResult = KeywordTriageEngine.triage("Road closed, SOS help needed")
        assertTrue(sosResult.urgency >= 2)

        val dyingResult = KeywordTriageEngine.triage("Casualty cannot breathe and is dying")
        assertEquals(3, dyingResult.urgency)
    }

    @Test
    fun testEmptyInputDoesNotCrash() {
        val emptyResult = KeywordTriageEngine.triage("")
        assertEquals(MessageCategory.INFO, emptyResult.category)
        assertEquals(0, emptyResult.urgency)
    }
}
