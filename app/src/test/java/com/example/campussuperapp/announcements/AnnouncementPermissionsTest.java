package com.example.campussuperapp.announcements;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.campussuperapp.common.UserSession;
import com.example.campussuperapp.testutil.TestSessions;

import org.junit.Test;

/**
 * Tests the visibility and approval rules of announcements:
 *  - students only see approved + published posts meant for them
 *  - faculty also see their own pending / draft posts
 *  - admin sees everything and can manage everything
 */
public class AnnouncementPermissionsTest {

    private final UserSession admin = TestSessions.admin();
    private final UserSession faculty = TestSessions.faculty();     // uid = faculty-1
    private final UserSession student = TestSessions.student();
    private final UserSession otherFaculty = TestSessions.of("faculty-2", "Other Faculty", "faculty");

    private static Announcement post(String authorId, String audience, boolean approved, boolean published) {
        Announcement a = new Announcement();
        a.setAuthorId(authorId);
        a.setAudience(audience);
        a.setApproved(approved);
        a.setPublished(published);
        return a;
    }

    // ---------------------------------------------------------------- canView: student
    @Test
    public void studentSeesApprovedPublishedPostForEveryone() {
        assertTrue(AnnouncementRepository.canView(student, post("faculty-1", "Everyone", true, true)));
    }

    @Test
    public void studentCannotSeePendingPost() {
        assertFalse(AnnouncementRepository.canView(student, post("faculty-1", "Everyone", false, true)));
    }

    @Test
    public void studentCannotSeeDraft() {
        assertFalse(AnnouncementRepository.canView(student, post("admin-1", "Everyone", true, false)));
    }

    @Test
    public void studentSeesStudentsPostButNotFacultyPost() {
        assertTrue(AnnouncementRepository.canView(student, post("admin-1", "Students", true, true)));
        assertFalse(AnnouncementRepository.canView(student, post("admin-1", "Faculty", true, true)));
    }

    @Test
    public void postWithoutAudienceIsTreatedAsEveryone() {
        assertTrue(AnnouncementRepository.canView(student, post("admin-1", null, true, true)));
    }

    // ---------------------------------------------------------------- canView: faculty
    @Test
    public void facultySeesFacultyPostButNotStudentsPost() {
        assertTrue(AnnouncementRepository.canView(faculty, post("admin-1", "Faculty", true, true)));
        assertFalse(AnnouncementRepository.canView(faculty, post("admin-1", "Students", true, true)));
    }

    @Test
    public void facultySeesOwnPendingAndDraftPosts() {
        assertTrue(AnnouncementRepository.canView(faculty, post("faculty-1", "Students", false, true)));
        assertTrue(AnnouncementRepository.canView(faculty, post("faculty-1", "Students", true, false)));
    }

    @Test
    public void facultyCannotSeeAnotherFacultysPendingPost() {
        assertFalse(AnnouncementRepository.canView(otherFaculty, post("faculty-1", "Everyone", false, true)));
    }

    // ---------------------------------------------------------------- canView: admin
    @Test
    public void adminSeesEverythingIncludingPendingDraftAndAnyAudience() {
        assertTrue(AnnouncementRepository.canView(admin, post("faculty-1", "Everyone", false, true)));
        assertTrue(AnnouncementRepository.canView(admin, post("faculty-1", "Faculty", true, false)));
        assertTrue(AnnouncementRepository.canView(admin, post("faculty-1", "Students", false, false)));
    }

    // ---------------------------------------------------------------- canManage
    @Test
    public void adminCanManageAnyAnnouncement() {
        assertTrue(AnnouncementRepository.canManage(admin, post("faculty-1", "Everyone", true, true)));
    }

    @Test
    public void facultyCanManageOnlyTheirOwnAnnouncement() {
        assertTrue(AnnouncementRepository.canManage(faculty, post("faculty-1", "Everyone", true, true)));
        assertFalse(AnnouncementRepository.canManage(faculty, post("faculty-2", "Everyone", true, true)));
    }

    @Test
    public void facultyCannotManagePostWithNoAuthor() {
        assertFalse(AnnouncementRepository.canManage(faculty, post(null, "Everyone", true, true)));
    }

    @Test
    public void studentCanNeverManageAnAnnouncement() {
        assertFalse(AnnouncementRepository.canManage(student, post("student-1", "Everyone", true, true)));
        assertFalse(AnnouncementRepository.canManage(student, post("admin-1", "Everyone", true, true)));
    }
}
