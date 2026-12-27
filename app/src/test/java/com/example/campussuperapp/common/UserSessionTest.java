package com.example.campussuperapp.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.campussuperapp.testutil.TestSessions;

import org.junit.Test;

public class UserSessionTest {

    @Test
    public void adminIsAdminAndCanPublish() {
        UserSession s = TestSessions.admin();
        assertTrue(s.isAdmin());
        assertFalse(s.isFaculty());
        assertFalse(s.isStudent());
        assertTrue(s.canPublish());
    }

    @Test
    public void facultyIsFacultyAndCanPublish() {
        UserSession s = TestSessions.faculty();
        assertTrue(s.isFaculty());
        assertFalse(s.isAdmin());
        assertFalse(s.isStudent());
        assertTrue(s.canPublish());
    }

    @Test
    public void studentCannotPublish() {
        UserSession s = TestSessions.student();
        assertTrue(s.isStudent());
        assertFalse(s.isAdmin());
        assertFalse(s.isFaculty());
        assertFalse(s.canPublish());
    }

    @Test
    public void sessionKeepsUidAndName() {
        UserSession s = TestSessions.of("uid-42", "Zainab", "faculty");
        assertEquals("uid-42", s.uid);
        assertEquals("Zainab", s.name);
        assertEquals("faculty", s.role);
    }

    @Test
    public void rolesAreStoredLowerCaseInConstants() {
        assertEquals("student", Constants.ROLE_STUDENT);
        assertEquals("faculty", Constants.ROLE_FACULTY);
        assertEquals("admin", Constants.ROLE_ADMIN);
    }
}
