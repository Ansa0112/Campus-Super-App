package com.example.campussuperapp;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FacultyMakeupBookingActivity extends AppCompatActivity {

    private static final int DARK_BLUE = 0xFF1E3A8A;
    private static final int DISABLED_GRAY = 0xFF94A3B8;
    private static final int AVAILABLE_GREEN = 0xFF15803D;
    private static final int OCCUPIED_RED = 0xFFDC2626;

    private TextView tvDepartmentInfo, tvSummaryLabel;
    private Button btnSelectDate, btnRefreshRooms;
    private RadioGroup rgRoomType;
    private Spinner spinnerSlot;
    private RecyclerView rvRoomCards;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private String facultyUid = "";
    private String facultyDepartment = "";
    private boolean isFacultyVerified = false;

    private final Calendar calendar = Calendar.getInstance();
    private final List<RoomUiModel> displayedRooms = new ArrayList<>();
    private RoomUiAdapter adapter;

    private static final String[] SLOTS = {
            "08:30 - 09:45",
            "09:50 - 11:05",
            "11:10 - 12:25",
            "12:30 - 13:45",
            "13:50 - 15:05"
    };

    private static final int[] SLOT_END_MINUTES = {
            585, // 09:45
            665, // 11:05
            745, // 12:25
            825, // 13:45
            905  // 15:05
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_makeup_booking);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvDepartmentInfo = findViewById(R.id.tvDepartmentInfo);
        tvSummaryLabel = findViewById(R.id.tvSummaryLabel);
        btnSelectDate = findViewById(R.id.btnSelectDate);
        btnRefreshRooms = findViewById(R.id.btnRefreshRooms);
        rgRoomType = findViewById(R.id.rgRoomType);
        spinnerSlot = findViewById(R.id.spinnerSlot);
        rvRoomCards = findViewById(R.id.rvRoomCards);

        applyDarkBlueButtonStyle(btnSelectDate);
        applyDarkBlueButtonStyle(btnRefreshRooms);

        ArrayAdapter<String> slotAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, SLOTS);
        slotAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSlot.setAdapter(slotAdapter);

        rvRoomCards.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RoomUiAdapter(displayedRooms, this::bookRoom);
        rvRoomCards.setAdapter(adapter);

        updateDateText();
        btnRefreshRooms.setEnabled(false);

        btnSelectDate.setOnClickListener(v -> showCalendarDialog());
        btnRefreshRooms.setOnClickListener(v -> checkRooms());

        verifyFacultyAccess();


    }

    private void applyDarkBlueButtonStyle(Button button) {
        if (button != null) {
            button.setBackgroundTintList(ColorStateList.valueOf(DARK_BLUE));
            button.setTextColor(0xFFFFFFFF);
        }
    }

    // ---------------------------------------------------------------------
    // Faculty check (same as before)
    // ---------------------------------------------------------------------
    private void verifyFacultyAccess() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please log in as faculty first.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        facultyUid = currentUser.getUid();
        tvDepartmentInfo.setText("Verifying faculty account...");
        btnRefreshRooms.setEnabled(false);

        db.collection("Users").document(facultyUid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "Profile not found.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    String role = doc.getString("role");
                    String dept = doc.getString("department");

                    if (!"faculty".equalsIgnoreCase(role)) {
                        isFacultyVerified = false;
                        btnRefreshRooms.setEnabled(false);
                        tvDepartmentInfo.setText("Access Denied • Faculty Only");
                        Toast.makeText(this, "Only faculty members can book makeup rooms.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (dept == null || dept.trim().isEmpty()) {
                        isFacultyVerified = false;
                        btnRefreshRooms.setEnabled(false);
                        tvDepartmentInfo.setText("Department Missing • Contact Admin");
                        Toast.makeText(this, "No department assigned to your faculty account.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    facultyDepartment = dept.trim();
                    isFacultyVerified = true;
                    btnRefreshRooms.setEnabled(true);
                    tvDepartmentInfo.setText(facultyDepartment + " • Faculty");
                    tvSummaryLabel.setText("Choose date, room type and time slot, then tap Check Rooms");
                })
                .addOnFailureListener(e -> {
                    isFacultyVerified = false;
                    tvDepartmentInfo.setText("Could not verify faculty role");
                    Toast.makeText(this, "Error checking faculty profile.", Toast.LENGTH_SHORT).show();
                });
    }

    // ---------------------------------------------------------------------
    // Date / slot helpers
    // ---------------------------------------------------------------------
    private void showCalendarDialog() {
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateText();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void updateDateText() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault());
        btnSelectDate.setText(sdf.format(calendar.getTime()));
    }

    /** e.g. 2026-12-14 */
    private String getSelectedDateKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }

    /** e.g. Monday  (must match the "day" column in timetable.csv) */
    private String getSelectedDayName() {
        return new SimpleDateFormat("EEEE", Locale.US).format(calendar.getTime());
    }

    private String getSelectedRoomType() {
        return rgRoomType.getCheckedRadioButtonId() == R.id.rbLab ? "Lab" : "Theory";
    }

    private int getSelectedSlotIndex() {
        int pos = spinnerSlot.getSelectedItemPosition();
        return Math.max(0, Math.min(pos, SLOTS.length - 1));
    }

    /** slot 0 -> s1, slot 1 -> s2 ... (must match the "slotId" column in timetable.csv) */
    private String slotIdFor(int slotIndex) {
        return "s" + (slotIndex + 1);
    }

    private long getSelectedSlotEndMillis(int slotIndex) {
        Calendar endCal = (Calendar) calendar.clone();
        int endMins = SLOT_END_MINUTES[slotIndex];
        endCal.set(Calendar.HOUR_OF_DAY, endMins / 60);
        endCal.set(Calendar.MINUTE, endMins % 60);
        endCal.set(Calendar.SECOND, 0);
        endCal.set(Calendar.MILLISECOND, 0);
        return endCal.getTimeInMillis();
    }

    /** True if the chosen date and slot are already over. */
    private boolean isSlotPassed(int slotIndex) {
        return getSelectedSlotEndMillis(slotIndex) < System.currentTimeMillis();
    }

    // ---------------------------------------------------------------------
    // Check rooms: free = all rooms of this type - timetable classes - bookings
    // ---------------------------------------------------------------------
    private void checkRooms() {
        if (!isFacultyVerified) {
            Toast.makeText(this, "Faculty verification required.", Toast.LENGTH_SHORT).show();
            return;
        }

        int slotIdx = getSelectedSlotIndex();
        displayedRooms.clear();
        adapter.notifyDataSetChanged();

        if (isSlotPassed(slotIdx)) {
            tvSummaryLabel.setText("This time slot has already passed. Choose a later slot or date.");
            return;
        }

        final String roomType = getSelectedRoomType();
        final String dayName = getSelectedDayName();
        final String dateKey = getSelectedDateKey();
        final String slotId = slotIdFor(slotIdx);

        tvSummaryLabel.setText(facultyDepartment + " • " + roomType + " • " + dayName + " • " + SLOTS[slotIdx]);
        btnRefreshRooms.setEnabled(false);

        // 1) classes already in the weekly timetable (all departments)
        Task<QuerySnapshot> classTask = db.collection("timetable")
                .whereEqualTo("day", dayName)
                .whereEqualTo("slotId", slotId)
                .get();

        // 2) makeup bookings already made for this exact date
        Task<QuerySnapshot> bookingTask = db.collection("MakeupBookings")
                .whereEqualTo("date", dateKey)
                .whereEqualTo("slotId", slotId)
                .get();

        // 3) all rooms of the chosen type
        Task<QuerySnapshot> roomTask = db.collection("rooms")
                .whereEqualTo("type", roomType)
                .get();

        Tasks.whenAllSuccess(classTask, bookingTask, roomTask)
                .addOnSuccessListener(results -> {
                    btnRefreshRooms.setEnabled(true);

                    QuerySnapshot classes = (QuerySnapshot) results.get(0);
                    QuerySnapshot bookings = (QuerySnapshot) results.get(1);
                    QuerySnapshot rooms = (QuerySnapshot) results.get(2);

                    // roomId -> reason it is busy
                    Map<String, String> busy = new HashMap<>();
                    for (DocumentSnapshot d : classes) {
                        busy.put(d.getString("roomId"),
                                "Occupied • " + d.getString("course") + " (" + d.getString("section") + ")");
                    }
                    for (DocumentSnapshot d : bookings) {
                        String roomId = d.getString("roomId");
                        if (!busy.containsKey(roomId)) {
                            busy.put(roomId, "Occupied • Makeup booked (" + d.getString("department") + ")");
                        }
                    }

                    displayedRooms.clear();
                    for (DocumentSnapshot r : rooms) {
                        String name = r.getString("name");
                        String floor = r.getString("floor");
                        String title = (floor == null || floor.isEmpty()) ? name : name + " • " + floor;

                        String reason = busy.get(r.getId());
                        boolean free = reason == null;
                        displayedRooms.add(new RoomUiModel(r.getId(), title, free ? "Available" : reason, free));
                    }
                    Collections.sort(displayedRooms, (a, b) -> a.displayName.compareTo(b.displayName));
                    adapter.notifyDataSetChanged();

                    if (displayedRooms.isEmpty()) {
                        tvSummaryLabel.setText("No rooms found. Import rooms.csv first.");
                    }
                })
                .addOnFailureListener(e -> {
                    btnRefreshRooms.setEnabled(true);
                    Toast.makeText(this, "Could not load rooms: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // ---------------------------------------------------------------------
    // Book a free room (safe against two faculty booking at the same time)
    // ---------------------------------------------------------------------
    private void bookRoom(int position) {
        if (position < 0 || position >= displayedRooms.size()) return;
        RoomUiModel room = displayedRooms.get(position);

        if (!room.available) {
            Toast.makeText(this, room.displayName + " is already occupied.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isFacultyVerified || facultyUid.isEmpty() || facultyDepartment.isEmpty()) {
            Toast.makeText(this, "Faculty verification required before booking.", Toast.LENGTH_SHORT).show();
            return;
        }

        final int slotIdx = getSelectedSlotIndex();
        if (isSlotPassed(slotIdx)) {
            Toast.makeText(this, "This time slot has already passed.", Toast.LENGTH_SHORT).show();
            return;
        }

        final String dateKey = getSelectedDateKey();
        final String dayName = getSelectedDayName();
        final String slotId = slotIdFor(slotIdx);
        final String slotLabel = SLOTS[slotIdx];

        // The ids are built from the cell itself, so a cell can only exist once.
        final DocumentReference bookingRef = db.collection("MakeupBookings")
                .document(dateKey + "_" + slotId + "_" + room.roomId);
        final DocumentReference classRef = db.collection("timetable")
                .document(dayName + "_" + slotId + "_" + room.roomId);

        final Map<String, Object> bookingData = new HashMap<>();
        bookingData.put("bookedByUid", facultyUid);
        bookingData.put("department", facultyDepartment);
        bookingData.put("roomId", room.roomId);
        bookingData.put("roomLabel", room.displayName);
        bookingData.put("type", getSelectedRoomType());
        bookingData.put("date", dateKey);
        bookingData.put("slotId", slotId);
        bookingData.put("slotLabel", slotLabel);
        bookingData.put("endTimestamp", new Timestamp(new Date(getSelectedSlotEndMillis(slotIdx))));

        db.runTransaction(transaction -> {
                    // Re-check inside the transaction: class in timetable or already booked?
                    if (transaction.get(classRef).exists() || transaction.get(bookingRef).exists()) {
                        throw new FirebaseFirestoreException("Room already taken",
                                FirebaseFirestoreException.Code.ABORTED);
                    }
                    transaction.set(bookingRef, bookingData);
                    return null;
                })
                .addOnSuccessListener(v -> {
                    room.available = false;
                    room.statusText = "Booked by you (Makeup Class)";
                    adapter.notifyItemChanged(position);
                    Toast.makeText(this, "Booked " + room.displayName + " for " + slotLabel,
                            Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (e instanceof FirebaseFirestoreException
                            && ((FirebaseFirestoreException) e).getCode()
                            == FirebaseFirestoreException.Code.ABORTED) {
                        Toast.makeText(this, "Sorry, this room was just taken. Refreshing...",
                                Toast.LENGTH_LONG).show();
                        checkRooms();
                    } else {
                        Toast.makeText(this, "Failed to save booking.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ---------------------------------------------------------------------
    // List model + adapter
    // ---------------------------------------------------------------------
    public static class RoomUiModel {
        public final String roomId;
        public final String displayName;
        public String statusText;
        public boolean available;

        public RoomUiModel(String roomId, String displayName, String statusText, boolean available) {
            this.roomId = roomId;
            this.displayName = displayName;
            this.statusText = statusText;
            this.available = available;
        }
    }

    public interface OnRoomClick {
        void onRoomClick(int position);
    }

    public static class RoomUiAdapter extends RecyclerView.Adapter<RoomUiAdapter.Holder> {
        private final List<RoomUiModel> list;
        private final OnRoomClick listener;

        public RoomUiAdapter(List<RoomUiModel> list, OnRoomClick listener) {
            this.list = list;
            this.listener = listener;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_room_card, parent, false);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            RoomUiModel item = list.get(position);
            holder.tvRoomName.setText(item.displayName);
            holder.tvRoomSubInfo.setText(item.statusText);
            holder.btnActionBook.setEnabled(item.available);

            if (item.available) {
                holder.tvRoomSubInfo.setTextColor(AVAILABLE_GREEN);
                holder.btnActionBook.setText("Book");
                holder.btnActionBook.setBackgroundTintList(ColorStateList.valueOf(DARK_BLUE));
            } else {
                holder.tvRoomSubInfo.setTextColor(OCCUPIED_RED);
                holder.btnActionBook.setText("Occupied");
                holder.btnActionBook.setBackgroundTintList(ColorStateList.valueOf(DISABLED_GRAY));
            }

            holder.btnActionBook.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onRoomClick(pos);
                }
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            TextView tvRoomName, tvRoomSubInfo;
            Button btnActionBook;

            Holder(@NonNull View itemView) {
                super(itemView);
                tvRoomName = itemView.findViewById(R.id.tvRoomName);
                tvRoomSubInfo = itemView.findViewById(R.id.tvRoomSubInfo);
                btnActionBook = itemView.findViewById(R.id.btnActionBook);
            }
        }
    }
}