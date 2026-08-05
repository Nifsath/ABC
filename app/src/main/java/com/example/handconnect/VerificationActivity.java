package com.example.handconnect;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class VerificationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verification);

        TextView tvStatus = findViewById(R.id.tvVerificationStatus);
        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        Uri data = getIntent().getData();
        if (data != null && "handconnect".equals(data.getScheme())) {
            String email = data.getQueryParameter("email");
            if (email != null) {
                if (databaseHelper.verifyUser(email)) {
                    tvStatus.setText("Email Verified Successfully!");
                    Toast.makeText(this, "Account Activated", Toast.LENGTH_SHORT).show();
                } else {
                    tvStatus.setText("Verification Failed.");
                }
            }
        }

        new Handler().postDelayed(() -> {
            startActivity(new Intent(VerificationActivity.this, LoginActivity.class));
            finish();
        }, 2000);
    }
}