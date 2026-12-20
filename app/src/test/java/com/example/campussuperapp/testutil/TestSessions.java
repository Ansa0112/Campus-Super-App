package com.example.campussuperapp.testutil;

import com.example.campussuperapp.common.UserSession;

import java.lang.reflect.Constructor;

/**
 * Builds a UserSession for tests.
 * UserSession normally loads the role from Firestore, so its constructor is private.
 * Reflection lets the tests create a logged-in admin / faculty / student
 * without Firebase and without changing the real class.
 */
public final class TestSessions {

    private TestSessions() {}

    public static UserSession of(String uid, String name, String role) {
        try {
            Constructor<UserSession> c = UserSession.class
                    .getDeclaredConstructor(String.class, String.class, String.class);
            c.setAccessible(true);
            return c.newInstance(uid, name, role);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not create UserSession for the test", e);
        }
    }

    public static UserSession admin()   { return of("admin-1", "Admin User", "admin"); }
    public static UserSession faculty() { return of("faculty-1", "Faculty User", "faculty"); }
    public static UserSession student() { return of("student-1", "Student User", "student"); }
}
