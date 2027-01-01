package com.example.campussuperapp;

import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiStudyActivity extends AppCompatActivity {

    private static final int MAX_CHARS = 15000;

    private EditText etNotes;
    private TextView tvSelectedFile;
    private ImageButton btnClearFile;
    private TextView tvMessage;
    private TextView tvSummary;
    private TextView tvScore;
    private CardView cardSummary;
    private ProgressBar progress;
    private LinearLayout quizList;
    private Button btnSubmitQuiz;
    private LinearLayout quizActionContainer;
    private Button btnRetakeQuiz;
    private Button btnMoreQuestions;

    private final List<GeminiClient.QuizQuestion> currentQuestions = new ArrayList<>();
    private final List<RadioGroup> questionRadioGroups = new ArrayList<>();
    private final List<TextView> questionFeedbackViews = new ArrayList<>();

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String[]> pickFileLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;

                String fileName = queryDisplayName(uri);
                tvSelectedFile.setText("Selected: " + fileName);
                btnClearFile.setVisibility(View.VISIBLE);
                hideError();

                setLoading(true);
                ioExecutor.execute(() -> {
                    String extracted = extractTextFromUri(uri, fileName);
                    runOnUiThread(() -> {
                        setLoading(false);
                        if (extracted == null || extracted.trim().isEmpty()) {
                            showError("Could not extract text from this file. Make sure the file has readable text.");
                            return;
                        }
                        String capped = extracted.length() > MAX_CHARS
                                ? extracted.substring(0, MAX_CHARS)
                                : extracted;
                        etNotes.setText(capped);
                        runAiTask("summarize", capped);
                    });
                });
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_study);

        PDFBoxResourceLoader.init(getApplicationContext());

        ImageButton btnBack = findViewById(R.id.btnBack);
        Button btnPickFile = findViewById(R.id.btnPickFile);
        Button btnSummarize = findViewById(R.id.btnSummarize);
        Button btnQuiz = findViewById(R.id.btnQuiz);

        etNotes = findViewById(R.id.etNotes);
        tvSelectedFile = findViewById(R.id.tvSelectedFile);
        btnClearFile = findViewById(R.id.btnClearFile);
        tvMessage = findViewById(R.id.tvMessage);
        tvSummary = findViewById(R.id.tvSummary);
        tvScore = findViewById(R.id.tvScore);
        cardSummary = findViewById(R.id.cardSummary);
        progress = findViewById(R.id.progress);
        quizList = findViewById(R.id.quizList);

        btnSubmitQuiz = findViewById(R.id.btnSubmitQuiz);
        quizActionContainer = findViewById(R.id.quizActionContainer);
        btnRetakeQuiz = findViewById(R.id.btnRetakeQuiz);
        btnMoreQuestions = findViewById(R.id.btnMoreQuestions);

        btnBack.setOnClickListener(v -> finish());
        btnPickFile.setOnClickListener(v -> pickFileLauncher.launch(new String[]{"*/*"}));
        btnClearFile.setOnClickListener(v -> unselectFile());

        btnSummarize.setOnClickListener(v -> {
            String notes = etNotes.getText().toString().trim();
            if (notes.isEmpty()) {
                showError("Select a file or paste lecture notes first.");
                return;
            }
            runAiTask("summarize", notes);
        });

        btnQuiz.setOnClickListener(v -> {
            String notes = etNotes.getText().toString().trim();
            if (notes.isEmpty()) {
                showError("Select a file or paste lecture notes first.");
                return;
            }
            runAiTask("quiz", notes);
        });

        btnSubmitQuiz.setOnClickListener(v -> checkAndGradeQuiz());
        btnRetakeQuiz.setOnClickListener(v -> retakeQuiz());
        btnMoreQuestions.setOnClickListener(v -> {
            String notes = etNotes.getText().toString().trim();
            if (!notes.isEmpty()) {
                runAiTask("quiz", notes);
            }
        });
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return cursor.getString(idx);
            }
        } catch (Exception ignored) { }
        return "document";
    }

    private String extractTextFromUri(Uri uri, String fileName) {
        String lower = fileName != null ? fileName.toLowerCase() : "";
        if (lower.endsWith(".pdf")) {
            return extractTextFromPdf(uri);
        }
        return extractTextFromPlainText(uri);
    }

    private String extractTextFromPdf(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            PDDocument document = PDDocument.load(is);
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            document.close();
            if (text != null && !text.trim().isEmpty()) {
                return text;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return extractTextFromPlainText(uri);
    }

    private String extractTextFromPlainText(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void runAiTask(String mode, String notes) {
        hideError();
        setLoading(true);
        cardSummary.setVisibility(View.GONE);
        tvScore.setVisibility(View.GONE);
        btnSubmitQuiz.setVisibility(View.GONE);
        quizActionContainer.setVisibility(View.GONE);
        quizList.removeAllViews();

        if ("summarize".equals(mode)) {
            GeminiClient.summarize(notes, new GeminiClient.Callback() {
                @Override
                public void onSuccess(String text) {
                    setLoading(false);
                    if (text == null || text.trim().isEmpty()) {
                        showError("Could not generate summary.");
                        return;
                    }
                    tvSummary.setText(text.trim());
                    cardSummary.setVisibility(View.VISIBLE);
                }

                @Override
                public void onError(String message) {
                    setLoading(false);
                    showError(message);
                }
            });
        } else {
            GeminiClient.quiz(notes, new GeminiClient.QuizCallback() {
                @Override
                public void onQuiz(List<GeminiClient.QuizQuestion> questions) {
                    setLoading(false);
                    if (questions == null || questions.isEmpty()) {
                        showError("Could not generate quiz questions.");
                        return;
                    }
                    renderQuiz(questions);
                }

                @Override
                public void onError(String message) {
                    setLoading(false);
                    showError(message);
                }
            });
        }
    }

    private void renderQuiz(List<GeminiClient.QuizQuestion> questions) {
        currentQuestions.clear();
        currentQuestions.addAll(questions);
        questionRadioGroups.clear();
        questionFeedbackViews.clear();
        quizList.removeAllViews();

        tvScore.setText("Quiz (" + questions.size() + " Questions) — Select your answers below:");
        tvScore.setVisibility(View.VISIBLE);
        btnSubmitQuiz.setVisibility(View.VISIBLE);
        quizActionContainer.setVisibility(View.GONE);

        for (int i = 0; i < questions.size(); i++) {
            GeminiClient.QuizQuestion q = questions.get(i);

            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.setMargins(0, 0, 0, 24);
            card.setLayoutParams(cardParams);
            card.setRadius(32f);
            card.setCardElevation(0f);
            card.setCardBackgroundColor(0xFFFFFFFF);

            LinearLayout container = new LinearLayout(this);
            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(36, 36, 36, 36);

            // Question Header
            TextView tvQ = new TextView(this);
            tvQ.setText("Q" + (i + 1) + ". " + q.question);
            tvQ.setTextColor(0xFF0F172A);
            tvQ.setTextSize(15f);
            tvQ.setTypeface(null, Typeface.BOLD);
            tvQ.setPadding(0, 0, 0, 16);
            container.addView(tvQ);

            // RadioGroup for Options
            RadioGroup rg = new RadioGroup(this);
            rg.setOrientation(RadioGroup.VERTICAL);

            for (int k = 0; k < q.options.length; k++) {
                RadioButton rb = new RadioButton(this);
                rb.setId(k);
                rb.setText((char) ('A' + k) + ") " + q.options[k]);
                rb.setTextColor(0xFF334155);
                rb.setTextSize(14f);
                rb.setPadding(16, 16, 16, 16);
                rg.addView(rb);
            }
            container.addView(rg);
            questionRadioGroups.add(rg);

            // Feedback TextView (hidden until submitted)
            TextView tvFeedback = new TextView(this);
            tvFeedback.setVisibility(View.GONE);
            tvFeedback.setTextSize(13f);
            tvFeedback.setPadding(24, 20, 24, 20);
            container.addView(tvFeedback);
            questionFeedbackViews.add(tvFeedback);

            card.addView(container);
            quizList.addView(card);
        }
    }

    private void checkAndGradeQuiz() {
        if (currentQuestions.isEmpty()) return;

        int total = currentQuestions.size();
        int score = 0;

        for (int i = 0; i < total; i++) {
            GeminiClient.QuizQuestion q = currentQuestions.get(i);
            RadioGroup rg = questionRadioGroups.get(i);
            TextView tvFeedback = questionFeedbackViews.get(i);
            int selectedId = rg.getCheckedRadioButtonId();

            // Disable further selection after submission
            for (int k = 0; k < rg.getChildCount(); k++) {
                rg.getChildAt(k).setEnabled(false);
            }

            if (selectedId == q.answerIndex) {
                score++;
                RadioButton rb = (RadioButton) rg.getChildAt(q.answerIndex);
                if (rb != null) {
                    rb.setTextColor(0xFF15803D);
                    rb.setText("✓ " + rb.getText());
                }
                tvFeedback.setText("✓ Correct! " + (q.explanation != null ? q.explanation : ""));
                tvFeedback.setTextColor(0xFF15803D);
                tvFeedback.setBackgroundColor(0xFFDCFCE7);
            } else if (selectedId != -1) {
                RadioButton selectedRb = (RadioButton) rg.getChildAt(selectedId);
                if (selectedRb != null) {
                    selectedRb.setTextColor(0xFFDC2626);
                    selectedRb.setText("✗ " + selectedRb.getText());
                }
                RadioButton correctRb = (RadioButton) rg.getChildAt(q.answerIndex);
                if (correctRb != null) {
                    correctRb.setTextColor(0xFF15803D);
                    correctRb.setText("✓ " + correctRb.getText());
                }
                String exp = (q.explanation != null && !q.explanation.isEmpty()) ? "\nExplanation: " + q.explanation : "";
                tvFeedback.setText("✗ Incorrect. Correct answer: (" + (char) ('A' + q.answerIndex) + ")" + exp);
                tvFeedback.setTextColor(0xFF991B1B);
                tvFeedback.setBackgroundColor(0xFFFEE2E2);
            } else {
                RadioButton correctRb = (RadioButton) rg.getChildAt(q.answerIndex);
                if (correctRb != null) {
                    correctRb.setTextColor(0xFF15803D);
                    correctRb.setText("✓ " + correctRb.getText());
                }
                String exp = (q.explanation != null && !q.explanation.isEmpty()) ? "\nExplanation: " + q.explanation : "";
                tvFeedback.setText("Skipped. Correct answer is (" + (char) ('A' + q.answerIndex) + ")" + exp);
                tvFeedback.setTextColor(0xFF475569);
                tvFeedback.setBackgroundColor(0xFFF1F5F9);
            }
            tvFeedback.setVisibility(View.VISIBLE);
        }

        int percent = (int) Math.round((double) score / total * 100);
        tvScore.setText("🎉 Quiz Score: " + score + " / " + total + " (" + percent + "%)");
        tvScore.setVisibility(View.VISIBLE);

        btnSubmitQuiz.setVisibility(View.GONE);
        quizActionContainer.setVisibility(View.VISIBLE);
    }

    private void retakeQuiz() {
        if (!currentQuestions.isEmpty()) {
            renderQuiz(new ArrayList<>(currentQuestions));
        }
    }

    private void unselectFile() {
        tvSelectedFile.setText("No file selected");
        btnClearFile.setVisibility(View.GONE);
        etNotes.setText("");
        hideError();
        cardSummary.setVisibility(View.GONE);
        tvScore.setVisibility(View.GONE);
        btnSubmitQuiz.setVisibility(View.GONE);
        quizActionContainer.setVisibility(View.GONE);
        quizList.removeAllViews();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(String msg) {
        tvMessage.setText(msg);
        tvMessage.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvMessage.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ioExecutor.shutdownNow();
    }
}