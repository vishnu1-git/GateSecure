package com.example.gatesecure;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.widget.Button;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import android.os.Handler;

public class activity_student_dashboard extends AppCompatActivity {

    Button btnRegisterVehicle, btnGatePass, btnHistory, btnLogout;

    String studentRoll;
    DatabaseReference dbRef;

    private FusedLocationProviderClient fusedLocationClient;

    // NEW VARIABLES
    private boolean isInsideCampus = true;   // change to false when student exits
    private Handler locationHandler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);

        btnRegisterVehicle = findViewById(R.id.btnRegisterVehicle);
        btnGatePass = findViewById(R.id.btnGatePass);
        btnHistory = findViewById(R.id.btnHistory);
        btnLogout = findViewById(R.id.btnLogout);

        dbRef = FirebaseDatabase.getInstance().getReference("Vehicles");

        // Get roll number
        studentRoll = getIntent().getStringExtra("roll");

        if (studentRoll == null) {
            Toast.makeText(this, "Roll number not received!", Toast.LENGTH_LONG).show();
        }

        // Location Client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Update location one time when opening app
        updateStudentLocationLive();

        // Start AUTO updating every 5 minutes
        startAutoLocationUpdates();

        // REGISTER VEHICLE
        btnRegisterVehicle.setOnClickListener(v -> {
            Intent i = new Intent(activity_student_dashboard.this, register_vehicle.class);
            i.putExtra("roll", studentRoll);
            startActivity(i);
        });

        // GATE PASS
        btnGatePass.setOnClickListener(v -> {
            Intent i = new Intent(activity_student_dashboard.this, gatepass_request.class);
            i.putExtra("roll", studentRoll);
            startActivity(i);
        });

        findViewById(R.id.btnGatepassStatus).setOnClickListener(v -> {
            Intent i = new Intent(this, qr_stud.class);
            i.putExtra("roll", studentRoll);
            startActivity(i);
        });

        // HISTORY
        btnHistory.setOnClickListener(v -> fetchVehicleAndOpenHistory());

        // LOGOUT
        btnLogout.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences("GateSecurePrefs", MODE_PRIVATE);
            prefs.edit().clear().apply();

            Intent intent = new Intent(activity_student_dashboard.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            startActivity(intent);
            Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show();
        });
    }

    // ---------------------------------------------------------
    // AUTO UPDATE LOCATION EVERY 5 MINUTES
    // ---------------------------------------------------------
    private void startAutoLocationUpdates() {

        Runnable runnable = new Runnable() {
            @Override
            public void run() {

                if (isInsideCampus) {
                    updateStudentLocationLive();
                }

                // Repeat every 5 minutes
                locationHandler.postDelayed(this, 5 * 60 * 1000);
            }
        };

        // Start now
        locationHandler.post(runnable);
    }

    // ---------------------------------------------------------
    // REAL-TIME LOCATION FETCH
    // ---------------------------------------------------------
    private void updateStudentLocationLive() {

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    1001
            );
            return;
        }

        fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
        ).addOnSuccessListener(location -> {

            if (location != null) {

                double lat = location.getLatitude();
                double lng = location.getLongitude();

                // Firebase path: Locations -> Roll
                DatabaseReference locRef = FirebaseDatabase.getInstance()
                        .getReference("Locations")
                        .child(studentRoll);

                locRef.child("lat").setValue(lat);
                locRef.child("lng").setValue(lng);
                locRef.child("lastUpdated").setValue(System.currentTimeMillis());
            }
        });
    }

    // ---------------------------------------------------------
    // GET STUDENT VEHICLE
    // ---------------------------------------------------------
    private void fetchVehicleAndOpenHistory() {

        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                String foundVehicle = null;

                for (DataSnapshot vehicleSnap : snapshot.getChildren()) {

                    String roll = vehicleSnap.child("roll").getValue(String.class);

                    if (roll != null && roll.equalsIgnoreCase(studentRoll)) {
                        foundVehicle = vehicleSnap.child("vehicleNo").getValue(String.class);
                        break;
                    }
                }

                if (foundVehicle == null) {
                    Toast.makeText(activity_student_dashboard.this,
                            "No vehicle registered for your account!",
                            Toast.LENGTH_LONG).show();
                } else {

                    Intent i = new Intent(activity_student_dashboard.this, visit_history.class);
                    i.putExtra("vehicleNo", foundVehicle);
                    startActivity(i);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
