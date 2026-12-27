
package com.example.campussuperapp;

import org.junit.Test;

import static org.junit.Assert.*;

public class AuthValidationTest {

    @Test
    public void blankNameIsInvalid() {
        assertFalse(AuthValidation.isNotBlank(""));
        assertFalse(AuthValidation.isNotBlank("   "));
        assertFalse(AuthValidation.isNotBlank(null));
    }

    @Test
    public void nonBlankNameIsValid() {
        assertTrue(AuthValidation.isNotBlank("Ansa Sajid"));
    }

    @Test
    public void passwordMustContainAtLeastSixCharacters() {
        assertFalse(AuthValidation.isValidPassword(""));
        assertFalse(AuthValidation.isValidPassword("12345"));
        assertTrue(AuthValidation.isValidPassword("123456"));
        assertTrue(AuthValidation.isValidPassword("secure123"));
    }

    @Test
    public void passwordsMustMatch() {
        assertTrue(AuthValidation.passwordsMatch("abc123", "abc123"));
        assertFalse(AuthValidation.passwordsMatch("abc123", "abc124"));
        assertFalse(AuthValidation.passwordsMatch("abc123", null));
    }

    @Test
    public void studentRegistrationRequiresStudentEmailDomain() {
        assertTrue(AuthValidation.isValidStudentRegistrationEmail(
                "student@students.fui.edu.pk"));

        assertTrue(AuthValidation.isValidStudentRegistrationEmail(
                "  STUDENT@STUDENTS.FUI.EDU.PK  "));

        assertFalse(AuthValidation.isValidStudentRegistrationEmail(
                "student@gmail.com"));

        assertFalse(AuthValidation.isValidStudentRegistrationEmail(
                "student@fui.edu.pk"));

        assertFalse(AuthValidation.isValidStudentRegistrationEmail(""));
    }

    @Test
    public void studentSignInAcceptsBothConfiguredDomains() {
        assertTrue(AuthValidation.isValidStudentSignInEmail(
                "student@students.fui.edu.pk"));

        assertTrue(AuthValidation.isValidStudentSignInEmail(
                "staff@fui.edu.pk"));

        assertFalse(AuthValidation.isValidStudentSignInEmail(
                "student@gmail.com"));
    }

    @Test
    public void facultyRequiresFacultyEmailDomain() {
        assertTrue(AuthValidation.isValidFacultyEmail(
                "teacher@faculty.fui.edu.pk"));

        assertTrue(AuthValidation.isValidFacultyEmail(
                "  TEACHER@FACULTY.FUI.EDU.PK  "));

        assertFalse(AuthValidation.isValidFacultyEmail(
                "teacher@gmail.com"));

        assertFalse(AuthValidation.isValidFacultyEmail(
                "teacher@students.fui.edu.pk"));
    }

    @Test
    public void rollNumberCombinesProgramAndSuffix() {
        assertEquals("BCS-119",
                AuthValidation.createRollNumber("BCS", "119"));

        assertEquals("BSE-25",
                AuthValidation.createRollNumber("BSE", " 25 "));
    }

    @Test
    public void missingEmailIsInvalid() {
        assertFalse(AuthValidation.isNotBlank(""));
        assertFalse(AuthValidation.isNotBlank(null));
        assertTrue(AuthValidation.isNotBlank("admin@example.com"));
    }
}
