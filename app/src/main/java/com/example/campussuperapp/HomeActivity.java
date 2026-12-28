package com.example.campussuperapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.campussuperapp.announcements.AnnouncementsActivity;
import com.example.campussuperapp.events.EventsActivity;
import com.example.campussuperapp.notifications.NotificationsActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class HomeActivity extends AppCompatActivity {

    private HomeFeed feed;          // real announcements + events from Firestore
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        feed = new HomeFeed(this);

        // Keyboard khulne par bottom bar chhupao, band hone par wapas dikhao
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            findViewById(R.id.bottomNavigation)
                    .setVisibility(imeVisible ? View.GONE : View.VISIBLE);
            return insets;
        });

        // "?" button -> Contact Us fragment
        findViewById(R.id.btnHelp).setOnClickListener(v -> openFragment(new ContactFragment()));

        // Emergency button -> Emergency fragment
        findViewById(R.id.btnEmergency).setOnClickListener(v -> openFragment(new EmergencyFragment()));

        // Upar wala Map button -> Campus map fragment
        findViewById(R.id.btnMap).setOnClickListener(v -> openMap());

        // 1. Verify HomeActivity successfully loaded
        Toast.makeText(this, "HomeActivity Loaded!", Toast.LENGTH_SHORT).show();

        // Click listeners for Quick Access items & See All
        View btnEvents = findViewById(R.id.btnEvents);
        if (btnEvents != null) {
            btnEvents.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, EventsActivity.class)));
        }

        // Role based buttons: faculty see "Book Makeup Room", students see "Help & FAQs".
        // Both start hidden (see activity_home.xml) and are shown once we know the role.
        View btnMakeupBooking = findViewById(R.id.btnMakeupBooking);
        if (btnMakeupBooking != null) {
            btnMakeupBooking.setOnClickListener(v ->
                    startActivity(new Intent(HomeActivity.this, FacultyMakeupBookingActivity.class)));
        }

        View btnFaq = findViewById(R.id.btnFaq);
        if (btnFaq != null) {
            btnFaq.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, FaqActivity.class)));
        }

        showButtonsForRole(btnMakeupBooking, btnFaq);

        View tvSeeAllEvents = findViewById(R.id.tvSeeAllEvents);
        if (tvSeeAllEvents != null) {
            tvSeeAllEvents.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, EventsActivity.class)));
        }

        View tvSeeAllAnnouncements = findViewById(R.id.tvSeeAllAnnouncements);
        if (tvSeeAllAnnouncements != null) {
            tvSeeAllAnnouncements.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, AnnouncementsActivity.class)));
        }

        View btnReport = findViewById(R.id.btnReport);
        if (btnReport != null) {
            btnReport.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ComplaintsActivity.class)));
        }

        View btnNotification = findViewById(R.id.btnNotification);
        if (btnNotification != null) {
            btnNotification.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, NotificationsActivity.class)));
        }

        // 2. Find Bottom Navigation View safely
        BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);

        if (bottomNavigation == null) {
            Toast.makeText(this, "ERROR: bottomNavigation is NULL!", Toast.LENGTH_LONG).show();
            Log.e("NavError", "bottomNavigation not found in activity_home.xml!");
            return;
        }

        bottomNav = bottomNavigation;

        // Fragment se back karne par bar mein wapas Home selected ho jaye
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
                bottomNavigation.getMenu().findItem(R.id.nav_home).setChecked(true);
            }
        });

        // 3. Set Item Selected Listener
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                // Koi fragment khula ho (Map, Contact, Emergency) to band karke Home dikhao
                getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
                return true;
            }

            if (itemId == R.id.nav_events) {
                startActivity(new Intent(HomeActivity.this, EventsActivity.class));
                return true;
            }

            if (itemId == R.id.nav_timetable) {
                startActivity(new Intent(HomeActivity.this, TimetableActivity.class));
                return true;
            }

            if (itemId == R.id.nav_issues) {
                startActivity(new Intent(HomeActivity.this, ComplaintsActivity.class));
                return true;
            }

            if (itemId == R.id.nav_profile) {
                Toast.makeText(HomeActivity.this, "Opening Profile...", Toast.LENGTH_SHORT).show();

                // Fetch the current user's role dynamically from Firestore to open the correct profile activity
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if (currentUser != null) {
                    String uid = currentUser.getUid();
                    FirebaseFirestore.getInstance().collection("Users").document(uid)
                            .get()
                            .addOnSuccessListener(documentSnapshot -> {
                                Intent intent;
                                if (documentSnapshot.exists()) {
                                    String role = documentSnapshot.getString("role");

                                    if ("Faculty".equals(role)) {
                                        intent = new Intent(HomeActivity.this, FacultyProfileActivity.class);
                                    } else if ("Admin".equals(role)) {
                                        intent = new Intent(HomeActivity.this, AdminProfileActivity.class);
                                    } else {
                                        // Default fallback to Student Profile
                                        intent = new Intent(HomeActivity.this, StudentProfileActivity.class);
                                    }
                                } else {
                                    // Fallback if document doesn't exist yet
                                    intent = new Intent(HomeActivity.this, StudentProfileActivity.class);
                                }
                                startActivity(intent);
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(HomeActivity.this, "Error checking user role: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                // Fallback intent on error
                                startActivity(new Intent(HomeActivity.this, StudentProfileActivity.class));
                            });
                } else {
                    Toast.makeText(HomeActivity.this, "No active session found.", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (feed != null) feed.start();      // start live Firestore listeners
    }

    @Override
    protected void onResume() {
        super.onResume();
        // after coming back from Events / Issues / Profile, highlight "Home" again
        if (bottomNav != null && getSupportFragmentManager().getBackStackEntryCount() == 0) {
            bottomNav.getMenu().findItem(R.id.nav_home).setChecked(true);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (feed != null) feed.stop();       // stop listeners -> no wasted reads / leaks
    }

    // Faculty: Book Makeup Room only. Students: Help & FAQs only. Admin: neither.
    private void showButtonsForRole(View btnMakeupBooking, View btnFaq) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            if (btnFaq != null) btnFaq.setVisibility(View.VISIBLE);   // not signed in: treat as student
            return;
        }

        FirebaseFirestore.getInstance().collection("Users").document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    String role = doc.exists() ? doc.getString("role") : null;
                    boolean isFaculty = "Faculty".equalsIgnoreCase(role);
                    boolean isAdmin = "Admin".equalsIgnoreCase(role);

                    Toast.makeText(this, "Role: " + role, Toast.LENGTH_SHORT).show();   // remove later

                    if (btnMakeupBooking != null) {
                        btnMakeupBooking.setVisibility(isFaculty ? View.VISIBLE : View.GONE);
                    }
                    if (btnFaq != null) {
                        btnFaq.setVisibility(!isFaculty && !isAdmin ? View.VISIBLE : View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Role check failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    if (btnFaq != null) btnFaq.setVisibility(View.VISIBLE);
                });
    }

    // Map ek hi baar khule (dono buttons baar baar dabane par stack na bane)
    private void openMap() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (current instanceof CampusMapFragment) return;
        openFragment(new CampusMapFragment());
    }

    private void openFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }
}