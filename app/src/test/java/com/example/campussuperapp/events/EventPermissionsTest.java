package com.example.campussuperapp.events;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.campussuperapp.common.UserSession;
import com.example.campussuperapp.testutil.TestSessions;

import org.junit.Test;

/**
 * Tests the visibility and approval rules of events:
 *  - students only see approved + published events
 *  - faculty also see the events they organise (even pending / draft)
 *  - admin sees and manages everything
 */
public class EventPermissionsTest {

    private final UserSession admin = TestSessions.admin();
    private final UserSession faculty = TestSessions.faculty();     // uid = faculty-1
    private final UserSession student = TestSessions.student();
    private final UserSession otherFaculty = TestSessions.of("faculty-2", "Other Faculty", "faculty");

    private static Event event(String organizerId, boolean approved, boolean published) {
        Event e = new Event();
        e.setOrganizerId(organizerId);
        e.setApproved(approved);
        e.setPublished(published);
        return e;
    }

    // ---------------------------------------------------------------- canView
    @Test
    public void studentSeesApprovedPublishedEvent() {
        assertTrue(EventRepository.canView(student, event("faculty-1", true, true)));
    }

    @Test
    public void studentCannotSeePendingEvent() {
        assertFalse(EventRepository.canView(student, event("faculty-1", false, true)));
    }

    @Test
    public void studentCannotSeeDraftEvent() {
        assertFalse(EventRepository.canView(student, event("admin-1", true, false)));
    }

    @Test
    public void organiserSeesTheirOwnPendingAndDraftEvents() {
        assertTrue(EventRepository.canView(faculty, event("faculty-1", false, true)));
        assertTrue(EventRepository.canView(faculty, event("faculty-1", true, false)));
    }

    @Test
    public void facultyCannotSeeAnotherFacultysPendingEvent() {
        assertFalse(EventRepository.canView(otherFaculty, event("faculty-1", false, true)));
    }

    @Test
    public void facultySeesApprovedEventOfSomeoneElse() {
        assertTrue(EventRepository.canView(otherFaculty, event("faculty-1", true, true)));
    }

    @Test
    public void adminSeesEveryEvent() {
        assertTrue(EventRepository.canView(admin, event("faculty-1", false, true)));
        assertTrue(EventRepository.canView(admin, event("faculty-1", true, false)));
        assertTrue(EventRepository.canView(admin, event("faculty-1", false, false)));
    }

    // ---------------------------------------------------------------- canManage
    @Test
    public void adminCanManageAnyEvent() {
        assertTrue(EventRepository.canManage(admin, event("faculty-1", true, true)));
    }

    @Test
    public void facultyCanManageOnlyEventsTheyOrganise() {
        assertTrue(EventRepository.canManage(faculty, event("faculty-1", true, true)));
        assertFalse(EventRepository.canManage(faculty, event("faculty-2", true, true)));
    }

    @Test
    public void facultyCannotManageEventWithNoOrganiser() {
        assertFalse(EventRepository.canManage(faculty, event(null, true, true)));
    }

    @Test
    public void studentCanNeverManageAnEvent() {
        assertFalse(EventRepository.canManage(student, event("student-1", true, true)));
        assertFalse(EventRepository.canManage(student, event("admin-1", true, true)));
    }
}
