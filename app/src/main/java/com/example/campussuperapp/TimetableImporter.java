package com.example.campussuperapp;

import android.content.Context;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One-time import of res/raw/rooms.csv and res/raw/timetable.csv into Firestore.
 *
 * Call it once, for example from an admin screen:
 *   TimetableImporter.importAll(this, FirebaseFirestore.getInstance(),
 *           msg -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
 *
 * Document ids are built from the row itself (day_slot_room), so running it
 * again simply overwrites the same documents and never creates duplicates.
 */
public class TimetableImporter {

    public interface Callback {
        void onDone(String message);
    }

    public static void importAll(Context context, FirebaseFirestore db, Callback callback) {
        final List<String[]> rooms;
        final List<String[]> classes;
        try {
            rooms = readCsv(context, R.raw.rooms, 5);
            classes = readCsv(context, R.raw.timetable, 7);
        } catch (Exception e) {
            callback.onDone("Could not read CSV files: " + e.getMessage());
            return;
        }

        BatchWriter writer = new BatchWriter(db);

        // rooms.csv -> roomId,name,type,block,floor
        for (String[] r : rooms) {
            Map<String, Object> data = new HashMap<>();
            data.put("name", r[1]);
            data.put("type", r[2]);
            data.put("block", r[3]);
            data.put("floor", r[4]);
            writer.set(db.collection("rooms").document(r[0]), data);
        }

        // timetable.csv -> day,slotId,roomId,course,section,teacher,department
        for (String[] c : classes) {
            String docId = c[0] + "_" + c[1] + "_" + c[2];
            Map<String, Object> data = new HashMap<>();
            data.put("day", c[0]);
            data.put("slotId", c[1]);
            data.put("roomId", c[2]);
            data.put("course", c[3]);
            data.put("section", c[4]);
            data.put("teacher", c[5]);
            data.put("department", c[6]);
            writer.set(db.collection("timetable").document(docId), data);
        }

        writer.commitAll()
            .addOnSuccessListener(v -> callback.onDone(
        "Imported " + rooms.size() + " rooms and " + classes.size() + " timetable rows."))
        .addOnFailureListener(e -> callback.onDone("Import failed: " + e.getMessage()));
    }

    private static List<String[]> readCsv(Context context, int resId, int minColumns) throws Exception {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                context.getResources().openRawResource(resId), StandardCharsets.UTF_8))) {
            String line;
            boolean isHeader = true;
            while ((line = br.readLine()) != null) {
                if (isHeader) {          // skip the first line (column names)
                    isHeader = false;
                    continue;
                }
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(",", -1);
                if (parts.length < minColumns) continue;
                for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
                rows.add(parts);
            }
        }
            return rows;
        }

    /** Firestore allows 500 writes per batch, so we commit in groups of 400. */
    private static class BatchWriter {
        private final FirebaseFirestore db;
        private WriteBatch batch;
        private int count = 0;
        private final List<Task<Void>> tasks = new ArrayList<>();

        BatchWriter(FirebaseFirestore db) {
            this.db = db;
            this.batch = db.batch();
        }

        void set(DocumentReference ref, Map<String, Object> data) {
            batch.set(ref, data);
            if (++count == 400) flush();
        }

        private void flush() {
            if (count > 0) {
                tasks.add(batch.commit());
                batch = db.batch();
                count = 0;
            }
        }

        Task<Void> commitAll() {
            flush();
            return Tasks.whenAll(tasks);
        }
    }
}