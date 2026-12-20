
package com.example.campussuperapp;

import org.junit.Test;

import static org.junit.Assert.*;

public class TimetableValidationTest {

    @Test
    public void subjectShouldAcceptValidText() {
        assertTrue(
                TimeTableValidation.isValidSubject("Operating Systems"));
    }

    @Test
    public void subjectShouldRejectEmptyText() {
        assertFalse(TimeTableValidation.isValidSubject(""));
    }

    @Test
    public void subjectShouldRejectWhitespace() {
        assertFalse(TimeTableValidation.isValidSubject("   "));
    }

    @Test
    public void subjectShouldRejectNull() {
        assertFalse(TimeTableValidation.isValidSubject(null));
    }

    @Test
    public void emptyInstructorShouldReturnNA() {
        assertEquals(
                "N/A",
                TimeTableValidation.getInstructorOrDefault(""));
    }

    @Test
    public void whitespaceInstructorShouldReturnNA() {
        assertEquals(
                "N/A",
                TimeTableValidation.getInstructorOrDefault("   "));
    }

    @Test
    public void validInstructorShouldBePreserved() {
        assertEquals(
                "Dr. Ahmed",
                TimeTableValidation.getInstructorOrDefault("Dr. Ahmed"));
    }

    @Test
    public void instructorShouldBeTrimmed() {
        assertEquals(
                "Dr. Ahmed",
                TimeTableValidation.getInstructorOrDefault("  Dr. Ahmed  "));
    }

    @Test
    public void nullInstructorShouldReturnNA() {
        assertEquals(
                "N/A",
                TimeTableValidation.getInstructorOrDefault(null));
    }
}
