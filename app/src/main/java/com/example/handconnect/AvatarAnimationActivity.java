package com.example.handconnect;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AvatarAnimationActivity extends AppCompatActivity {

    private ImageView ivGestureDisplay;
    private TextView tvTamilDisplay, tvEnglishDisplay;
    private ImageButton btnSpeakTamil, btnBack;
    private MaterialButton btnAnimate;
    private android.widget.ProgressBar animationProgress;

    private Handler handler = new Handler(Looper.getMainLooper());
    private List<String> animationFrames = new ArrayList<>();
    private int currentFrameIndex = 0;
    private boolean isAnimating = false;

    private Map<String, String> charToImageMap = new HashMap<>();

    private TextToSpeech ttsTamil, ttsEnglish;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_avatar_animation);

        ivGestureDisplay = findViewById(R.id.ivGestureDisplay);
        tvTamilDisplay = findViewById(R.id.tvTamilDisplay);
        tvEnglishDisplay = findViewById(R.id.tvEnglishDisplay);
        btnSpeakTamil = findViewById(R.id.btnSpeakTamil);
        ImageButton btnSpeakEnglish = findViewById(R.id.btnSpeakEnglish);
        btnBack = findViewById(R.id.btnBack);
        btnAnimate = findViewById(R.id.btnAnimate);
        animationProgress = findViewById(R.id.animationProgress);

        btnBack.setOnClickListener(v -> finish());

        // Initialize TTS
        ttsTamil = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsTamil.setLanguage(new Locale("ta", "IN"));
            }
        });

        ttsEnglish = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsEnglish.setLanguage(Locale.US);
            }
        });

        btnSpeakTamil.setOnClickListener(v -> speak(tvTamilDisplay.getText().toString(), ttsTamil));
        btnSpeakEnglish.setOnClickListener(v -> speak(tvEnglishDisplay.getText().toString(), ttsEnglish));

        // Initialize the mapping from assets
        loadMappings();

        // Get text from Intent
        String tamilText = getIntent().getStringExtra("TAMIL_TEXT");
        String englishText = getIntent().getStringExtra("ENGLISH_TEXT");

        if (tamilText != null) {
            tvTamilDisplay.setText(tamilText);
        }
        if (englishText != null) {
            tvEnglishDisplay.setText(englishText);
        }

        if (tamilText != null && !tamilText.isEmpty()) {
            // Auto-start animation after a short delay
            new Handler(Looper.getMainLooper()).postDelayed(() -> startAnimation(tamilText), 500);
        }

        btnAnimate.setOnClickListener(v -> {
            if (isAnimating) {
                stopAnimation();
            } else {
                startAnimation(tvTamilDisplay.getText().toString());
            }
        });
    }

    private void speak(String text, TextToSpeech tts) {
        if (text != null && !text.isEmpty()) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    private void loadMappings() {
        try {
            String[] files = getAssets().list("gestures");
            if (files != null) {
                for (String file : files) {
                    if (file.endsWith(".jpg")) {
                        // Example: "32_Ka.jpg" -> key "Ka" or "236-Ṉa.jpg" -> "Ṉa"
                        int separatorIndex = file.indexOf("_");
                        if (separatorIndex == -1) separatorIndex = file.indexOf("-");
                        
                        if (separatorIndex != -1) {
                            String phonetic = file.substring(separatorIndex + 1, file.lastIndexOf("."));
                            charToImageMap.put(phonetic, file);
                        }
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void startAnimation(String text) {
        if (text == null || text.isEmpty()) return;

        animationFrames = breakdownTamilText(text);

        if (animationFrames.isEmpty()) {
            return;
        }

        isAnimating = true;
        currentFrameIndex = 0;
        btnAnimate.setVisibility(View.VISIBLE);
        btnAnimate.setText("Stop");
        
        animationProgress.setVisibility(View.VISIBLE);
        animationProgress.setMax(animationFrames.size());
        animationProgress.setProgress(0);
        
        playNextFrame();
    }

    private void stopAnimation() {
        isAnimating = false;
        handler.removeCallbacksAndMessages(null);
        ivGestureDisplay.setImageResource(R.drawable.logo);
        btnAnimate.setText("Replay");
        btnAnimate.setVisibility(View.VISIBLE);
        animationProgress.setVisibility(View.INVISIBLE);
    }

    private void playNextFrame() {
        if (!isAnimating || currentFrameIndex >= animationFrames.size()) {
            stopAnimation();
            return;
        }

        animationProgress.setProgress(currentFrameIndex + 1);

        String frame = animationFrames.get(currentFrameIndex);
        String fileName = findImageForPhonetic(frame);

        if (fileName != null) {
            try {
                InputStream is = getAssets().open("gestures/" + fileName);
                Drawable d = Drawable.createFromStream(is, null);
                ivGestureDisplay.setImageDrawable(d);
                is.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        currentFrameIndex++;
        // Increased speed to 500ms (0.5s) per frame for a smoother animated video feel
        handler.postDelayed(this::playNextFrame, 500);
    }

    private String findImageForPhonetic(String phonetic) {
        if (charToImageMap.containsKey(phonetic)) {
            return charToImageMap.get(phonetic);
        }
        for (Map.Entry<String, String> entry : charToImageMap.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(phonetic)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private List<String> breakdownTamilText(String text) {
        List<String> result = new ArrayList<>();
        Map<String, String> tamilToPhonetic = new HashMap<>();
        
        // Vowels
        tamilToPhonetic.put("அ", "a"); tamilToPhonetic.put("ஆ", "ā");
        tamilToPhonetic.put("இ", "i"); tamilToPhonetic.put("ஈ", "ī");
        tamilToPhonetic.put("உ", "u"); tamilToPhonetic.put("ஊ", "ū");
        tamilToPhonetic.put("எ", "e"); tamilToPhonetic.put("ஏ", "ē");
        tamilToPhonetic.put("ஐ", "ai"); tamilToPhonetic.put("ஒ", "o");
        tamilToPhonetic.put("ஓ", "ō"); tamilToPhonetic.put("ஔ", "au");
        tamilToPhonetic.put("ஃ", "ak");

        // Consonants
        String[] consonants = {"க", "ங", "ச", "ஞ", "ட", "ண", "த", "ந", "ப", "ம", "ய", "ர", "ல", "வ", "ழ", "ள", "ற", "ன"};
        String[] phonetics = {"K", "Ng", "S", "Ñ", "Ṭ", "Ṇ", "T", "N", "P", "M", "Y", "R", "L", "V", "Lzh", "Ḷ", "Ṟ", "Ṉ"};
        String[] vowelSigns = {"", "ா", "ி", "ீ", "ு", "ூ", "ெ", "ே", "ை", "ொ", "ோ", "ௌ"};
        String[] vowelPhonetics = {"a", "ā", "i", "ī", "u", "ū", "e", "ē", "ai", "o", "ō", "au"};

        for (int i = 0; i < consonants.length; i++) {
            tamilToPhonetic.put(consonants[i] + "்", phonetics[i].toLowerCase());
            for (int j = 0; j < vowelSigns.length; j++) {
                tamilToPhonetic.put(consonants[i] + vowelSigns[j], phonetics[i] + vowelPhonetics[j]);
            }
        }

        int i = 0;
        while (i < text.length()) {
            boolean matched = false;
            if (i + 1 < text.length()) {
                String sub = text.substring(i, i + 2);
                if (tamilToPhonetic.containsKey(sub)) {
                    result.add(tamilToPhonetic.get(sub));
                    i += 2;
                    matched = true;
                }
            }
            if (!matched) {
                String sub = text.substring(i, i + 1);
                if (tamilToPhonetic.containsKey(sub)) {
                    result.add(tamilToPhonetic.get(sub));
                } else if (!sub.trim().isEmpty()) {
                    result.add(sub);
                }
                i += 1;
            }
        }
        return result;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (ttsTamil != null) {
            ttsTamil.stop();
            ttsTamil.shutdown();
        }
        if (ttsEnglish != null) {
            ttsEnglish.stop();
            ttsEnglish.shutdown();
        }
    }
}