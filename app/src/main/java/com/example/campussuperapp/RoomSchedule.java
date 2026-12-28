package com.example.campussuperapp;

import java.util.*;

public class RoomSchedule {

    // Har line = ek floor: pehle floor ka naam, phir us ke rooms (DUMMY numbers)
    private static String[][] floorsOf(String building) {
        switch (building) {
            case "IT & SE":
                return new String[][]{
                        {"Ground floor", "Room G1", "Room G2"},
                        {"1st floor", "Room 101", "Room 102"},
                        {"2nd floor", "Room 201", "Room 202"},
                        {"3rd floor", "Room 301", "Room 302"}};
            case "Accounts & Finance":
                return new String[][]{
                        {"Ground floor", "Room A1"},
                        {"1st floor", "Room A101"},
                        {"2nd floor", "Room A201"}};
            case "Library":
                return new String[][]{
                        {"Labs", "Lab 1", "Lab 2", "Lab 3", "Lab 4"}};
            default:
                return null;
        }
    }

    // DUMMY timetable: building, room, subject, din, shuru, khatam (24-hour)
    private static final Object[][] SLOTS = {
            {"IT & SE", "Room G1", "OOP", Calendar.MONDAY, "08:30", "10:00"},
            {"IT & SE", "Room 101", "DSA", Calendar.MONDAY, "10:00", "11:30"},
            {"IT & SE", "Room 201", "Calculus", Calendar.MONDAY, "13:00", "14:30"},
            {"Accounts & Finance", "Room A1", "Accounting", Calendar.MONDAY, "09:00", "10:30"},
            {"Library", "Lab 1", "Android", Calendar.MONDAY, "14:00", "17:00"}
    };

    public static String statusFor(String building) {
        String[][] floors = floorsOf(building);
        if (floors == null) return "Is building ka timetable add nahi hua";

        Calendar c = Calendar.getInstance();
        int today = c.get(Calendar.DAY_OF_WEEK);
        int now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);

        StringBuilder text = new StringBuilder();
        for (String[] floor : floors) {
            text.append(floor[0]).append("\n\n");
            for (int i = 1; i < floor.length; i++) {
                text.append(floor[i]).append("\n")
                        .append(roomStatus(building, floor[i], today, now)).append("\n\n");
            }
        }
        return text.toString().trim();
    }

    private static String roomStatus(String building, String room, int today, int now) {
        List<Object[]> list = new ArrayList<>();
        for (Object[] s : SLOTS)
            if (s[0].equals(building) && s[1].equals(room) && (int) s[3] == today) list.add(s);
        Collections.sort(list, (a, b) -> minutes(a[4]) - minutes(b[4]));

        String subject = null;
        int freeAt = 0;
        for (Object[] s : list) {
            int start = minutes(s[4]), end = minutes(s[5]);
            if (subject == null && start <= now && now < end) {
                subject = (String) s[2];
                freeAt = end;
            } else if (subject != null && start <= freeAt) {
                freeAt = Math.max(freeAt, end);
            } else if (subject == null && start > now) {
                return "🟢 Free now, " + s[2] + " at " + format(start);
            }
        }
        if (subject != null) return "🔴 " + subject + " in class, free at " + format(freeAt);
        return "🟢 Free, no more classes today";
    }

    private static int minutes(Object time) {
        String[] p = ((String) time).split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    private static String format(int m) {
        int h = m / 60;
        return String.format(Locale.US, "%d:%02d %s",
                h % 12 == 0 ? 12 : h % 12, m % 60, h < 12 ? "AM" : "PM");
    }
}