
package com.example.campussuperapp;

import org.junit.Test;

import static org.junit.Assert.*;

public class ComplaintValidationTest {

    @Test
    public void titleShouldRejectBlankText() {
        assertFalse(ComplaintValidation.isNotBlank(""));
        assertFalse(ComplaintValidation.isNotBlank("   "));
        assertFalse(ComplaintValidation.isNotBlank(null));
    }

    @Test
    public void titleShouldAcceptValidText() {
        assertTrue(ComplaintValidation.isNotBlank("Broken projector"));
    }

    @Test
    public void affectedUsersShouldAcceptPositiveWholeNumbers() {
        assertTrue(ComplaintValidation.isValidAffectedUsers("1"));
        assertTrue(ComplaintValidation.isValidAffectedUsers("25"));
        assertTrue(ComplaintValidation.isValidAffectedUsers(" 10 "));
    }

    @Test
    public void affectedUsersShouldRejectInvalidNumbers() {
        assertFalse(ComplaintValidation.isValidAffectedUsers(""));
        assertFalse(ComplaintValidation.isValidAffectedUsers("0"));
        assertFalse(ComplaintValidation.isValidAffectedUsers("-5"));
        assertFalse(ComplaintValidation.isValidAffectedUsers("abc"));
        assertFalse(ComplaintValidation.isValidAffectedUsers("2.5"));
    }

    @Test
    public void spinnerShouldRejectDefaultSelection() {
        assertFalse(ComplaintValidation.isValidSpinnerSelection(0));
    }

    @Test
    public void spinnerShouldAcceptOtherSelections() {
        assertTrue(ComplaintValidation.isValidSpinnerSelection(1));
        assertTrue(ComplaintValidation.isValidSpinnerSelection(2));
    }

    @Test
    public void severityShouldReturnCorrectPoints() {
        assertEquals(1, ComplaintValidation.getSeverityPoints("Low"));
        assertEquals(2, ComplaintValidation.getSeverityPoints("Medium"));
        assertEquals(3, ComplaintValidation.getSeverityPoints("High"));
        assertEquals(4, ComplaintValidation.getSeverityPoints("Critical"));
    }

    @Test
    public void affectedUsersShouldReturnCorrectPoints() {
        assertEquals(1, ComplaintValidation.getAffectedUserPoints(1));
        assertEquals(1, ComplaintValidation.getAffectedUserPoints(9));
        assertEquals(2, ComplaintValidation.getAffectedUserPoints(10));
        assertEquals(3, ComplaintValidation.getAffectedUserPoints(50));
        assertEquals(4, ComplaintValidation.getAffectedUserPoints(100));
    }

    @Test
    public void locationShouldReturnCorrectPoints() {
        assertEquals(3,
                ComplaintValidation.getLocationPoints("Entire Campus"));

        assertEquals(2,
                ComplaintValidation.getLocationPoints("Building"));

        assertEquals(2,
                ComplaintValidation.getLocationPoints("Laboratory"));

        assertEquals(2,
                ComplaintValidation.getLocationPoints("Library"));

        assertEquals(2,
                ComplaintValidation.getLocationPoints("Cafeteria"));

        assertEquals(1,
                ComplaintValidation.getLocationPoints("Other"));
    }

    @Test
    public void criticalSeverityShouldAlwaysGiveCriticalPriority() {
        assertEquals("CRITICAL",
                ComplaintValidation.calculatePriority("Critical", 1));
    }

    @Test
    public void highSeverityShouldAlwaysGiveHighPriority() {
        assertEquals("HIGH",
                ComplaintValidation.calculatePriority("High", 1));
    }

    @Test
    public void scoreShouldDeterminePriorityForOtherSeverities() {
        assertEquals("LOW",
                ComplaintValidation.calculatePriority("Low", 4));

        assertEquals("MEDIUM",
                ComplaintValidation.calculatePriority("Medium", 5));

        assertEquals("HIGH",
                ComplaintValidation.calculatePriority("Medium", 7));

        assertEquals("CRITICAL",
                ComplaintValidation.calculatePriority("Medium", 9));
    }

}
