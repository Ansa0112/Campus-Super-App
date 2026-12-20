
package com.example.campussuperapp;

public final class TimeTableValidation {

    private TimeTableValidation() {
        // Utility class; no objects are required.
    }

    public static boolean isValidSubject(String subject) {
        return subject != null && !subject.trim().isEmpty();
    }

    public static String getInstructorOrDefault(String instructor) {
        if (instructor == null || instructor.trim().isEmpty()) {
            return "N/A";
        }

        return instructor.trim();
    }
}
