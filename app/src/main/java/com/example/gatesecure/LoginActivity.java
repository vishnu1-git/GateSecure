package com.example.gatesecure;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    Spinner spinnerRole;
    EditText etEmail, etPassword;
    Button btnLogin;
    View tvForgot;

    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login_screen);

        spinnerRole = findViewById(R.id.spinnerRole);
        etEmail = findViewById(R.id.etCollegeEmail1);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgot = findViewById(R.id.tvForgot);

        auth = FirebaseAuth.getInstance();

        spinnerRole.setSelection(0);

        btnLogin.setOnClickListener(v -> {

            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String role = spinnerRole.getSelectedItem().toString();

            if (!email.endsWith("@mvsrec.edu.in")) {
                etEmail.setError("Email must end with @mvsrec.edu.in");
                return;
            }

            if (password.isEmpty()) {
                etPassword.setError("Enter password");
                return;
            }

            // ⭐ Firebase Auth Login
            auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> {

                        FirebaseUser user = auth.getCurrentUser();
                        if (user == null) return;

                        Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show();

                        SharedPreferences prefs = getSharedPreferences("GateSecurePrefs", MODE_PRIVATE);

                        // STUDENT
                        if (role.equals("Student")) {

                            String roll = email.substring(0, email.indexOf("@")).toUpperCase();

                            prefs.edit()
                                    .putString("userRole", "Student")
                                    .putString("email", email)
                                    .putString("roll", roll)
                                    .apply();

                            Intent i = new Intent(LoginActivity.this, activity_student_dashboard.class);
                            i.putExtra("email", email);
                            i.putExtra("roll", roll);
                            startActivity(i);
                            finish();
                        }

                        // SECURITY
                        if (role.equals("Security")) {

                            prefs.edit()
                                    .putString("userRole", "Security")
                                    .apply();

                            startActivity(new Intent(LoginActivity.this, securiy_dashboard.class));
                            finish();
                        }

                        // FACULTY
                        if (role.equals("Faculty")) {

                            prefs.edit()
                                    .putString("userRole", "Faculty")
                                    .putString("email", email)
                                    .apply();

                            startActivity(new Intent(LoginActivity.this, faculty_dashboard.class));
                            finish();
                        }

                    })

                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Login Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });

        tvForgot.setOnClickListener(v -> showForgotPasswordDialog());
    }

    // Forgot Password
    private void showForgotPasswordDialog() {

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.forgot_password_layout, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        EditText etForgotEmail = dialogView.findViewById(R.id.etForgotEmail);
        Button btnSendLink = dialogView.findViewById(R.id.btnSendReset);

        btnSendLink.setOnClickListener(v -> {

            String email = etForgotEmail.getText().toString().trim();

            if (!email.endsWith("@mvsrec.edu.in")) {
                etForgotEmail.setError("Email must end with @mvsrec.edu.in");
                return;
            }

            FirebaseAuth.getInstance()
                    .sendPasswordResetEmail(email)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Reset link sent!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        });

        dialog.show();
    }
}
