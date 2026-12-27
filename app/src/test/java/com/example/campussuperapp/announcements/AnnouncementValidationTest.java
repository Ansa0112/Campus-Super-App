package com.example.campussuperapp.announcements;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AnnouncementValidationTest {

    @Test
    public void titleNeedsAtLeastFiveCharacters() {
        assertFalse(AnnouncementValidation.isValidTitle("Exam"));      // 4
        assertTrue(AnnouncementValidation.isValidTitle("Exams"));      // 5
        assertTrue(AnnouncementValidation.isValidTitle("Mid-term schedule is out"));
    }

    @Test
    public void emptyOrNullTitleIsInvalid() {
        assertFalse(AnnouncementValidation.isValidTitle(""));
        assertFalse(AnnouncementValidation.isValidTitle(null));
    }

    @Test
    public void spacesDoNotCountInTheTitle() {
        assertFalse(AnnouncementValidation.isValidTitle("   ab   "));
        assertFalse(AnnouncementValidation.isValidTitle("         "));
        assertTrue(AnnouncementValidation.isValidTitle("  Exams  "));
    }

    @Test
    public void descriptionNeedsAtLeastTenCharacters() {
        assertFalse(AnnouncementValidation.isValidDescription("123456789"));   // 9
        assertTrue(AnnouncementValidation.isValidDescription("1234567890"));   // 10
    }

    @Test
    public void emptyNullOrBlankDescriptionIsInvalid() {
        assertFalse(AnnouncementValidation.isValidDescription(""));
        assertFalse(AnnouncementValidation.isValidDescription(null));
        assertFalse(AnnouncementValidation.isValidDescription("            "));
    }
}
