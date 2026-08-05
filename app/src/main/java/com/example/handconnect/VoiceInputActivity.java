package com.example.handconnect;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceInputActivity extends AppCompatActivity {

    ImageButton btnMic, btnBack;
    TextView txtTamil, txtEnglish;

    ActivityResultLauncher<Intent> speechLauncher;
    TranslationHelper translationHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_input);

        btnMic = findViewById(R.id.btnMic);
        btnBack = findViewById(R.id.btnBack);

        txtTamil = findViewById(R.id.txtTamil);
        txtEnglish = findViewById(R.id.txtEnglish);

        translationHelper = new TranslationHelper();
        translationHelper.ensureModelsDownloaded(this);

        btnBack.setOnClickListener(v -> finish());

        speechLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {

                        ArrayList<String> results =
                                result.getData().getStringArrayListExtra(
                                        RecognizerIntent.EXTRA_RESULTS);

                        if (results != null && !results.isEmpty()) {

                            String speech = results.get(0);
                            txtEnglish.setText(speech);

                            translationHelper.translateEnglishToTamil(speech,
                                    new TranslationHelper.TranslationCallback() {
                                        @Override
                                        public void onSuccess(String tamil, String english) {
                                            txtTamil.setText(tamil);
                                            txtEnglish.setText(english);
                                        }

                                        @Override
                                        public void onFailure(String error) {
                                            txtTamil.setText("Translation failed");
                                            Toast.makeText(VoiceInputActivity.this,
                                                    error, Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        }
                    }
                });

        btnMic.setOnClickListener(v -> {

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);

            intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);

            intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    Locale.getDefault());

            intent.putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    "Speak now...");

            speechLauncher.launch(intent);

        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (translationHelper != null) {
            translationHelper.close();
        }
    }
}