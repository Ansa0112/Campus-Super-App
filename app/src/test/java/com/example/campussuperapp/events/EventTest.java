package com.example.campussuperapp.events;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;

public class EventTest {

    private static final long DAY = 24L * 60 * 60 * 1000;

    private static Event eventWithSeats(long capacity, long registered) {
        Event e = new Event();
        e.setCapacity(capacity);
        e.setRegisteredCount(registered);
        return e;
    }

    // ---------------------------------------------------------------- defaults
    @Test
    public void newEventHasNoRegistrations() {
        Event e = new Event();
        assertNotNull(e.getRegisteredUids());
        assertTrue(e.getRegisteredUids().isEmpty());
        assertEquals(0, e.getRegisteredCount());
        assertFalse(e.isApproved());
        assertFalse(e.isPublished());
    }

    // ---------------------------------------------------------------- upcoming
    @Test
    public void eventTomorrowIsUpcoming() {
        Event e = new Event();
        e.setEventTime(new Date(System.currentTimeMillis() + DAY));
        assertTrue(e.isUpcoming());
    }

    @Test
    public void eventYesterdayIsNotUpcoming() {
        Event e = new Event();
        e.setEventTime(new Date(System.currentTimeMillis() - DAY));
        assertFalse(e.isUpcoming());
    }

    @Test
    public void eventWithoutTimeIsNotUpcoming() {
        assertFalse(new Event().isUpcoming());
    }

    // ---------------------------------------------------------------- seats
    @Test
    public void unlimitedEventIsNeverFull() {
        assertFalse(eventWithSeats(0, 0).isFull());
        assertFalse(eventWithSeats(0, 500).isFull());
    }

    @Test
    public void eventWithFreeSeatsIsNotFull() {
        assertFalse(eventWithSeats(10, 9).isFull());
    }

    @Test
    public void eventIsFullWhenAllSeatsAreTaken() {
        assertTrue(eventWithSeats(10, 10).isFull());
    }

    @Test
    public void overBookedEventStillCountsAsFull() {
        assertTrue(eventWithSeats(10, 12).isFull());
    }

    @Test
    public void seatsLeftIsCapacityMinusRegistered() {
        assertEquals(30, eventWithSeats(30, 0).seatsLeft());
        assertEquals(18, eventWithSeats(30, 12).seatsLeft());
        assertEquals(0, eventWithSeats(30, 30).seatsLeft());
    }

    @Test
    public void seatsLeftNeverGoesBelowZero() {
        assertEquals(0, eventWithSeats(30, 35).seatsLeft());
    }

    @Test
    public void unlimitedEventHasUnlimitedSeatsLeft() {
        assertEquals(Long.MAX_VALUE, eventWithSeats(0, 100).seatsLeft());
    }

    // ---------------------------------------------------------------- registration
    @Test
    public void userInTheListIsRegistered() {
        Event e = new Event();
        e.setRegisteredUids(new ArrayList<>(Arrays.asList("u1", "u2")));
        assertTrue(e.isRegistered("u1"));
        assertTrue(e.isRegistered("u2"));
    }

    @Test
    public void userNotInTheListIsNotRegistered() {
        Event e = new Event();
        e.setRegisteredUids(new ArrayList<>(Arrays.asList("u1")));
        assertFalse(e.isRegistered("u9"));
    }

    @Test
    public void nullUserIsNeverRegistered() {
        Event e = new Event();
        e.setRegisteredUids(new ArrayList<>(Arrays.asList("u1")));
        assertFalse(e.isRegistered(null));
    }

    @Test
    public void nullListIsHandledSafely() {
        Event e = new Event();
        e.setRegisteredUids(null);
        assertFalse(e.isRegistered("u1"));
    }
}
