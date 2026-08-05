package com.example.handconnect;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

public class ResetPasswordActivity extends AppCompatActivity {

    private TextView tvEmail;
    private EditText etNewPass, etConfirmPass;
    private MaterialButton btnUpdate;
    private DatabaseHelper databaseHelper;
    private String userEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        tvEmail = findViewById(R.id.tvResetEmail);
        etNewPass = findViewById(R.id.etNewPassword);
        etConfirmPass = findViewById(R.id.etConfirmNewPassword);
        btnUpdate = findViewById(R.id.btnUpdatePassword);
        databaseHelper = new DatabaseHelper(this);

        Uri data = getIntent().getData();
        if (data != null && "handconnect".equals(data.getScheme())) {
            userEmail = data.getQueryParameter("email");
            if (userEmail != null) {
                String userName = databaseHelper.getUserName(userEmail);
                if (!userName.isEmpty()) {
                    tvEmail.setText("Resetting password for: " + userName);
                } else {
                    tvEmail.setText("Resetting password for: " + userEmail);
                }
            }
        }

        btnUpdate.setOnClickListener(v -> {
            String pass = etNewPass.getText().toString().trim();
            String confirmPass = etConfirmPass.getText().toString().trim();

            if (pass.isEmpty() || pass.length() < 6) {
                etNewPass.setError("Password must be at least 6 characters");
                return;
            }

            if (!pass.equals(confirmPass)) {
                etConfirmPass.setError("Passwords do not match");
                return;
            }

            if (userEmail != null) {
                if (databaseHelper.updatePassword(userEmail, pass)) {
                    Toast.makeText(this, "Password updated successfully!", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                } else {
                    Toast.makeText(this, "Error updating password", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}