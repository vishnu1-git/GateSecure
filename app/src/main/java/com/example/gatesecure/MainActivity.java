package com.example.gatesecure;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 1500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        new Handler().postDelayed(() -> {

            SharedPreferences prefs = getSharedPreferences("GateSecurePrefs", MODE_PRIVATE);
            String role = prefs.getString("userRole", "none");


            if (role.equals("Student")) {

                String email = prefs.getString("email", "");
                String roll = prefs.getString("roll", "");

                Intent i = new Intent(MainActivity.this, activity_student_dashboard.class);
                i.putExtra("email", email);
                i.putExtra("roll", roll);
                startActivity(i);
                finish();
                return;
            }

            if (role.equals("Security")) {
                startActivity(new Intent(MainActivity.this, securiy_dashboard.class));
                finish();
                return;
            }

            // If no one is logged in → go to LoginActivity
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();

        }, SPLASH_DURATION);
    }
}
