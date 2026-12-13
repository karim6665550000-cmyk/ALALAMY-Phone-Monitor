package com.alalamy.phonemonitor;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;

class AIPage extends Page {
    private static final int REQUEST_SPEECH = 731;
    // Replace this with the HTTPS URL of the deployed backend before the final connected build.
    private static final String API_URL = "https://YOUR-SERVICE/api/chat";
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean soundEnabled = true;
    private LinearLayout messages;
    private EditText input;
    private TextView soundButton;
    private boolean ttsReady;

    AIPage(MainActivity activity) {
        super(activity);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        build();
        tts = new TextToSpeech(activity, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("ar", "EG"));
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                        && result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(activity);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        v.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        return v;
    }

    private void build() {
        TextView heading = text("ALALAMY AI", 23, Ui.BLUE, true);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading, ui.spaced(8, 3));

        TextView subtitle = text("مساعدك الذكي • باللهجة المصرية", 13, Ui.MUTED, false);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, ui.spaced(0, 15));

        LinearLayout orb = ui.column();
        orb.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable glow = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(8, 66, 105), Color.rgb(45, 25, 95)});
        glow.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        glow.setStroke(ui.dp(3), Ui.BLUE);
        orb.setBackground(glow);
        TextView orbText = text("AI", 34, Color.WHITE, true);
        orbText.setGravity(Gravity.CENTER);
        orb.addView(orbText, new LinearLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams orbParams = new LinearLayout.LayoutParams(ui.dp(104), ui.dp(104));
        orbParams.gravity = Gravity.CENTER_HORIZONTAL;
        orbParams.bottomMargin = ui.dp(12);
        root.addView(orb, orbParams);

        TextView status = text("الاتصال الذكي جاهز بعد إعداد عنوان الخادم", 12, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(ui.dp(8), ui.dp(5), ui.dp(8), ui.dp(12));
        root.addView(status);

        messages = ui.column();
        messages.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        messages.setBackground(ui.rounded(Ui.CARD, 16));
        TextView welcome = text("أهلاً بيك! أنا مساعد العالمي. تقدر تكتب سؤالك أو تستخدم الإملاء الصوتي.\n\nتنبيه: دي نسخة واجهة تجريبية، ولسه مش متصلة بخدمة ذكاء اصطناعي على الإنترنت.", 14, Ui.INK, false);
        welcome.setLineSpacing(ui.dp(4), 1.0f);
        messages.addView(welcome);
        root.addView(messages, ui.spaced(0, 12));

        input = new EditText(activity);
        input.setSingleLine(false);
        input.setMinLines(2);
        input.setMaxLines(4);
        input.setTextSize(14);
        input.setTextColor(Ui.INK);
        input.setHintTextColor(Ui.MUTED);
        input.setHint("اكتب رسالتك هنا...");
        input.setPadding(ui.dp(13), ui.dp(10), ui.dp(13), ui.dp(10));
        input.setBackground(ui.rounded(Color.rgb(17, 28, 49), 14));
        root.addView(input, ui.spaced(0, 8));

        LinearLayout controls = new LinearLayout(activity);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        Button send = ui.button("إرسال", () -> sendMessage());
        Button mic = ui.button("🎙 إملاء صوتي", Color.rgb(91, 63, 190), () -> startSpeech());
        controls.addView(send, new LinearLayout.LayoutParams(0, ui.dp(52), 1));
        controls.addView(mic, new LinearLayout.LayoutParams(0, ui.dp(52), 1));
        root.addView(controls, ui.spaced(0, 6));

        soundButton = text("🔊 قراءة الردود: مفعّلة", 13, Ui.BLUE, true);
        soundButton.setGravity(Gravity.CENTER);
        soundButton.setPadding(ui.dp(8), ui.dp(12), ui.dp(8), ui.dp(12));
        soundButton.setOnClickListener(v -> {
            soundEnabled = !soundEnabled;
            soundButton.setText(soundEnabled ? "🔊 قراءة الردود: مفعّلة" : "🔇 قراءة الردود: متوقفة");
        });
        root.addView(soundButton);
    }

    private void sendMessage() {
        String value = input.getText().toString().trim();
        if (value.isEmpty()) return;
        append("أنت: " + value, Ui.BLUE);
        input.setText("");

        if (API_URL.contains("YOUR-SERVICE")) {
            String notice = "واجهة الاتصال اتجهزت، لكن لازم ننشر الخادم ونضيف عنوانه الحقيقي قبل ما المساعد يقدر يرد عبر الإنترنت.";
            append("العالمي AI: " + notice, Ui.MUTED);
            return;
        }

        append("العالمي AI: جاري الاتصال بالإنترنت...", Ui.MUTED);
        NETWORK.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(API_URL).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(45000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");

                JSONObject payload = new JSONObject();
                payload.put("message", value);
                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }

                int status = connection.getResponseCode();
                InputStream stream = status >= 200 && status < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseText = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) responseText.append(line);
                    }
                }
                JSONObject result = new JSONObject(responseText.toString());
                if (status < 200 || status >= 300) {
                    throw new IllegalStateException(result.optString("error", "تعذر الاتصال بالخادم."));
                }
                String reply = result.optString("reply", "").trim();
                if (reply.isEmpty()) throw new IllegalStateException("وصل رد فارغ من الخادم.");
                mainHandler.post(() -> {
                    append("العالمي AI: " + reply, Ui.INK);
                    speak(reply);
                });
            } catch (Exception error) {
                String message = error.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = "تعذر الاتصال. تأكد من الإنترنت وإعداد الخادم.";
                }
                final String errorMessage = message;
                mainHandler.post(() -> append("العالمي AI: " + errorMessage, Ui.RED));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void append(String value, int color) {
        TextView line = text(value, 13, color, false);
        line.setLineSpacing(ui.dp(3), 1.0f);
        line.setPadding(0, ui.dp(5), 0, ui.dp(9));
        messages.addView(line);
    }

    private void startSpeech() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "اتكلم بالمصري...");
        try {
            activity.startActivityForResult(intent, REQUEST_SPEECH);
        } catch (Exception e) {
            append("الإملاء الصوتي غير متاح على الجهاز حالياً.", Ui.RED);
        }
    }

    void onSpeechResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_SPEECH || resultCode != android.app.Activity.RESULT_OK || data == null) return;
        ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (results != null && !results.isEmpty()) {
            input.setText(results.get(0));
            input.setSelection(input.length());
        }
    }

    private void speak(String value) {
        if (soundEnabled && ttsReady && tts != null) {
            tts.setSpeechRate(0.92f);
            tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "alalamy-ai-reply");
        }
    }

    @Override void show() { }

    @Override void hide() {
        if (tts != null) tts.stop();
    }

    void release() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }
}
