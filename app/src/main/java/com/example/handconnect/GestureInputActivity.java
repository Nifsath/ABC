package com.example.handconnect;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class GestureInputActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {

    private PreviewView previewView;
    private ImageButton btnCapture, btnBack, btnSwitchCamera, btnClear, btnVoiceOutput;
    private CardView cardLastImage;
    private ImageView ivLastImage;
    private TextView tvDetectedSign, tvDetectedPhonetic, tvConfidence, tvSentence, tvEnglishTranslation;

    private ImageCapture imageCapture;
    private CameraSelector cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA; // Default to FRONT camera
    private final int CAMERA_PERMISSION = 100;
    private File lastSavedFile;
    private TamilSignClassifier classifier;
    private TranslationHelper translationHelper;
    private TextToSpeech textToSpeech;
    private HandLandmarker handLandmarker;
    private HandLandmarker imageModeLandmarker; // Separate instance for high-res photo capture
    private ExecutorService backgroundExecutor;

    private String currentDetectedTamil = "";
    private String currentDetectedPhonetic = "";
    private StringBuilder sentenceBuilder = new StringBuilder();
    private long lastAnalysisTimestamp = 0;

    private static final float CONFIDENCE_THRESHOLD = 0.20f; // Lowered to 20% for faster results
    private static final float LIVE_DISPLAY_THRESHOLD = 0.10f; // Lowered for visual feedback

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gesture_input);

        // Bind Views
        previewView = findViewById(R.id.previewView);
        btnCapture = findViewById(R.id.btnCapture);
        btnBack = findViewById(R.id.btnBack);
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera);
        btnClear = findViewById(R.id.btnClear);
        btnVoiceOutput = findViewById(R.id.btnVoiceOutput);
        cardLastImage = findViewById(R.id.cardLastImage);
        ivLastImage = findViewById(R.id.ivLastImage);

        tvDetectedSign = findViewById(R.id.tvDetectedSign);
        tvDetectedPhonetic = findViewById(R.id.tvDetectedPhonetic);
        tvConfidence = findViewById(R.id.tvConfidence);
        tvSentence = findViewById(R.id.tvSentence);
        tvEnglishTranslation = findViewById(R.id.tvEnglishTranslation);

        // Initialize Classifier, Translation & Text-To-Speech
        classifier = new TamilSignClassifier(this);
        translationHelper = new TranslationHelper();
        translationHelper.ensureModelsDownloaded(this);
        textToSpeech = new TextToSpeech(this, this);
        backgroundExecutor = Executors.newSingleThreadExecutor();

        backgroundExecutor.execute(this::setupHandLandmarker);

        if (!classifier.isModelLoaded()) {
            Toast.makeText(this,
                    "Model not found. Add tlfs23_model.tflite to assets and rebuild.",
                    Toast.LENGTH_LONG).show();
            tvDetectedSign.setText("Model Missing");
            tvDetectedPhonetic.setText("Train model with scripts/train_tflite_model.py");
        }

        btnBack.setOnClickListener(v -> finish());

        // Camera Switch Button Listener (Front <-> Rear)
        btnSwitchCamera.setOnClickListener(v -> toggleCamera());

        // Clear Sentence Button
        btnClear.setOnClickListener(v -> {
            sentenceBuilder.setLength(0);
            tvSentence.setText("");
            tvEnglishTranslation.setText("");
            Toast.makeText(this, "Sentence cleared", Toast.LENGTH_SHORT).show();
        });

        // Voice Output (TTS) Button
        btnVoiceOutput.setOnClickListener(v -> speakCurrentText());

        // Check Permissions
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION);
        }

        btnCapture.setOnClickListener(v -> takePhotoAndAppendSign());

        loadLastImage();

        cardLastImage.setOnClickListener(v -> {
            if (lastSavedFile != null && lastSavedFile.exists()) {
                Intent intent = new Intent(this, GesturePreviewActivity.class);
                intent.putExtra("IMAGE_PATH", lastSavedFile.getAbsolutePath());
                startActivity(intent);
            }
        });
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            // Set language to English or Tamil if supported
            int result = textToSpeech.setLanguage(new Locale("ta", "IN"));
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech.setLanguage(Locale.US);
            }
        }
    }

    private void speakCurrentText() {
        String tamilText = tvSentence.getText().toString().trim();
        if (tamilText.isEmpty()) {
            tamilText = currentDetectedTamil;
        }

        if (tamilText.isEmpty() || tamilText.equals("Detecting...")) {
            Toast.makeText(this, "No sign text to speak", Toast.LENGTH_SHORT).show();
            return;
        }

        if (textToSpeech != null) {
            textToSpeech.speak(tamilText, TextToSpeech.QUEUE_FLUSH, null, "TTS_SIGN");
        }
    }

    private void toggleCamera() {
        if (cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA) {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
            Toast.makeText(this, "Switched to Rear Camera", Toast.LENGTH_SHORT).show();
        } else {
            cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA;
            Toast.makeText(this, "Switched to Front Camera", Toast.LENGTH_SHORT).show();
        }
        startCamera();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder().build();

                // Live Stream Analysis for Continuous Gesture Recognition
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), this::analyzeImageFrame);

                cameraProvider.unbindAll();

                cameraProvider.bindToLifecycle(
                        this,
                        cameraSelector,
                        preview,
                        imageCapture,
                        imageAnalysis);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void setupHandLandmarker() {
        try {
            // Live Stream Mode (for live preview)
            HandLandmarker.HandLandmarkerOptions liveOptions = HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(com.google.mediapipe.tasks.core.BaseOptions.builder()
                            .setModelAssetPath("hand_landmarker.task")
                            .build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setResultListener(this::handleLandmarkResult)
                    .setErrorListener(e -> Log.e("MediaPipe", "Live Mode Error: " + e.getMessage()))
                    .build();
            handLandmarker = HandLandmarker.createFromOptions(this, liveOptions);

            // Image Mode (for high-res photo capture)
            HandLandmarker.HandLandmarkerOptions imageOptions = HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(com.google.mediapipe.tasks.core.BaseOptions.builder()
                            .setModelAssetPath("hand_landmarker.task")
                            .build())
                    .setRunningMode(RunningMode.IMAGE)
                    .build();
            imageModeLandmarker = HandLandmarker.createFromOptions(this, imageOptions);

        } catch (Exception e) {
            Log.e("MediaPipe", "Failed to init landmarker", e);
            runOnUiThread(() -> Toast.makeText(this, "AI Engine failed to start", Toast.LENGTH_LONG).show());
        }
    }

    private void handleLandmarkResult(HandLandmarkerResult result, com.google.mediapipe.framework.image.MPImage image) {
        if (result.landmarks().isEmpty()) {
            runOnUiThread(() -> {
                tvDetectedSign.setText("Searching...");
                tvDetectedPhonetic.setText("Show gesture clearly");
                tvConfidence.setText("Confidence: 0%");
            });
            return;
        }

        // Convert landmarks to float array for our classifier
        java.util.List<NormalizedLandmark> hand = result.landmarks().get(0);
        float[] landmarkArray = new float[42];
        for (int i = 0; i < 21; i++) {
            landmarkArray[i * 2] = hand.get(i).x();
            landmarkArray[i * 2 + 1] = hand.get(i).y();
        }

        // Get handedness (0 for Left, 1 for Right)
        float handedness = 1.0f; // Default Right
        if (!result.handedness().isEmpty()) {
            String label = result.handedness().get(0).get(0).categoryName();
            handedness = label.equalsIgnoreCase("Right") ? 1.0f : 0.0f;
        }

        TamilSignClassifier.RecognitionResult recognition = classifier.classifyLandmarks(landmarkArray, handedness);

        runOnUiThread(() -> {
            if (recognition.confidence > LIVE_DISPLAY_THRESHOLD && !recognition.tamil.equalsIgnoreCase("Background")) {
                currentDetectedTamil = recognition.tamil;
                currentDetectedPhonetic = recognition.phonetic;
                tvDetectedSign.setText(recognition.tamil);
                tvDetectedPhonetic.setText(recognition.phonetic);
                tvConfidence.setText(String.format(Locale.US, "Confidence: %.1f%%", recognition.confidence * 100));
            } else {
                tvDetectedSign.setText("Searching...");
                tvDetectedPhonetic.setText("Show gesture clearly");
                tvConfidence.setText(String.format(Locale.US, "Confidence: %.1f%%", recognition.confidence * 100));
            }
        });
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzeImageFrame(ImageProxy imageProxy) {
        // 1. Safety checks: Is AI ready? Is the image valid?
        if (handLandmarker == null || classifier == null || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        // 2. Timestamp Fix: Convert Nanoseconds to Milliseconds
        // CameraX uses nanos, but MediaPipe detectAsync REQUIRES millis.
        long timestampMillis = imageProxy.getImageInfo().getTimestamp() / 1_000_000;

        // 3. Memory Safety: Convert to MPImage directly for maximum resolution.
        // We use BitmapImageBuilder on the PreviewView bitmap for the best rotation support.
        Bitmap bitmap = previewView.getBitmap();
        
        if (bitmap != null) {
            // WE NO LONGER RESIZE: Giving MediaPipe more pixels helps find small hands.
            
            // Mirror if using front camera
            if (cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA) {
                Matrix matrix = new Matrix();
                matrix.postScale(-1, 1, bitmap.getWidth() / 2f, bitmap.getHeight() / 2f);
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            }

            try {
                com.google.mediapipe.framework.image.MPImage mpImage = 
                        new com.google.mediapipe.framework.image.BitmapImageBuilder(bitmap).build();
                
                handLandmarker.detectAsync(mpImage, timestampMillis);
            } catch (Exception e) {
                Log.e("MediaPipe", "Detection failed", e);
            }
        }
        
        imageProxy.close();
    }

    // Removing unused methods to clean up

    private static class HandData {
        float[] landmarks;
        float handedness;
        HandData(float[] l, float h) { landmarks = l; handedness = h; }
    }

    private HandData detectLandmarksFromBitmap(Bitmap bitmap) {
        if (imageModeLandmarker == null) return null;
        try {
            com.google.mediapipe.framework.image.MPImage mpImage = 
                    new com.google.mediapipe.framework.image.BitmapImageBuilder(bitmap).build();
            
            HandLandmarkerResult result = imageModeLandmarker.detect(mpImage);

            if (result.landmarks().isEmpty()) return null;

            java.util.List<NormalizedLandmark> hand = result.landmarks().get(0);
            float[] landmarkArray = new float[42];
            for (int i = 0; i < 21; i++) {
                landmarkArray[i * 2] = hand.get(i).x();
                landmarkArray[i * 2 + 1] = hand.get(i).y();
            }

            float handedness = 1.0f;
            if (!result.handedness().isEmpty()) {
                String label = result.handedness().get(0).get(0).categoryName();
                handedness = label.equalsIgnoreCase("Right") ? 1.0f : 0.0f;
            }

            return new HandData(landmarkArray, handedness);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void takePhotoAndAppendSign() {
        if (imageCapture == null) return;

        String name = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
                .format(System.currentTimeMillis());

        File photoFile = new File(getExternalFilesDir(null), name + ".jpg");

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        lastSavedFile = photoFile;
                        updateThumbnail(photoFile);

                        if (classifier != null && classifier.isModelLoaded() && photoFile.exists()) {
                            Bitmap bitmap = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
                            if (bitmap != null) {
                                // Extract landmarks from the captured photo
                                HandData handData = detectLandmarksFromBitmap(bitmap);
                                
                                if (handData == null) {
                                    Toast.makeText(GestureInputActivity.this, "No hand found in photo", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                TamilSignClassifier.RecognitionResult result = classifier.classifyLandmarks(handData.landmarks, handData.handedness);
                                
                                if (result.confidence < CONFIDENCE_THRESHOLD || result.tamil.equalsIgnoreCase("Background")) {
                                    String reason = result.tamil.equalsIgnoreCase("Background") ? "No gesture detected" : "Gesture not clear";
                                    Toast.makeText(GestureInputActivity.this, 
                                            reason + " (Confidence: " + (int)(result.confidence * 100) + "%). Please try again.", 
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                currentDetectedTamil = result.tamil;
                                currentDetectedPhonetic = result.phonetic;
                                tvDetectedSign.setText(result.tamil);
                                tvDetectedPhonetic.setText(result.phonetic);

                                // Append Tamil character to sentence
                                if (sentenceBuilder.length() > 0) {
                                    sentenceBuilder.append("");
                                }
                                sentenceBuilder.append(result.tamil);
                                String tamilSentence = sentenceBuilder.toString();
                                tvSentence.setText(tamilSentence);

                                // Translate accumulated Tamil sentence to English
                                translationHelper.translateTamilToEnglish(tamilSentence,
                                        new TranslationHelper.TranslationCallback() {
                                            @Override
                                            public void onSuccess(String tamil, String english) {
                                                tvEnglishTranslation.setText(english);
                                            }

                                            @Override
                                            public void onFailure(String error) {
                                                tvEnglishTranslation.setText("");
                                            }
                                        });

                                String msg = "Added: " + result.tamil + " (" + result.phonetic + ")";
                                Toast.makeText(GestureInputActivity.this, msg, Toast.LENGTH_SHORT).show();

                                speakCurrentText();
                            }
                        }
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        exception.printStackTrace();
                        Toast.makeText(GestureInputActivity.this,
                                "Capture Failed: " + exception.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void loadLastImage() {
        File directory = getExternalFilesDir(null);
        if (directory != null && directory.exists()) {
            File[] files = directory.listFiles((dir, name) -> name.endsWith(".jpg"));
            if (files != null && files.length > 0) {
                File latestFileFound = files[0];
                for (File file : files) {
                    if (file.lastModified() > latestFileFound.lastModified()) {
                        latestFileFound = file;
                    }
                }
                lastSavedFile = latestFileFound;
                updateThumbnail(latestFileFound);
            }
        }
    }

    private void updateThumbnail(File file) {
        if (file.exists()) {
            Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
            ivLastImage.setImageBitmap(bitmap);
            cardLastImage.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (backgroundExecutor != null) {
            backgroundExecutor.shutdown();
        }
        if (handLandmarker != null) {
            handLandmarker.close();
        }
        if (imageModeLandmarker != null) {
            imageModeLandmarker.close();
        }
        if (classifier != null) {
            classifier.close();
        }
        if (translationHelper != null) {
            translationHelper.close();
        }
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        }
    }
}