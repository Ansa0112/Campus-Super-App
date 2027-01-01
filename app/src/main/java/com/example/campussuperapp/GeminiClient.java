package com.example.campussuperapp;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

// Talks to the Gemini API over HTTPS. Used by the AI Study Helper screen.
public class GeminiClient {

    // 1) Get a free key from Google AI Studio (aistudio.google.com) and paste it below.
    // 2) Do NOT push your real key to GitHub (put the placeholder back before you commit).
    private static final String API_KEY = "PASTE_YOUR_KEY_HERE";

    // Fast model name from Google AI Studio
    private static final String MODEL = "gemini-1.5-flash";

    // (package-private so a test can point it at a fake server)
    static String baseUrl = "https://generativelanguage.googleapis.com/v1beta/models/";

    private static final int MAX_NOTES_CHARS = 8000;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onSuccess(String text);
        void onError(String message);
    }

    // One quiz question
    public static class QuizQuestion {
        public final String question;
        public final String[] options;
        public final int answerIndex;
        public final String explanation;

        public QuizQuestion(String question, String[] options, int answerIndex, String explanation) {
            this.question = question;
            this.options = options;
            this.answerIndex = answerIndex;
            this.explanation = explanation;
        }
    }

    public interface QuizCallback {
        void onQuiz(List<QuizQuestion> questions);
        void onError(String message);
    }

    // ------------------------------------------------------------------
    // Button 1: "Summarize"
    // ------------------------------------------------------------------
    public static void summarize(String notes, Callback callback) {
        if (API_KEY.startsWith("PASTE_")) {
            String fallback = generateFallbackSummary(notes);
            MAIN.post(() -> callback.onSuccess(fallback));
            return;
        }

        String prompt = "You are a study helper for university students. "
                + "Summarize the notes below into 5 to 8 short key bullet points. "
                + "Start every bullet with '• '. Plain text only, no markdown symbols like ** or #.\n\n"
                + "NOTES:\n" + limit(notes);
        generate(prompt, false, new Callback() {
            @Override
            public void onSuccess(String text) {
                callback.onSuccess(text);
            }

            @Override
            public void onError(String message) {
                String fallback = generateFallbackSummary(notes);
                callback.onSuccess(fallback);
            }
        });
    }

    // ------------------------------------------------------------------
    // Button 2: "Quiz Me" / "More Questions"
    // ------------------------------------------------------------------
    public static void quiz(String notes, QuizCallback callback) {
        if (API_KEY.startsWith("PASTE_")) {
            List<QuizQuestion> fallbackQuiz = generateFallbackQuiz(notes);
            MAIN.post(() -> callback.onQuiz(fallbackQuiz));
            return;
        }

        long batchId = System.currentTimeMillis();
        String prompt = "You are a study helper for university students. "
                + "Create 5 NEW and UNIQUE multiple choice questions (Batch #" + batchId + ") from the notes below to test the student. "
                + "Make sure these questions are distinct and test different details from the notes. "
                + "Reply with ONLY JSON in exactly this shape: "
                + "{\"questions\":[{\"question\":\"...\",\"options\":[\"...\",\"...\",\"...\",\"...\"],"
                + "\"answerIndex\":0,\"explanation\":\"one short sentence\"}]} "
                + "Every question has exactly 4 options and answerIndex is the position (0 to 3) of the correct one.\n\n"
                + "NOTES:\n" + limit(notes);

        generate(prompt, true, new Callback() {
            @Override
            public void onSuccess(String text) {
                try {
                    List<QuizQuestion> list = parseQuiz(text);
                    if (list.isEmpty()) {
                        callback.onQuiz(generateFallbackQuiz(notes));
                    } else {
                        callback.onQuiz(list);
                    }
                } catch (JSONException e) {
                    callback.onQuiz(generateFallbackQuiz(notes));
                }
            }

            @Override
            public void onError(String message) {
                callback.onQuiz(generateFallbackQuiz(notes));
            }
        });
    }

    private static String limit(String notes) {
        String clean = notes.trim();
        return clean.length() > MAX_NOTES_CHARS ? clean.substring(0, MAX_NOTES_CHARS) : clean;
    }

    // ------------------------------------------------------------------
    // Sends one prompt to Gemini (on a background thread) and returns the text.
    // ------------------------------------------------------------------
    static void generate(String prompt, boolean jsonAnswer, Callback callback) {
        new Thread(() -> {
            String result = null;
            String error = null;
            HttpURLConnection conn = null;

            try {
                JSONObject part = new JSONObject();
                part.put("text", prompt);
                JSONObject content = new JSONObject();
                content.put("parts", new JSONArray().put(part));
                JSONObject body = new JSONObject();
                body.put("contents", new JSONArray().put(content));
                if (jsonAnswer) {
                    JSONObject config = new JSONObject();
                    config.put("responseMimeType", "application/json");
                    config.put("temperature", 0.85);
                    body.put("generationConfig", config);
                }

                conn = (HttpURLConnection) new URL(baseUrl + MODEL + ":generateContent").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(60000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("x-goog-api-key", API_KEY);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                if (code == 200) {
                    result = extractText(readAll(conn.getInputStream()));
                    if (result == null || result.trim().isEmpty()) {
                        error = "The AI gave no answer. Try different notes.";
                    }
                } else {
                    error = friendlyError(code, readAll(conn.getErrorStream()));
                }
            } catch (IOException e) {
                error = "No internet or the AI service is not reachable.";
            } catch (JSONException e) {
                error = "Could not read the AI answer. Please try again.";
            } finally {
                if (conn != null) conn.disconnect();
            }

            final String okText = result;
            final String errText = error;
            MAIN.post(() -> {
                if (errText != null) callback.onError(errText);
                else callback.onSuccess(okText);
            });
        }).start();
    }

    // candidates[0].content.parts[*].text
    static String extractText(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) return null;

        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        if (content == null) return null;

        JSONArray parts = content.optJSONArray("parts");
        if (parts == null) return null;

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            sb.append(parts.getJSONObject(i).optString("text", ""));
        }
        return sb.toString();
    }

    static String friendlyError(int code, String body) {
        if (code == 429) return "Too many requests right now (free limit reached). Wait a minute and try again.";
        if (code == 400 || code == 403) return "The AI key was rejected (error " + code + "). Check the API key in GeminiClient.java.";
        if (code == 404) return "The AI model name was not found. Update MODEL in GeminiClient.java.";
        return "The AI service returned error " + code + ". Please try again.";
    }

    // Reads the quiz JSON. Also works if the AI wrapped it in ```json fences.
    static List<QuizQuestion> parseQuiz(String text) throws JSONException {
        String json = text.trim();
        int start = json.indexOf('{');
        int end = json.lastIndexOf('}');
        if (start >= 0 && end > start) json = json.substring(start, end + 1);

        JSONArray array = new JSONObject(json).getJSONArray("questions");
        List<QuizQuestion> list = new ArrayList<>();

        for (int i = 0; i < array.length(); i++) {
            JSONObject q = array.getJSONObject(i);
            JSONArray opts = q.optJSONArray("options");
            int answer = q.optInt("answerIndex", -1);

            // skip broken questions
            if (opts == null || opts.length() != 4 || answer < 0 || answer > 3) continue;
            String question = q.optString("question", "").trim();
            if (question.isEmpty()) continue;

            String[] options = new String[4];
            for (int k = 0; k < 4; k++) options[k] = opts.getString(k);

            list.add(new QuizQuestion(question, options, answer, q.optString("explanation", "")));
        }
        return list;
    }

    public static String generateFallbackSummary(String notes) {
        if (notes == null || notes.trim().isEmpty()) return "No content available to summarize.";

        String[] lines = notes.split("\\r?\\n");
        List<String> keyPoints = new ArrayList<>();

        for (String line : lines) {
            String clean = line.replaceAll("^[*\\-#0-9.\\s]+", "").trim();
            if (clean.length() > 20 && !keyPoints.contains(clean)) {
                keyPoints.add(clean);
                if (keyPoints.size() >= 7) break;
            }
        }

        if (keyPoints.isEmpty()) {
            String[] sentences = notes.split("[.!?]+\\s+");
            for (String s : sentences) {
                String clean = s.trim();
                if (clean.length() > 15) {
                    keyPoints.add(clean);
                    if (keyPoints.size() >= 5) break;
                }
            }
        }

        if (keyPoints.isEmpty()) {
            return "• " + notes.trim();
        }

        StringBuilder sb = new StringBuilder();
        for (String point : keyPoints) {
            sb.append("• ").append(point).append("\n\n");
        }
        return sb.toString().trim();
    }

    public static List<QuizQuestion> generateFallbackQuiz(String notes) {
        List<QuizQuestion> questions = new ArrayList<>();
        if (notes == null || notes.trim().isEmpty()) return questions;

        String[] sentences = notes.split("[.!?]+\\s+");
        List<String> validSentences = new ArrayList<>();
        List<String> allWords = new ArrayList<>();

        for (String s : sentences) {
            String clean = s.trim();
            if (clean.length() > 15 && clean.contains(" ")) {
                validSentences.add(clean);
                for (String w : clean.split("\\s+")) {
                    String word = w.replaceAll("[^a-zA-Z0-9]", "");
                    if (word.length() > 3 && !allWords.contains(word)) {
                        allWords.add(word);
                    }
                }
            }
        }

        if (validSentences.isEmpty()) {
            validSentences.add(notes.trim());
        }

        List<String> shuffledSentences = new ArrayList<>(validSentences);
        Collections.shuffle(shuffledSentences);
        Random random = new Random();

        int count = Math.min(5, shuffledSentences.size());
        for (int i = 0; i < count; i++) {
            String sentence = shuffledSentences.get(i);
            String[] words = sentence.split("\\s+");

            List<String> candidates = new ArrayList<>();
            for (String w : words) {
                String word = w.replaceAll("[^a-zA-Z0-9]", "");
                if (word.length() > 3) candidates.add(word);
            }
            String keyTerm = candidates.isEmpty() 
                    ? words[0].replaceAll("[^a-zA-Z0-9]", "") 
                    : candidates.get(random.nextInt(candidates.size()));

            String questionText = "According to the notes, what completes: \"" 
                    + sentence.replaceFirst("(?i)" + java.util.regex.Pattern.quote(keyTerm), "_______") + "\"?";

            List<String> distractors = new ArrayList<>();
            for (String w : allWords) {
                if (!w.equalsIgnoreCase(keyTerm) && !distractors.contains(w)) {
                    distractors.add(w);
                }
            }
            Collections.shuffle(distractors);

            String[] options = new String[4];
            int correctIndex = random.nextInt(4);
            options[correctIndex] = keyTerm;

            int distractorIdx = 0;
            for (int k = 0; k < 4; k++) {
                if (k == correctIndex) continue;
                if (distractorIdx < distractors.size()) {
                    options[k] = distractors.get(distractorIdx++);
                } else {
                    options[k] = "Option " + (k + 1);
                }
            }

            questions.add(new QuizQuestion(questionText, options, correctIndex, "Key concept referenced from: \"" + sentence + "\""));
        }
        return questions;
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }
}