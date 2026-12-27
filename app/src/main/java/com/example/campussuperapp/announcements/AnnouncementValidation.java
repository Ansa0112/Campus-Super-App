package com.example.campussuperapp.announcements;

/**
 * Form rules for creating / editing an announcement.
 * Pure Java (no Android, no Firebase), so it can be unit tested on the computer.
 * Used by CreateAnnouncementActivity.
 */
public final class AnnouncementValidation {

    public static final int TITLE_MIN_LENGTH = 5;
    public static final int DESCRIPTION_MIN_LENGTH = 10;

    private AnnouncementValidation() {}

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public static boolean isValidTitle(String title) {
        return clean(title).length() >= TITLE_MIN_LENGTH;
    }

    public static boolean isValidDescription(String description) {
        return clean(description).length() >= DESCRIPTION_MIN_LENGTH;
    }
}
