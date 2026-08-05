package com.example.handconnect;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class OptionActivity extends AppCompatActivity {

    Button btnRegister, btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_option);

        btnRegister = findViewById(R.id.btnRegister);
        btnLogin = findViewById(R.id.btnLogin);

        // Open Register Page
        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(OptionActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        // Open Login Page
        btnLogin.setOnClickListener(v -> {
            Intent intent = new Intent(OptionActivity.this, LoginActivity.class);
            startActivity(intent);
        });
    }
}