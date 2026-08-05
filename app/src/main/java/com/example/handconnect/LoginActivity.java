package com.example.handconnect;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Calendar;


public class LoginActivity extends AppCompatActivity {


    EditText etEmail, etPassword;

    Button btnLogin;

    TextView txtRegister, txtForgotPassword, tvGreeting;


    FirebaseAuth mAuth;

    DatabaseHelper databaseHelper;

    ProgressDialog progressDialog;



    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);



        // Firebase Authentication
        mAuth = FirebaseAuth.getInstance();



        // Local Database
        databaseHelper = new DatabaseHelper(this);



        // Connect XML Components

        etEmail = findViewById(R.id.etEmail);

        etPassword = findViewById(R.id.etPassword);


        btnLogin = findViewById(R.id.btnLogin);


        txtRegister = findViewById(R.id.txtRegister);

        txtForgotPassword = findViewById(R.id.txtForgotPassword);


        tvGreeting = findViewById(R.id.textView);



        // Display Greeting Message
        setGreeting();



        // Progress Dialog

        progressDialog = new ProgressDialog(this);

        progressDialog.setMessage("Logging in...");

        progressDialog.setCancelable(false);




        // Login Button Click

        btnLogin.setOnClickListener(v -> {


            String email =
                    etEmail.getText().toString().trim();


            String password =
                    etPassword.getText().toString().trim();



            // Email Empty Check

            if(email.isEmpty()){


                etEmail.setError("Enter your email");

                etEmail.requestFocus();

                return;

            }



            // Email Format Validation

            if(!Patterns.EMAIL_ADDRESS.matcher(email).matches()){


                etEmail.setError("Enter a valid email");

                etEmail.requestFocus();

                return;

            }




            // Password Empty Check

            if(password.isEmpty()){


                etPassword.setError("Enter your password");

                etPassword.requestFocus();

                return;

            }




            progressDialog.show();



            loginUser(email,password);



        });






        // Register Button

        txtRegister.setOnClickListener(v -> {


            Intent intent =
                    new Intent(
                            LoginActivity.this,
                            RegisterActivity.class
                    );


            startActivity(intent);


        });






        // Forgot Password

        txtForgotPassword.setOnClickListener(v -> {


            Intent intent =
                    new Intent(
                            LoginActivity.this,
                            ForgotPasswordActivity.class
                    );


            startActivity(intent);


        });



    }








    // Firebase Login Function

    private void loginUser(String email,String password){



        mAuth.signInWithEmailAndPassword(email,password)

                .addOnCompleteListener(this, task -> {



                    progressDialog.dismiss();




                    if(task.isSuccessful()){


                        FirebaseUser user =
                                mAuth.getCurrentUser();




                        if(user != null){



                            // Check email verification

                            if(user.isEmailVerified()){





                                // Update SQLite database

                                databaseHelper.verifyUser(email);





                                // Insert user if not available locally

                                if(!databaseHelper.checkEmail(email)){



                                    databaseHelper.insertUser(
                                            "User",
                                            email,
                                            password
                                    );



                                    databaseHelper.verifyUser(email);



                                }





                                Toast.makeText(
                                        LoginActivity.this,
                                        "Login Successful",
                                        Toast.LENGTH_SHORT
                                ).show();






                                // Changed destination from OptionActivity
                                // to HomeActivity

                                Intent intent =
                                        new Intent(
                                                LoginActivity.this,
                                                HomeActivity.class
                                        );



                                startActivity(intent);


                                finish();





                            }

                            else {



                                mAuth.signOut();



                                Toast.makeText(
                                        LoginActivity.this,
                                        "Please verify your email first",
                                        Toast.LENGTH_LONG
                                ).show();


                            }



                        }




                    }

                    else {



                        Toast.makeText(
                                LoginActivity.this,
                                "Login Failed: "
                                        + task.getException().getMessage(),
                                Toast.LENGTH_LONG
                        ).show();



                    }



                });




    }









    // Greeting Function from Code 2

    private void setGreeting(){



        Calendar calendar =
                Calendar.getInstance();



        int hour =
                calendar.get(Calendar.HOUR_OF_DAY);




        String greeting;




        if(hour >= 5 && hour < 12){


            greeting = "Good Morning!";


        }

        else if(hour >= 12 && hour < 17){


            greeting = "Good Afternoon!";


        }

        else if(hour >= 17 && hour < 21){


            greeting = "Good Evening!";


        }

        else{


            greeting = "Good Night!";


        }




        tvGreeting.setText(greeting);



    }


}