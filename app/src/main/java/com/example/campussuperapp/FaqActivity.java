package com.example.campussuperapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

// Help & FAQs screen. The questions and answers all come from the campus server over the socket:
//   FAQ_LIST       -> list of questions
//   FAQ_GET|id     -> answer of one question
//   FAQ_ASK|text   -> best answer for a typed question
public class FaqActivity extends AppCompatActivity {

    private LinearLayout faqList;
    private TextView tvStatus, tvAnswer;
    private EditText etAsk;
    private MaterialButton btnAsk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_faq);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        faqList = findViewById(R.id.faqList);
        tvStatus = findViewById(R.id.tvStatus);
        tvAnswer = findViewById(R.id.tvAnswer);
        etAsk = findViewById(R.id.etAsk);
        btnAsk = findViewById(R.id.btnAsk);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnAsk.setOnClickListener(v -> askServer());

        loadFaqs();
    }

    // ---------------------------------------------------------------
    // 1. Ask the server for the list of questions
    // ---------------------------------------------------------------
    private void loadFaqs() {
        tvStatus.setText("Loading from campus server...");
        tvStatus.setOnClickListener(null);
        tvStatus.setVisibility(View.VISIBLE);
        faqList.removeAllViews();

        CampusSocket.request("FAQ_LIST", reply -> {
        if (isFinishing()) return;

        if (reply == null) {
            tvStatus.setText("Campus server not reachable. Tap here to try again.");
            tvStatus.setOnClickListener(v -> loadFaqs());
            return;
        }
        if (!reply.startsWith("OK")) {
            tvStatus.setText("Could not load the FAQs. Tap here to try again.");
            tvStatus.setOnClickListener(v -> loadFaqs());
            return;
        }

        tvStatus.setVisibility(View.GONE);

        // reply looks like: OK|1#Question one|2#Question two|...
        String[] parts = reply.split("\\|");
        for (int i = 1; i < parts.length; i++) {
        String[] idAndQuestion = parts[i].split("#", 2);
        if (idAndQuestion.length == 2) {
            addQuestionRow(idAndQuestion[0], idAndQuestion[1]);
        }
    }
    });
    }

    // ---------------------------------------------------------------
    // 2. One tappable row per question. Tapping asks the server for its answer.
    // ---------------------------------------------------------------
    private void addQuestionRow(String id, String question) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_faq, faqList, false);
        TextView tvQuestion = row.findViewById(R.id.tvQuestion);
        TextView tvToggle = row.findViewById(R.id.tvToggle);
        TextView tvAnswerRow = row.findViewById(R.id.tvAnswerRow);

        tvQuestion.setText(question);

        row.setOnClickListener(v -> {
        // Already open -> close it
        if (tvAnswerRow.getVisibility() == View.VISIBLE) {
            tvAnswerRow.setVisibility(View.GONE);
            tvToggle.setText("+");
            return;
        }

        // Already downloaded once -> just show it again
        if (tvAnswerRow.getText().length() > 0) {
            tvAnswerRow.setVisibility(View.VISIBLE);
            tvToggle.setText("-");
            return;
        }

        // First time -> ask the server
        tvToggle.setText("...");
        CampusSocket.request("FAQ_GET|" + id, reply -> {
        if (isFinishing()) return;

        if (reply != null && reply.startsWith("OK|")) {
            tvAnswerRow.setText(reply.substring(3));
            tvAnswerRow.setVisibility(View.VISIBLE);
            tvToggle.setText("-");
        } else {
            tvToggle.setText("+");
            Toast.makeText(this,
                reply == null ? "Campus server not reachable" : "Could not get the answer",
            Toast.LENGTH_SHORT).show();
        }
    });
    });

        faqList.addView(row);
    }

    // ---------------------------------------------------------------
    // 3. The user types a question, the server finds the best answer
    // ---------------------------------------------------------------
    private void askServer() {
        String text = etAsk.getText().toString().trim();
        if (text.isEmpty()) {
            etAsk.setError("Type your question first");
            etAsk.requestFocus();
            return;
        }

        btnAsk.setEnabled(false);
        tvAnswer.setVisibility(View.GONE);

        CampusSocket.request("FAQ_ASK|" + CampusSocket.clean(text), reply -> {
        if (isFinishing()) return;
        btnAsk.setEnabled(true);

        if (reply == null) {
            tvAnswer.setText("Campus server not reachable. Please check that you are on the campus Wi-Fi and try again.");
        } else if (reply.startsWith("OK|")) {
            tvAnswer.setText(reply.substring(3));
        } else {
            tvAnswer.setText("Something went wrong. Please try again.");
        }
        tvAnswer.setVisibility(View.VISIBLE);
    });
    }
}