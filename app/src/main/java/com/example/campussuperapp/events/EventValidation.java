package com.example.campussuperapp.events;

/**
 * Form rules for creating / editing an event.
 * Pure Java (no Android, no Firebase), so it can be unit tested on the computer.
 * Used by CreateEventActivity.
 */
public final class EventValidation {

    public static final int TITLE_MIN_LENGTH = 5;
    public static final int DESCRIPTION_MIN_LENGTH = 10;
    public static final long MAX_CAPACITY = 100000;
    public static final long INVALID_CAPACITY = -1;

    private EventValidation() {}

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public static boolean isValidTitle(String title) {
        return clean(title).length() >= TITLE_MIN_LENGTH;
    }

    public static boolean isValidDescription(String description) {
        return clean(description).length() >= DESCRIPTION_MIN_LENGTH;
    }

    public static boolean isValidVenue(String venue) {
        return !clean(venue).isEmpty();
    }

    /** A new event may start now or later, never in the past. */
    public static boolean isNotInPast(long eventMillis, long nowMillis) {
        return eventMillis >= nowMillis;
    }

    /**
     * Reads the "total seats" box.
     * empty = 0 (unlimited seats), a number from 0 to 100000 = that number,
     * anything else (letters, decimals, negative, too big) = INVALID_CAPACITY (-1).
     */
    public static long parseCapacity(String text) {
        String t = clean(text);
        if (t.isEmpty()) return 0;
        try {
            long value = Long.parseLong(t);
            return (value < 0 || value > MAX_CAPACITY) ? INVALID_CAPACITY : value;
        } catch (NumberFormatException ex) {
            return INVALID_CAPACITY;
        }
    }
}
