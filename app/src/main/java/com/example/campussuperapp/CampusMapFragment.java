package com.example.campussuperapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class CampusMapFragment extends Fragment {

    // campus_map image size (pixels)
    private static final float IMG_W = 688f;
    private static final float IMG_H = 1110f;

    private static CampusMapView.Spot spot(String name, float x, float y) {
        return new CampusMapView.Spot(name, x / IMG_W, y / IMG_H);
    }

    private static final List<CampusMapView.Spot> SPOTS = Arrays.asList(
            spot("IT & SE", 407, 598),
            spot("Parking", 394, 268),
            spot("Media Common Room", 204, 381),
            spot("Masjid", 480, 428),
            spot("Boys Gate", 512, 463),
            spot("Basketball Court", 303, 487),
            spot("Outdoor Cafe", 253, 585),
            spot("Accounts & Finance", 380, 648),
            spot("Admin Office", 598, 690),
            spot("Library", 452, 774),
            spot("Exams Cell", 338, 815),
            spot("Indoor Cafe", 448, 840),
            spot("Account Officer", 605, 830),
            spot("Administration Block", 527, 850),
            spot("Girls Gate", 624, 891)
    );

    private CampusMapView mapView;
    private EditText etSearch;
    private ListView lvResults;
    private View cardResults;
    private ArrayAdapter<String> adapter;
    private final List<String> shown = new ArrayList<>();
    private boolean ignoreText = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_campus_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Header color goes behind the status bar
        View header = view.findViewById(R.id.header);
        int topPadding = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), topPadding + bars.top,
                    v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        mapView = view.findViewById(R.id.campusMap);
        etSearch = view.findViewById(R.id.etSearch);
        lvResults = view.findViewById(R.id.lvResults);
        cardResults = view.findViewById(R.id.cardResults);

        Bitmap bmp = BitmapFactory.decodeResource(getResources(), R.drawable.campus_map);
        mapView.setMapBitmap(bmp);
        mapView.setSpots(SPOTS);

        mapView.setOnSpotClickListener(s -> {
            showName(s.name);
            showRooms(s.name);
        });

        setupSearch(view);
    }

    private void setupSearch(View root) {
        adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, shown);
        lvResults.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (!ignoreText) filter(s.toString());
            }
        });

        etSearch.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) filter(etSearch.getText().toString());
            else cardResults.setVisibility(View.GONE);
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (!shown.isEmpty()) {
                selectByName(shown.get(0));
            } else {
                Toast.makeText(requireContext(), "Place not found", Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        lvResults.setOnItemClickListener((parent, v, position, id) ->
                selectByName(shown.get(position)));

        root.findViewById(R.id.btnClearSearch).setOnClickListener(v -> {
            etSearch.setText("");
            etSearch.requestFocus();
            mapView.selectSpot(null, false);
        });
    }

    private void filter(String q) {
        String query = q.trim().toLowerCase(Locale.ROOT);

        shown.clear();
        for (CampusMapView.Spot s : SPOTS) {
            if (s.name.toLowerCase(Locale.ROOT).contains(query)) shown.add(s.name);
        }
        adapter.notifyDataSetChanged();

        if (shown.isEmpty() || (query.isEmpty() && !etSearch.hasFocus())) {
            cardResults.setVisibility(View.GONE);
            return;
        }
        ViewGroup.LayoutParams lp = lvResults.getLayoutParams();
        lp.height = dp(48) * Math.min(shown.size(), 5);
        lvResults.setLayoutParams(lp);
        cardResults.setVisibility(View.VISIBLE);
    }

    private void selectByName(String name) {
        showName(name);
        for (CampusMapView.Spot s : SPOTS) {
            if (s.name.equals(name)) {
                mapView.selectSpot(s, true);
                break;
            }
        }
        showRooms(name);
    }

    private void showName(String name) {
        ignoreText = true;
        etSearch.setText(name);
        etSearch.setSelection(name.length());
        ignoreText = false;

        etSearch.clearFocus();
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        cardResults.setVisibility(View.GONE);
    }

    // Popup only for places that have room data
    private void showRooms(String building) {
        String data = RoomSchedule.statusFor(building);
        if (data.startsWith("Is building")) return;

        View dialog = getLayoutInflater().inflate(R.layout.dialog_rooms, null);
        LinearLayout list = dialog.findViewById(R.id.roomList);
        list.removeAllViews();

        for (String block : data.split("\n\n")) {
            String[] parts = block.split("\n", 2);
            View row = getLayoutInflater().inflate(R.layout.item_room, list, false);
            TextView room = row.findViewById(R.id.tvRoom);
            TextView status = row.findViewById(R.id.tvStatus);
            room.setText(parts[0]);

            if (parts.length < 2) { // floor heading
                room.setTextSize(18);
                status.setVisibility(View.GONE);
            } else {
                boolean busy = parts[1].startsWith("🔴");
                status.setText(parts[1].replace("🔴 ", "").replace("🟢 ", ""));
                status.setTextColor(Color.parseColor(busy ? "#791F1F" : "#27500A"));
                status.setBackgroundColor(Color.parseColor(busy ? "#FCEBEB" : "#EAF3DE"));
            }
            list.addView(row);
        }

        ((TextView) dialog.findViewById(R.id.tvBuilding)).setText(building);

        AlertDialog popup = new AlertDialog.Builder(requireContext())
                .setView(dialog)
                .create();
        dialog.findViewById(R.id.btnClose).setOnClickListener(v -> popup.dismiss());
        popup.show();

        if (popup.getWindow() != null) {
            popup.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}