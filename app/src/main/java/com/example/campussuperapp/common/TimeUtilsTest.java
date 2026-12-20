package com.example.campussuperapp.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class TimeUtilsTest {

    private Locale originalLocale;

    @Before
    public void useEnglish() {
        originalLocale = Locale.getDefault();
        Locale.setDefault(Locale.ENGLISH);   // so month names are the same on every computer
    }

    @After
    public void restoreLocale() {
        Locale.setDefault(originalLocale);
    }

    private static Date minutesAgo(long minutes) {
        return new Date(System.currentTimeMillis() - minutes * 60_000L);
    }

    private static Date fixedDate() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.NOVEMBER, 14, 10, 30, 0);
        return c.getTime();
    }

    // ---------------------------------------------------------------- timeAgo
    @Test
    public void nullDateMeansJustNow() {
        assertEquals("Just now", TimeUtils.timeAgo(null));
    }

    @Test
    public void lessThanOneMinuteIsJustNow() {
        assertEquals("Just now", TimeUtils.timeAgo(new Date()));
    }

    @Test
    public void futureDateIsJustNow() {
        assertEquals("Just now", TimeUtils.timeAgo(minutesAgo(-30)));
    }

    @Test
    public void minutesAreShown() {
        assertEquals("5 min ago", TimeUtils.timeAgo(minutesAgo(5)));
        assertEquals("59 min ago", TimeUtils.timeAgo(minutesAgo(59)));
    }

    @Test
    public void oneHourIsSingular() {
        assertEquals("1 hour ago", TimeUtils.timeAgo(minutesAgo(60)));
    }

    @Test
    public void hoursArePlural() {
        assertEquals("3 hours ago", TimeUtils.timeAgo(minutesAgo(3 * 60)));
        assertEquals("23 hours ago", TimeUtils.timeAgo(minutesAgo(23 * 60)));
    }

    @Test
    public void oneDayIsSingularAndDaysArePlural() {
        assertEquals("1 day ago", TimeUtils.timeAgo(minutesAgo(24 * 60)));
        assertEquals("3 days ago", TimeUtils.timeAgo(minutesAgo(3 * 24 * 60)));
        assertEquals("6 days ago", TimeUtils.timeAgo(minutesAgo(6 * 24 * 60)));
    }

    @Test
    public void afterOneWeekTheDateIsShown() {
        Date tenDaysAgo = minutesAgo(10L * 24 * 60);
        String expected = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(tenDaysAgo);
        assertEquals(expected, TimeUtils.timeAgo(tenDaysAgo));
    }

    // ---------------------------------------------------------------- date badge helpers
    @Test
    public void dayAndMonthForTheDateBadge() {
        assertEquals("14", TimeUtils.day(fixedDate()));
        assertEquals("NOV", TimeUtils.month(fixedDate()));
    }

    @Test
    public void timeOnlyShowsHoursMinutesAndAmPm() {
        String t = TimeUtils.timeOnly(fixedDate());
        assertTrue(t, t.startsWith("10:30"));
        assertTrue(t, t.endsWith("AM"));
    }

    @Test
    public void dateOnlyAndFullDateTimeContainTheDate() {
        assertTrue(TimeUtils.dateOnly(fixedDate()).contains("14 Nov 2026"));
        String full = TimeUtils.fullDateTime(fixedDate());
        assertTrue(full, full.contains("14 Nov 2026"));
        assertTrue(full, full.contains("10:30"));
    }

    @Test
    public void nullDatesGiveSafePlaceholders() {
        assertEquals("--", TimeUtils.day(null));
        assertEquals("---", TimeUtils.month(null));
        assertEquals("", TimeUtils.dateOnly(null));
        assertEquals("", TimeUtils.timeOnly(null));
        assertEquals("-", TimeUtils.fullDateTime(null));
    }
}
