package com.example.handconnect;

import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.languageid.LanguageIdentifier;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.Locale;

public class TextInputActivity extends AppCompatActivity {

    EditText etInput;
    Button btnTranslate;
    MaterialButton btnShowAnimation;

    TextView tvTamil;
    TextView tvEnglish;

    ImageButton btnSpeakTamil;
    ImageButton btnSpeakEnglish;

    ImageView btnBack;

    LanguageIdentifier languageIdentifier;

    Translator translator;

    TextToSpeech ttsTamil;
    TextToSpeech ttsEnglish;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_input);

        etInput = findViewById(R.id.etInput);
        btnTranslate = findViewById(R.id.btnTranslate);
        btnShowAnimation = findViewById(R.id.btnShowAnimation);

        tvTamil = findViewById(R.id.tvTamil);
        tvEnglish = findViewById(R.id.tvEnglish);

        btnSpeakTamil = findViewById(R.id.btnSpeakTamil);
        btnSpeakEnglish = findViewById(R.id.btnSpeakEnglish);

        btnBack = findViewById(R.id.btnBack);

        languageIdentifier = LanguageIdentification.getClient();

        // Tamil Text To Speech
        ttsTamil = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsTamil.setLanguage(new Locale("ta", "IN"));
            }
        });

        // English Text To Speech
        ttsEnglish = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsEnglish.setLanguage(Locale.US);
            }
        });

        btnBack.setOnClickListener(v -> finish());

        btnTranslate.setOnClickListener(v -> {

            String input = etInput.getText().toString().trim();

            if (input.isEmpty()) {
                etInput.setError("Enter text");
                return;
            }

            languageIdentifier.identifyLanguage(input)
                    .addOnSuccessListener(languageCode -> {

                        String sourceLanguage;
                        String targetLanguage;

                        if ("en".equals(languageCode)) {

                            sourceLanguage = TranslateLanguage.ENGLISH;
                            targetLanguage = TranslateLanguage.TAMIL;

                        } else if ("ta".equals(languageCode)) {

                            sourceLanguage = TranslateLanguage.TAMIL;
                            targetLanguage = TranslateLanguage.ENGLISH;

                        } else {

                            Toast.makeText(
                                    TextInputActivity.this,
                                    "Only English and Tamil are supported",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        TranslatorOptions options =
                                new TranslatorOptions.Builder()
                                        .setSourceLanguage(sourceLanguage)
                                        .setTargetLanguage(targetLanguage)
                                        .build();

                        translator = Translation.getClient(options);

                        translator.downloadModelIfNeeded(
                                        new DownloadConditions.Builder().build())
                                .addOnSuccessListener(unused -> {

                                    translator.translate(input)
                                            .addOnSuccessListener(translatedText -> {

                                                if (sourceLanguage.equals(TranslateLanguage.ENGLISH)) {

                                                    tvEnglish.setText(input);
                                                    tvTamil.setText(translatedText);

                                                } else {

                                                    tvTamil.setText(input);
                                                    tvEnglish.setText(translatedText);

                                                }

                                                btnShowAnimation.setVisibility(View.VISIBLE);

                                            })
                                            .addOnFailureListener(e ->

                                                    Toast.makeText(
                                                            TextInputActivity.this,
                                                            "Translation Failed",
                                                            Toast.LENGTH_SHORT
                                                    ).show());

                                })
                                .addOnFailureListener(e ->

                                        Toast.makeText(
                                                TextInputActivity.this,
                                                "Language Model Download Failed",
                                                Toast.LENGTH_SHORT
                                        ).show());

                    })
                    .addOnFailureListener(e ->

                            Toast.makeText(
                                    TextInputActivity.this,
                                    "Language Detection Failed",
                                    Toast.LENGTH_SHORT
                            ).show());

        });

        btnShowAnimation.setOnClickListener(v -> {
            String tamilText = tvTamil.getText().toString();
            String englishText = tvEnglish.getText().toString();
            if (!tamilText.isEmpty() && !tamilText.startsWith("Detected")) {
                Intent intent = new Intent(TextInputActivity.this, AvatarAnimationActivity.class);
                intent.putExtra("TAMIL_TEXT", tamilText);
                intent.putExtra("ENGLISH_TEXT", englishText);
                startActivity(intent);
            }
        });

        btnSpeakTamil.setOnClickListener(v -> {

            String text = tvTamil.getText().toString();

            if (!text.isEmpty()) {
                ttsTamil.speak(text,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        null);
            }

        });

        btnSpeakEnglish.setOnClickListener(v -> {

            String text = tvEnglish.getText().toString();

            if (!text.isEmpty()) {
                ttsEnglish.speak(text,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        null);
            }

        });

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (translator != null) {
            translator.close();
        }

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