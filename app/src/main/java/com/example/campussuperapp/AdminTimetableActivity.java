package com.example.campussuperapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Admin-only screen. Loads res/raw/rooms.csv and res/raw/timetable.csv into Firestore.
 * Firestore rules allow writing rooms/timetable only for role == admin, so this
 * also checks the role here to show a clear message to non-admins.
 */
public class AdminTimetableActivity extends AppCompatActivity {

    private TextView tvStatus;
    private Button btnImport;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_timetable);

        tvStatus = findViewById(R.id.tvAdminStatus);
        btnImport = findViewById(R.id.btnImportTimetable);
        db = FirebaseFirestore.getInstance();

        btnImport.setEnabled(false);
        btnImport.setOnClickListener(v -> runImport());
        verifyAdmin();
    }

    private void verifyAdmin() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in as admin first.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        tvStatus.setText("Verifying admin account...");
        db.collection("Users").document(user.getUid()).get()
            .addOnSuccessListener(doc -> {
        String role = doc.getString("role");
        if ("admin".equalsIgnoreCase(role)) {
            btnImport.setEnabled(true);
            tvStatus.setText("Ready. Tap Import to load rooms.csv and timetable.csv.");
        } else {
            tvStatus.setText("Access denied • Admin only");
        }
    })
        .addOnFailureListener(e -> tvStatus.setText("Could not verify admin role"));
    }

    private void runImport() {
        btnImport.setEnabled(false);
        tvStatus.setText("Importing...");
        TimetableImporter.importAll(this, db, msg -> {
        tvStatus.setText(msg);
        btnImport.setEnabled(true);
    });
    }
}