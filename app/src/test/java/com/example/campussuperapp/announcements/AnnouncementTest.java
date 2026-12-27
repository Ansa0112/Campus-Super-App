package com.example.campussuperapp.announcements;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

public class AnnouncementTest {

    @Test
    public void newAnnouncementStartsUnapprovedUnpublishedAndUnpinned() {
        Announcement a = new Announcement();
        assertNull(a.getId());
        assertFalse(a.isApproved());
        assertFalse(a.isPublished());
        assertFalse(a.isPinned());
        assertEquals(0, a.getViewCount());
    }

    @Test
    public void settersAndGettersKeepTheValues() {
        Date now = new Date();
        Announcement a = new Announcement();
        a.setId("abc123");
        a.setTitle("Mid-term schedule");
        a.setDescription("Mid-term exams start on Monday.");
        a.setCategory("Exam");
        a.setAudience("Students");
        a.setAuthorId("u1");
        a.setAuthorName("Admin User");
        a.setAuthorRole("admin");
        a.setPinned(true);
        a.setApproved(true);
        a.setPublished(true);
        a.setViewCount(7);
        a.setCreatedAt(now);
        a.setUpdatedAt(now);

        assertEquals("abc123", a.getId());
        assertEquals("Mid-term schedule", a.getTitle());
        assertEquals("Mid-term exams start on Monday.", a.getDescription());
        assertEquals("Exam", a.getCategory());
        assertEquals("Students", a.getAudience());
        assertEquals("u1", a.getAuthorId());
        assertEquals("Admin User", a.getAuthorName());
        assertEquals("admin", a.getAuthorRole());
        assertTrue(a.isPinned());
        assertTrue(a.isApproved());
        assertTrue(a.isPublished());
        assertEquals(7, a.getViewCount());
        assertEquals(now, a.getCreatedAt());
        assertEquals(now, a.getUpdatedAt());
    }
}
