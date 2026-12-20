package com.example.campussuperapp.events;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EventValidationTest {

    // ---------------------------------------------------------------- title / description / venue
    @Test
    public void titleNeedsAtLeastFiveCharacters() {
        assertFalse(EventValidation.isValidTitle("Quiz"));
        assertTrue(EventValidation.isValidTitle("Quizz"));
        assertFalse(EventValidation.isValidTitle(null));
        assertFalse(EventValidation.isValidTitle("   ab   "));
    }

    @Test
    public void descriptionNeedsAtLeastTenCharacters() {
        assertFalse(EventValidation.isValidDescription("123456789"));
        assertTrue(EventValidation.isValidDescription("1234567890"));
        assertFalse(EventValidation.isValidDescription(null));
        assertFalse(EventValidation.isValidDescription("          "));
    }

    @Test
    public void venueCannotBeEmptyOrBlank() {
        assertFalse(EventValidation.isValidVenue(""));
        assertFalse(EventValidation.isValidVenue("   "));
        assertFalse(EventValidation.isValidVenue(null));
        assertTrue(EventValidation.isValidVenue("1st Floor"));
    }

    // ---------------------------------------------------------------- time
    @Test
    public void eventInTheFutureIsAllowed() {
        long now = 1_000_000L;
        assertTrue(EventValidation.isNotInPast(now + 60_000L, now));
    }

    @Test
    public void eventStartingRightNowIsAllowed() {
        long now = 1_000_000L;
        assertTrue(EventValidation.isNotInPast(now, now));
    }

    @Test
    public void eventInThePastIsRejected() {
        long now = 1_000_000L;
        assertFalse(EventValidation.isNotInPast(now - 1, now));
    }

    // ---------------------------------------------------------------- seats
    @Test
    public void emptySeatsMeansUnlimited() {
        assertEquals(0, EventValidation.parseCapacity(""));
        assertEquals(0, EventValidation.parseCapacity("   "));
        assertEquals(0, EventValidation.parseCapacity(null));
    }

    @Test
    public void validSeatNumbersAreAccepted() {
        assertEquals(30, EventValidation.parseCapacity("30"));
        assertEquals(30, EventValidation.parseCapacity("  30  "));
        assertEquals(0, EventValidation.parseCapacity("0"));
        assertEquals(100000, EventValidation.parseCapacity("100000"));
    }

    @Test
    public void tooManySeatsAreRejected() {
        assertEquals(EventValidation.INVALID_CAPACITY, EventValidation.parseCapacity("100001"));
        assertEquals(EventValidation.INVALID_CAPACITY, EventValidation.parseCapacity("99999999999999999999"));
    }

    @Test
    public void negativeLettersAndDecimalSeatsAreRejected() {
        assertEquals(EventValidation.INVALID_CAPACITY, EventValidation.parseCapacity("-5"));
        assertEquals(EventValidation.INVALID_CAPACITY, EventValidation.parseCapacity("abc"));
        assertEquals(EventValidation.INVALID_CAPACITY, EventValidation.parseCapacity("12.5"));
        assertEquals(EventValidation.INVALID_CAPACITY, EventValidation.parseCapacity("1 2"));
    }
}
