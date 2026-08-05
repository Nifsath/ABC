package com.example.handconnect;

import android.content.Context;
import android.widget.Toast;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

/**
 * Translates between Tamil and English using ML Kit.
 */
public class TranslationHelper {

    public interface TranslationCallback {
        void onSuccess(String tamilText, String englishText);

        void onFailure(String error);
    }

    private Translator tamilToEnglish;
    private Translator englishToTamil;
    private boolean tamilToEnReady;
    private boolean englishToTaReady;

    public TranslationHelper() {
        tamilToEnglish = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.TAMIL)
                .setTargetLanguage(TranslateLanguage.ENGLISH)
                .build());

        englishToTamil = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.TAMIL)
                .build());
    }

    /** Pre-download both translation models. Call early (e.g. onCreate). */
    public void ensureModelsDownloaded(Context context) {
        DownloadConditions conditions = new DownloadConditions.Builder().build();
        tamilToEnglish.downloadModelIfNeeded(conditions)
                .addOnSuccessListener(unused -> tamilToEnReady = true)
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Tamil→English model download failed", Toast.LENGTH_SHORT).show());
        englishToTamil.downloadModelIfNeeded(conditions)
                .addOnSuccessListener(unused -> englishToTaReady = true);
    }

    /**
     * Translate Tamil text to English.
     */
    public void translateTamilToEnglish(String tamilText, TranslationCallback callback) {
        if (tamilText == null || tamilText.trim().isEmpty()) {
            callback.onSuccess("", "");
            return;
        }

        Task<Void> ready = tamilToEnReady
                ? Tasks.forResult(null)
                : tamilToEnglish.downloadModelIfNeeded(new DownloadConditions.Builder().build());

        ready.continueWithTask(task -> tamilToEnglish.translate(tamilText))
                .addOnSuccessListener(english -> callback.onSuccess(tamilText, english))
                .addOnFailureListener(e ->
                        callback.onFailure(e.getMessage() != null ? e.getMessage() : "Translation failed"));
    }

    /**
     * Translate English text to Tamil.
     */
    public void translateEnglishToTamil(String englishText, TranslationCallback callback) {
        if (englishText == null || englishText.trim().isEmpty()) {
            callback.onSuccess("", "");
            return;
        }

        Task<Void> ready = englishToTaReady
                ? Tasks.forResult(null)
                : englishToTamil.downloadModelIfNeeded(new DownloadConditions.Builder().build());

        ready.continueWithTask(task -> englishToTamil.translate(englishText))
                .addOnSuccessListener(tamil -> callback.onSuccess(tamil, englishText))
                .addOnFailureListener(e ->
                        callback.onFailure(e.getMessage() != null ? e.getMessage() : "Translation failed"));
    }

    public void close() {
        if (tamilToEnglish != null) {
            tamilToEnglish.close();
        }
        if (englishToTamil != null) {
            englishToTamil.close();
        }
    }
}
