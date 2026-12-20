
package com.example.campussuperapp;

public final class AuthValidation {

    private AuthValidation() {
        // Utility class; no objects are required.
    }

    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.trim().length() >= 6;
    }

    public static boolean passwordsMatch(
            String password, String confirmPassword) {
        return password != null
                && password.equals(confirmPassword);
    }

    public static boolean isValidStudentRegistrationEmail(String email) {
        String normalized = normalizeEmail(email);
        return normalized.endsWith("@students.fui.edu.pk");
    }

    public static boolean isValidStudentSignInEmail(String email) {
        String normalized = normalizeEmail(email);
        return normalized.endsWith("@students.fui.edu.pk")
                || normalized.endsWith("@fui.edu.pk");
    }

    public static boolean isValidFacultyEmail(String email) {
        return normalizeEmail(email).endsWith("@faculty.fui.edu.pk");
    }

    public static String createRollNumber(
            String selectedProgram, String rollSuffix) {
        String program = selectedProgram == null ? "" : selectedProgram;
        String suffix = rollSuffix == null ? "" : rollSuffix.trim();
        return program + "-" + suffix;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(
                java.util.Locale.ROOT);
    }
}
