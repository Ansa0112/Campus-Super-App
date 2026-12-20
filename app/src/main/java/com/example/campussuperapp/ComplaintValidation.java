
package com.example.campussuperapp;

public final class ComplaintValidation {

    private ComplaintValidation() {
        // Utility class; no objects are required.
    }

    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidAffectedUsers(String value) {
        if (!isNotBlank(value)) {
            return false;
        }

        try {
            int affectedUsers = Integer.parseInt(value.trim());
            return affectedUsers >= 1;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isValidSpinnerSelection(int selectedPosition) {
        // Position 0 is the default prompt, such as "Select Category".
        return selectedPosition != 0;
    }

    public static int getSeverityPoints(String severity) {
        if (severity == null) {
            return 1;
        }

        switch (severity) {
            case "Low":
                return 1;
            case "Medium":
                return 2;
            case "High":
                return 3;
            case "Critical":
                return 4;
            default:
                return 1;
        }
    }

    public static int getAffectedUserPoints(int affectedUsers) {
        if (affectedUsers >= 100) {
            return 4;
        } else if (affectedUsers >= 50) {
            return 3;
        } else if (affectedUsers >= 10) {
            return 2;
        } else {
            return 1;
        }
    }

    public static int getLocationPoints(String location) {
        if (location == null) {
            return 1;
        }

        if (location.equals("Entire Campus")) {
            return 3;
        } else if (
                location.equals("Building")
                        || location.equals("Laboratory")
                        || location.equals("Library")
                        || location.equals("Cafeteria")) {
            return 2;
        } else {
            return 1;
        }
    }

    public static String calculatePriority(
            String severity, int totalScore) {

        if ("Critical".equals(severity)) {
            return "CRITICAL";
        } else if ("High".equals(severity)) {
            return "HIGH";
        } else if (totalScore >= 9) {
            return "CRITICAL";
        } else if (totalScore >= 7) {
            return "HIGH";
        } else if (totalScore >= 5) {
            return "MEDIUM";
        } else {
            return "LOW";
        }
    }
}
