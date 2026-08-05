package com.example.handconnect;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TamilSignClassifier {

    private Interpreter interpreter;
    private final List<String> labels = new ArrayList<>();
    private static final int MODEL_INPUT_SIZE = 42; 
    private boolean isLoaded = false;

    public static class RecognitionResult {
        public String rawLabel;
        public String phonetic;
        public String tamil;
        public float confidence;

        public RecognitionResult(String rawLabel, String phonetic, String tamil, float confidence) {
            this.rawLabel = rawLabel;
            this.phonetic = phonetic;
            this.tamil = tamil;
            this.confidence = confidence;
        }

        /** Display label prefers Tamil script. */
        public String getDisplayLabel() {
            return tamil != null && !tamil.isEmpty() ? tamil : phonetic;
        }
    }

    public TamilSignClassifier(Context context) {
        try {
            MappedByteBuffer tfliteModel = loadModelFile(context, "tlfs23_model.tflite");
            interpreter = new Interpreter(tfliteModel);

            loadLabels(context, "labels.txt");
            isLoaded = true;
        } catch (Exception e) {
            e.printStackTrace();
            isLoaded = false;
        }
    }

    private MappedByteBuffer loadModelFile(Context context, String modelFileName) throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd(modelFileName);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    private void loadLabels(Context context, String labelFileName) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open(labelFileName)));
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.trim().isEmpty()) {
                labels.add(line.trim());
            }
        }
        reader.close();
    }

    public boolean isModelLoaded() {
        return isLoaded;
    }

    public RecognitionResult classifyLandmarks(float[] landmarkData, float handedness) {
        if (!isLoaded || interpreter == null || labels.isEmpty()) {
            return new RecognitionResult("", "Model Not Loaded", "Model Not Loaded", 0.0f);
        }

        if (landmarkData.length != 42) {
            return new RecognitionResult("Error", "Landmark Count Mismatch", "Error", 0.0f);
        }

        // --- STABLE NORMALIZATION (Must match extract_landmarks.py) ---
        float[] features = new float[42];
        float wristX = landmarkData[0];
        float wristY = landmarkData[1];
        
        // 1. Translation (Subtract Wrist)
        float[] tempCoords = new float[42];
        for (int i = 0; i < 42; i += 2) {
            tempCoords[i] = landmarkData[i] - wristX;
            tempCoords[i+1] = landmarkData[i+1] - wristY;
        }

        // 2. Mirroring for Left Hand
        // If handedness is 0 (Left), flip X coordinates to simulate a Right hand.
        // This assumes the model was trained primarily on right-handed gestures.
        if (handedness == 0.0f) {
            for (int i = 0; i < 42; i += 2) {
                tempCoords[i] = -tempCoords[i];
            }
        }

        // 3. Rotation Normalization (Make hand point UP)
        // Vector from wrist (0) to middle finger MCP (9)
        float mx = tempCoords[18];
        float my = tempCoords[19];
        float angle = (float) Math.atan2(my, mx);
        float correction = (float) (-Math.PI / 2.0 - angle);
        float cosC = (float) Math.cos(correction);
        float sinC = (float) Math.sin(correction);

        float maxVal = 1e-6f;
        for (int i = 0; i < 42; i += 2) {
            features[i] = tempCoords[i] * cosC - tempCoords[i+1] * sinC;
            features[i+1] = tempCoords[i] * sinC + tempCoords[i+1] * cosC;
            maxVal = Math.max(maxVal, Math.max(Math.abs(features[i]), Math.abs(features[i+1])));
        }
        
        // 4. Scaling
        for (int i = 0; i < 42; i++) {
            features[i] /= maxVal;
        }
        // -------------------------------------------------------------

        float[][] outputBuffer = new float[1][labels.size()];
        try {
            interpreter.run(features, outputBuffer);
        } catch (Exception e) {
            Log.e("ClassifierDebug", "Interpreter run failed", e);
            return new RecognitionResult("Error", "Run Error", "Error", 0.0f);
        }

        int bestIndex = -1;
        float maxConfidence = 0.0f;

        for (int i = 0; i < labels.size(); i++) {
            if (outputBuffer[0][i] > maxConfidence) {
                maxConfidence = outputBuffer[0][i];
                bestIndex = i;
            }
        }

        Log.d("ClassifierDebug", String.format(Locale.US, "Max Confidence: %.4f at Index: %d (%s)", 
                maxConfidence, bestIndex, bestIndex != -1 ? labels.get(bestIndex) : "None"));

        if (bestIndex == -1 || maxConfidence < 0.10f) {
            return new RecognitionResult("Unknown", "Searching...", "Searching...", maxConfidence);
        }

        String rawLabel = labels.get(bestIndex);
        String phonetic = TamilSignMapper.extractPhonetic(rawLabel);
        String tamil = TamilSignMapper.toTamil(rawLabel);

        return new RecognitionResult(rawLabel, phonetic, tamil, maxConfidence);
    }

    public void close() {
        if (interpreter != null) {
            interpreter.close();
        }
    }
}
