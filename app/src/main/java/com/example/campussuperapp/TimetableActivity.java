package com.example.campussuperapp;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class TimetableActivity extends AppCompatActivity {

    private LinearLayout containerDayChips;
    private Button btnUploadTimetable;
    private TextView tvHeaderSubtitle;
    private Button btnChangeDepartment;

    private ScrollView layoutDepartmentSelector;
    private LinearLayout layoutTimetableContent;
    private TableLayout tableGridMatrix;
    private TextView tvActiveDayBanner;

    private View cardDeptEng, cardDeptArts, cardDeptPsych, cardDeptAvn, cardDeptBiz, cardDeptEngl;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private ListenerRegistration timetableListener;

    private boolean isAdmin = false;
    private String selectedDepartmentFilter = ""; // Starts empty to prompt department selection
    private String selectedDayFilter = "All Days";

    private final String[] departments = new String[]{
            "Engineering & IT",
            "Arts and Media",
            "Psychology",
            "Aviation",
            "Business & Management",
            "English"
    };

    private final String[] uploadDepartments = departments;

    private final String[] semesters = new String[]{
            "Semester 1", "Semester 2", "Semester 3", "Semester 4",
            "Semester 5", "Semester 6", "Semester 7", "Semester 8"
    };

    private final String[] filterDays = new String[]{
            "All Days", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };

    private final String[] dayShortNames = new String[]{
            "All Days", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    };

    private final String[] daysOfWeek = new String[]{
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };

    private final String[] gridTimeSlots = new String[]{
            "08:30 - 09:45",
            "09:50 - 11:05",
            "11:10 - 12:25",
            "12:30 - 13:45",
            "13:50 - 15:05"
    };

    private final String[] gridVenues = new String[]{
            "LH 22", "LH 20", "LH 14",
            "LH 23", "LH 24", "LH 25", "LH 26", "LH 27", "LH 28",
            "LH 42", "LH 43", "LH 44", "LH 52",
            "DLD Lab", "FYP Lab 1", "FYP Lab 2",
            "Prog. Lab - I", "Prog. Lab - II",
            "System Lab - I", "System Lab - II", "General Lab - VI"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable);

        ImageView ivBack = findViewById(R.id.ivBack);
        if (ivBack != null) {
            ivBack.setOnClickListener(v -> {
                if (layoutTimetableContent != null && layoutTimetableContent.getVisibility() == View.VISIBLE) {
                    showDepartmentSelectionView();
                } else {
                    finish();
                }
            });
        }

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (layoutTimetableContent != null && layoutTimetableContent.getVisibility() == View.VISIBLE) {
                    showDepartmentSelectionView();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        layoutDepartmentSelector = findViewById(R.id.layoutDepartmentSelector);
        layoutTimetableContent = findViewById(R.id.layoutTimetableContent);
        tableGridMatrix = findViewById(R.id.tableGridMatrix);
        tvActiveDayBanner = findViewById(R.id.tvActiveDayBanner);

        containerDayChips = findViewById(R.id.containerDayChips);
        btnUploadTimetable = findViewById(R.id.btnUploadTimetable);
        tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle);
        btnChangeDepartment = findViewById(R.id.btnChangeDepartment);

        cardDeptEng = findViewById(R.id.cardDeptEng);
        cardDeptArts = findViewById(R.id.cardDeptArts);
        cardDeptPsych = findViewById(R.id.cardDeptPsych);
        cardDeptAvn = findViewById(R.id.cardDeptAvn);
        cardDeptBiz = findViewById(R.id.cardDeptBiz);
        cardDeptEngl = findViewById(R.id.cardDeptEngl);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        setupDepartmentCardClicks();
        setupDayCalendarBar();
        checkAdminRoleAndLoadStats();

        if (btnUploadTimetable != null) {
            btnUploadTimetable.setOnClickListener(v -> showUploadDialog(null, null, null, selectedDepartmentFilter));
        }

        if (btnChangeDepartment != null) {
            btnChangeDepartment.setOnClickListener(v -> showDepartmentSelectionView());
        }

        showDepartmentSelectionView();
    }

    private void setupDepartmentCardClicks() {
        if (cardDeptEng != null) cardDeptEng.setOnClickListener(v -> selectDepartment("Engineering & IT"));
        if (cardDeptArts != null) cardDeptArts.setOnClickListener(v -> selectDepartment("Arts and Media"));
        if (cardDeptPsych != null) cardDeptPsych.setOnClickListener(v -> selectDepartment("Psychology"));
        if (cardDeptAvn != null) cardDeptAvn.setOnClickListener(v -> selectDepartment("Aviation"));
        if (cardDeptBiz != null) cardDeptBiz.setOnClickListener(v -> selectDepartment("Business & Management"));
        if (cardDeptEngl != null) cardDeptEngl.setOnClickListener(v -> selectDepartment("English"));
    }

    private void selectDepartment(String department) {
        selectedDepartmentFilter = department;
        if (layoutDepartmentSelector != null) layoutDepartmentSelector.setVisibility(View.GONE);
        if (layoutTimetableContent != null) layoutTimetableContent.setVisibility(View.VISIBLE);
        if (btnChangeDepartment != null) btnChangeDepartment.setVisibility(View.VISIBLE);
        if (tvHeaderSubtitle != null) {
            tvHeaderSubtitle.setText("Department: " + selectedDepartmentFilter);
        }
        listenToTimetables();
    }

    private void showDepartmentSelectionView() {
        selectedDepartmentFilter = "";
        if (layoutDepartmentSelector != null) layoutDepartmentSelector.setVisibility(View.VISIBLE);
        if (layoutTimetableContent != null) layoutTimetableContent.setVisibility(View.GONE);
        if (btnChangeDepartment != null) btnChangeDepartment.setVisibility(View.GONE);
        if (tvHeaderSubtitle != null) {
            tvHeaderSubtitle.setText("Select your department to view schedule matrix");
        }
        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }
    }

    private void setupDayCalendarBar() {
        if (containerDayChips == null) return;
        containerDayChips.removeAllViews();

        for (int idx = 0; idx < filterDays.length; idx++) {
            final String fullDay = filterDays[idx];
            final String shortDay = dayShortNames[idx];

            TextView chip = new TextView(this);
            chip.setText(shortDay);
            chip.setTextSize(13);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(dp(4), 0, dp(4), 0);
            chip.setLayoutParams(params);

            GradientDrawable chipBg = new GradientDrawable();
            chipBg.setCornerRadius(dp(20));

            if (fullDay.equalsIgnoreCase(selectedDayFilter)) {
                chipBg.setColor(Color.parseColor("#1E295B"));
                chip.setTextColor(Color.WHITE);
                chip.setTypeface(null, Typeface.BOLD);
            } else {
                chipBg.setColor(Color.WHITE);
                chipBg.setStroke(dp(1), Color.parseColor("#CBD5E1"));
                chip.setTextColor(Color.parseColor("#475569"));
                chip.setTypeface(null, Typeface.NORMAL);
            }

            chip.setBackground(chipBg);
            chip.setClickable(true);
            chip.setFocusable(true);

            chip.setOnClickListener(v -> {
                selectedDayFilter = fullDay;
                setupDayCalendarBar();
                listenToTimetables();
            });

            containerDayChips.addView(chip);
        }
    }

    private void checkAdminRoleAndLoadStats() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            String uid = currentUser.getUid();
            String email = currentUser.getEmail();

            if (email != null && email.toLowerCase().contains("admin")) {
                isAdmin = true;
                if (btnUploadTimetable != null) {
                    btnUploadTimetable.setVisibility(View.VISIBLE);
                }
            }

            db.collection("Users").document(uid)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String role = documentSnapshot.getString("role");
                            String userRole = documentSnapshot.getString("userRole");

                            if ("Admin".equalsIgnoreCase(role) || "Admin".equalsIgnoreCase(userRole)) {
                                isAdmin = true;
                                if (btnUploadTimetable != null) {
                                    btnUploadTimetable.setVisibility(View.VISIBLE);
                                }
                            }
                        }
                    })
                    .addOnFailureListener(e -> {});
        }
    }

    private void listenToTimetables() {
        if (timetableListener != null) {
            timetableListener.remove();
        }

        if (tvActiveDayBanner != null) {
            tvActiveDayBanner.setText(selectedDayFilter + " - " + (selectedDepartmentFilter.isEmpty() ? "All Departments" : selectedDepartmentFilter) + " Schedule");
        }

        if (selectedDepartmentFilter.isEmpty()) return;

        timetableListener = db.collection("timetables")
                .addSnapshotListener((querySnapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(TimetableActivity.this, "Notice: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        renderGridMatrix(new HashMap<>());
                        return;
                    }

                    Map<String, DocumentSnapshot> gridDocMap = new HashMap<>();

                    if (querySnapshot != null && !querySnapshot.isEmpty()) {
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            String dept = doc.getString("department");
                            String day = doc.getString("day");
                            String room = doc.getString("room");
                            String timeSlot = doc.getString("timeSlot");

                            // Filter strictly by Selected Department
                            if (dept != null && !dept.equalsIgnoreCase(selectedDepartmentFilter)) {
                                continue;
                            }

                            // Filter by Day
                            if (!"All Days".equalsIgnoreCase(selectedDayFilter)
                                    && day != null && !day.equalsIgnoreCase(selectedDayFilter)) {
                                continue;
                            }

                            if (room != null && timeSlot != null) {
                                String key = matchGridKey(room, timeSlot);
                                gridDocMap.put(key, doc);
                            }
                        }
                    }

                    renderGridMatrix(gridDocMap);
                });
    }

    private String matchGridKey(String room, String timeSlot) {
        String normRoom = normalizeSlot(room);
        String normSlot = normalizeSlot(timeSlot);

        String matchedVenue = normRoom;
        for (String v : gridVenues) {
            String normV = normalizeSlot(v);
            if (normV.equals(normRoom) || normRoom.contains(normV) || normV.contains(normRoom)) {
                matchedVenue = normV;
                break;
            }
        }

        String matchedSlot = normSlot;
        for (String s : gridTimeSlots) {
            String normS = normalizeSlot(s);
            if (normS.equals(normSlot) || normSlot.contains(normS)) {
                matchedSlot = normS;
                break;
            }
        }

        return matchedVenue + "_" + matchedSlot;
    }

    private void renderGridMatrix(Map<String, DocumentSnapshot> gridDocMap) {
        if (tableGridMatrix == null) return;
        tableGridMatrix.removeAllViews();

        TableRow headerRow = new TableRow(this);
        headerRow.setBackgroundColor(Color.parseColor("#1E295B"));

        TextView tvVenueHeader = createGridCell("Venue", dp(100), dp(46), Color.parseColor("#1E295B"), Color.WHITE, true, 12);
        headerRow.addView(tvVenueHeader);

        for (String slot : gridTimeSlots) {
            TextView tvSlotHeader = createGridCell(slot, dp(135), dp(46), Color.parseColor("#1E295B"), Color.WHITE, true, 12);
            headerRow.addView(tvSlotHeader);
        }

        tableGridMatrix.addView(headerRow);

        for (String venue : gridVenues) {
            TableRow row = new TableRow(this);
            row.setBackgroundColor(Color.parseColor("#CBD5E1"));

            TextView tvVenue = createGridCell(venue, dp(100), dp(72), Color.parseColor("#F8FAFC"), Color.parseColor("#1E295B"), true, 12);
            row.addView(tvVenue);

            for (String slot : gridTimeSlots) {
                String key = normalizeSlot(venue) + "_" + normalizeSlot(slot);
                DocumentSnapshot doc = gridDocMap.get(key);

                LinearLayout cellLayout = new LinearLayout(this);
                cellLayout.setOrientation(LinearLayout.VERTICAL);
                cellLayout.setGravity(Gravity.CENTER);
                cellLayout.setPadding(dp(6), dp(6), dp(6), dp(6));

                TableRow.LayoutParams cellParams = new TableRow.LayoutParams(dp(135), dp(72));
                cellParams.setMargins(dp(1), dp(1), dp(1), dp(1));
                cellLayout.setLayoutParams(cellParams);

                if (doc != null) {
                    cellLayout.setBackgroundColor(Color.parseColor("#FFFBEB"));

                    String subject = getValue(doc, "subject", "Subject");
                    String dept = getValue(doc, "department", "Dept");
                    String semester = getValue(doc, "semester", "");
                    String section = getValue(doc, "section", "");
                    String instructor = getValue(doc, "instructor", "Faculty");
                    String docId = doc.getId();

                    TextView tvSubject = new TextView(this);
                    tvSubject.setText(subject);
                    tvSubject.setTextSize(11);
                    tvSubject.setTextColor(Color.parseColor("#0F172A"));
                    tvSubject.setTypeface(null, Typeface.BOLD);
                    tvSubject.setGravity(Gravity.CENTER);
                    tvSubject.setSingleLine(true);

                    String sectionDisplay = (!section.isEmpty() ? section : dept) + (!semester.isEmpty() ? " (" + semester + ")" : "");
                    TextView tvSection = new TextView(this);
                    tvSection.setText(sectionDisplay);
                    tvSection.setTextSize(11);
                    tvSection.setTextColor(Color.parseColor("#1D4ED8"));
                    tvSection.setTypeface(null, Typeface.BOLD);
                    tvSection.setGravity(Gravity.CENTER);
                    tvSection.setSingleLine(true);

                    TextView tvInstructor = new TextView(this);
                    tvInstructor.setText(instructor);
                    tvInstructor.setTextSize(10);
                    tvInstructor.setTextColor(Color.parseColor("#475569"));
                    tvInstructor.setGravity(Gravity.CENTER);
                    tvInstructor.setSingleLine(true);

                    cellLayout.addView(tvSubject);
                    cellLayout.addView(tvSection);
                    cellLayout.addView(tvInstructor);

                    cellLayout.setClickable(true);
                    cellLayout.setFocusable(true);
                    if (isAdmin) {
                        cellLayout.setOnClickListener(v -> showUploadDialog(
                                docId,
                                subject,
                                venue,
                                slot,
                                selectedDayFilter,
                                dept,
                                semester,
                                section,
                                instructor
                        ));
                    } else {
                        cellLayout.setOnClickListener(v -> showSlotOptionsDialog(docId, subject, dept, semester, section, venue, slot, instructor));
                    }
                } else {
                    cellLayout.setBackgroundColor(Color.WHITE);

                    if (isAdmin) {
                        TextView tvPlus = new TextView(this);
                        tvPlus.setText("+");
                        tvPlus.setTextSize(16);
                        tvPlus.setTextColor(Color.parseColor("#94A3B8"));
                        tvPlus.setGravity(Gravity.CENTER);
                        cellLayout.addView(tvPlus);

                        cellLayout.setClickable(true);
                        cellLayout.setFocusable(true);
                        cellLayout.setOnClickListener(v -> showUploadDialog(
                                venue,
                                slot,
                                selectedDayFilter,
                                selectedDepartmentFilter
                        ));
                    }
                }

                row.addView(cellLayout);
            }

            tableGridMatrix.addView(row);
        }
    }

    private TextView createGridCell(String text, int width, int height, int bgColor, int textColor, boolean bold, int textSize) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(textSize);
        tv.setTextColor(textColor);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundColor(bgColor);

        TableRow.LayoutParams params = new TableRow.LayoutParams(width, height);
        params.setMargins(dp(1), dp(1), dp(1), dp(1));
        tv.setLayoutParams(params);

        if (bold) {
            tv.setTypeface(null, Typeface.BOLD);
        }
        return tv;
    }

    private void showSlotOptionsDialog(String docId, String subject, String dept, String semester, String section, String venue, String timeSlot, String instructor) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(subject + " (" + (!section.isEmpty() ? section : dept) + ")")
                .setMessage("Semester: " + (semester.isEmpty() ? "N/A" : semester) + "\nVenue: " + venue + "\nTime: " + timeSlot + "\nInstructor: " + instructor)
                .setPositiveButton("Close", null);

        if (isAdmin) {
            builder.setNegativeButton("Delete Slot", (dialog, which) -> {
                if (auth.getCurrentUser() == null) {
                    auth.signInAnonymously().addOnCompleteListener(task -> deleteTimetableSlot(docId));
                } else {
                    deleteTimetableSlot(docId);
                }
            });
        }

        builder.show();
    }

    private void deleteTimetableSlot(String docId) {
        db.collection("timetables").document(docId).delete()
                .addOnSuccessListener(aVoid -> Toast.makeText(TimetableActivity.this, "Slot deleted successfully!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(TimetableActivity.this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private String normalizeSlot(String slot) {
        if (slot == null) return "";
        return slot.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
    }

    private void showUploadDialog(String prefilledRoom, String prefilledTimeSlot, String prefilledDay, String prefilledDept) {
        showUploadDialog(null, null, prefilledRoom, prefilledTimeSlot, prefilledDay, prefilledDept, null, null, null);
    }

    private void showUploadDialog(
            String docId,
            String prefilledSubject,
            String prefilledRoom,
            String prefilledTimeSlot,
            String prefilledDay,
            String prefilledDept,
            String prefilledSemester,
            String prefilledSection,
            String prefilledInstructor
    ) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_upload_timetable, null);

        TextView tvTitle = dialogView.findViewById(R.id.tvTtDialogTitle);
        EditText etSubject = dialogView.findViewById(R.id.etTtSubject);
        Spinner spDept = dialogView.findViewById(R.id.spTtDepartment);
        Spinner spSemester = dialogView.findViewById(R.id.spTtSemester);
        EditText etSection = dialogView.findViewById(R.id.etTtSection);
        Spinner spDay = dialogView.findViewById(R.id.spTtDay);
        Spinner spTimeSlot = dialogView.findViewById(R.id.spTtTimeSlot);
        Spinner spRoom = dialogView.findViewById(R.id.spTtRoom);
        EditText etInstructor = dialogView.findViewById(R.id.etTtInstructor);
        Button btnSave = dialogView.findViewById(R.id.btnSaveTtEntry);
        Button btnDelete = dialogView.findViewById(R.id.btnDeleteTtEntry);

        boolean isEditing = (docId != null && !docId.isEmpty());

        if (tvTitle != null) {
            tvTitle.setText(isEditing ? "Edit Timetable Slot" : "Add Timetable Slot");
        }
        if (btnSave != null) {
            btnSave.setText(isEditing ? "Update Timetable Slot" : "Upload Timetable Slot");
        }

        if (isEditing && prefilledSubject != null) {
            etSubject.setText(prefilledSubject);
        }

        if (isEditing && prefilledSection != null) {
            etSection.setText(prefilledSection);
        }

        if (isEditing && prefilledInstructor != null && !"N/A".equalsIgnoreCase(prefilledInstructor)) {
            etInstructor.setText(prefilledInstructor);
        }

        // Populate Spinners
        ArrayAdapter<String> deptAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, uploadDepartments);
        deptAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spDept.setAdapter(deptAdapter);

        if (prefilledDept != null && !prefilledDept.isEmpty()) {
            for (int i = 0; i < uploadDepartments.length; i++) {
                if (uploadDepartments[i].equalsIgnoreCase(prefilledDept)) {
                    spDept.setSelection(i);
                    break;
                }
            }
        } else if (!selectedDepartmentFilter.isEmpty()) {
            for (int i = 0; i < uploadDepartments.length; i++) {
                if (uploadDepartments[i].equalsIgnoreCase(selectedDepartmentFilter)) {
                    spDept.setSelection(i);
                    break;
                }
            }
        }

        ArrayAdapter<String> semAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, semesters);
        semAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spSemester.setAdapter(semAdapter);

        if (prefilledSemester != null && !prefilledSemester.isEmpty()) {
            for (int i = 0; i < semesters.length; i++) {
                if (semesters[i].equalsIgnoreCase(prefilledSemester)) {
                    spSemester.setSelection(i);
                    break;
                }
            }
        }

        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, daysOfWeek);
        dayAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spDay.setAdapter(dayAdapter);

        if (prefilledDay != null && !"All Days".equalsIgnoreCase(prefilledDay)) {
            for (int i = 0; i < daysOfWeek.length; i++) {
                if (daysOfWeek[i].equalsIgnoreCase(prefilledDay)) {
                    spDay.setSelection(i);
                    break;
                }
            }
        }

        ArrayAdapter<String> roomAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, gridVenues);
        roomAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spRoom.setAdapter(roomAdapter);

        if (prefilledRoom != null && !prefilledRoom.isEmpty()) {
            for (int i = 0; i < gridVenues.length; i++) {
                if (gridVenues[i].equalsIgnoreCase(prefilledRoom)) {
                    spRoom.setSelection(i);
                    break;
                }
            }
        }

        ArrayAdapter<String> slotAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, gridTimeSlots);
        slotAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spTimeSlot.setAdapter(slotAdapter);

        if (prefilledTimeSlot != null && !prefilledTimeSlot.isEmpty()) {
            for (int i = 0; i < gridTimeSlots.length; i++) {
                if (gridTimeSlots[i].equalsIgnoreCase(prefilledTimeSlot)) {
                    spTimeSlot.setSelection(i);
                    break;
                }
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        if (isEditing && btnDelete != null) {
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Delete Timetable Slot")
                    .setMessage("Are you sure you want to remove this timetable entry?")
                    .setPositiveButton("Delete", (d, which) -> {
                        dialog.dismiss();
                        if (auth.getCurrentUser() == null) {
                            auth.signInAnonymously().addOnCompleteListener(task -> deleteTimetableSlot(docId));
                        } else {
                            deleteTimetableSlot(docId);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show());
        }

        btnSave.setOnClickListener(v -> {
            String subject = etSubject.getText().toString().trim();
            String section = etSection.getText().toString().trim();
            String instructor = etInstructor.getText().toString().trim();

            if (!TimeTableValidation.isValidSubject(subject)) {
                etSubject.setError("Enter subject name");
                etSubject.requestFocus();
                return;
            }

            if (section.isEmpty()) {
                etSection.setError("Enter section / code (e.g. SE-5C)");
                etSection.requestFocus();
                return;
            }

            String room = gridVenues[spRoom.getSelectedItemPosition()];
            String timeSlot = gridTimeSlots[spTimeSlot.getSelectedItemPosition()];
            String dept = uploadDepartments[spDept.getSelectedItemPosition()];
            String semester = semesters[spSemester.getSelectedItemPosition()];
            String day = daysOfWeek[spDay.getSelectedItemPosition()];

            btnSave.setEnabled(false);

            if (auth.getCurrentUser() == null) {
                auth.signInAnonymously().addOnCompleteListener(task -> {
                    saveTimetableEntry(docId, subject, dept, semester, section, day, timeSlot, room, instructor, dialog, btnSave);
                });
            } else {
                saveTimetableEntry(docId, subject, dept, semester, section, day, timeSlot, room, instructor, dialog, btnSave);
            }
        });

        dialog.show();
    }

    private void saveTimetableEntry(
            String docId,
            String subject,
            String dept,
            String semester,
            String section,
            String day,
            String timeSlot,
            String room,
            String instructor,
            AlertDialog dialog,
            Button btnSave
    ) {
        FirebaseUser user = auth.getCurrentUser();
        String uid = user != null ? user.getUid() : "admin_uid";

        Map<String, Object> entry = new HashMap<>();
        entry.put("userId", uid);
        entry.put("createdBy", uid);
        entry.put("subject", subject);
        entry.put("department", dept);
        entry.put("semester", semester);
        entry.put("section", section);
        entry.put("day", day);
        entry.put("timeSlot", timeSlot);
        entry.put("room", room);
        entry.put(
                "instructor",
                TimeTableValidation.getInstructorOrDefault(instructor)
        );
        entry.put("uploadedByRole", "Admin");
        entry.put("createdAt", FieldValue.serverTimestamp());

        if (docId != null && !docId.isEmpty()) {
            db.collection("timetables").document(docId)
                    .set(entry, SetOptions.merge())
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(TimetableActivity.this, "Slot updated successfully!", Toast.LENGTH_SHORT).show();
                        selectedDayFilter = day;
                        setupDayCalendarBar();
                        if (dialog != null && dialog.isShowing()) {
                            dialog.dismiss();
                        }
                    })
                    .addOnFailureListener(e -> {
                        btnSave.setEnabled(true);
                        Toast.makeText(TimetableActivity.this, "Update error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        } else {
            db.collection("timetables")
                    .add(entry)
                    .addOnSuccessListener(documentReference -> {
                        Toast.makeText(TimetableActivity.this, "Timetable slot uploaded!", Toast.LENGTH_SHORT).show();
                        selectedDayFilter = day;
                        setupDayCalendarBar();
                        if (dialog != null && dialog.isShowing()) {
                            dialog.dismiss();
                        }
                    })
                    .addOnFailureListener(e -> {
                        btnSave.setEnabled(true);
                        Toast.makeText(TimetableActivity.this, "Upload error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }

    private String getValue(DocumentSnapshot doc, String field, String defaultValue) {
        String val = doc.getString(field);
        return val != null && !val.trim().isEmpty() ? val : defaultValue;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timetableListener != null) {
            timetableListener.remove();
        }
    }
}
