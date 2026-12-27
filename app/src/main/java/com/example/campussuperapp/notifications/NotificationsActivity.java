package com.example.campussuperapp.notifications;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campussuperapp.R;
import com.example.campussuperapp.common.UiUtils;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private NotificationAdapter adapter;
    private ListenerRegistration registration;
    private ProgressBar progressBar;
    private View layoutEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        UiUtils.padForSystemBars(findViewById(R.id.header), true, false);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        progressBar = findViewById(R.id.progressBar);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);

        adapter = new NotificationAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        progressBar.setVisibility(View.VISIBLE);
        registration = NotificationRepository.listen(new NotificationRepository.ListListener() {
            @Override public void onData(@NonNull List<NotificationItem> list) {
                if (isFinishing() || isDestroyed()) return;
                progressBar.setVisibility(View.GONE);
                adapter.setData(list);
                layoutEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override public void onError(@NonNull String message) {
                if (isFinishing() || isDestroyed()) return;
                progressBar.setVisibility(View.GONE);
                UiUtils.toast(NotificationsActivity.this, message);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (registration != null) {
            registration.remove();
        }
    }
}
