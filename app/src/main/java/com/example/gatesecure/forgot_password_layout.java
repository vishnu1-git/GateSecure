package com.example.gatesecure;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

public class forgot_password_layout extends AppCompatActivity {

    EditText etForgotEmail;
    Button btnSendReset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.forgot_password_layout);  // YOUR XML FILE NAME

        etForgotEmail = findViewById(R.id.etForgotEmail);
        btnSendReset = findViewById(R.id.btnSendReset);

        btnSendReset.setOnClickListener(v -> {

            String email = etForgotEmail.getText().toString().trim();

            // Validate domain
            if (!email.endsWith("@mvsrec.edu.in")) {
                etForgotEmail.setError("Email must end with @mvsrec.edu.in");
                return;
            }

            // Firebase Reset Email
            FirebaseAuth.getInstance()
                    .sendPasswordResetEmail(email)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this,
                                "Reset link sent to your email.",
                                Toast.LENGTH_LONG).show();
                        finish(); // Go back to login
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this,
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
        });
    }
}
