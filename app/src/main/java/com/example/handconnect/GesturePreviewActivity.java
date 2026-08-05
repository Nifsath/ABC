package com.example.handconnect;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;

public class GesturePreviewActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gesture_preview);

        ImageView ivPreview = findViewById(R.id.ivPreview);
        ImageButton btnClose = findViewById(R.id.btnClose);

        String imagePath = getIntent().getStringExtra("IMAGE_PATH");

        if (imagePath != null) {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                ivPreview.setImageBitmap(bitmap);
            }
        }

        btnClose.setOnClickListener(v -> finish());
    }
}