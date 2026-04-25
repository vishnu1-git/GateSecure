package com.example.gatesecure;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.widget.*;
import android.view.View;

import com.google.firebase.database.*;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.util.ArrayList;
import java.util.Calendar;

public class securiy_dashboard extends AppCompatActivity {

    private static final int REQ_SEND_SMS = 101;

    Button btnScanQR, btnAllow, btnDeny, btnExit, btnLogout, btnAll, btnInside;
    TextView tvScannedNumber;
    ListView listVehicles;
    EditText etSearch;

    DatabaseReference dbRef;
    String scannedVehicleNo = "";

    ArrayList<String> listDisplay = new ArrayList<>();
    ArrayList<String> listKeys = new ArrayList<>();
    ArrayList<VehicleRecord> vehicleCache = new ArrayList<>();

    ArrayAdapter<String> adapter;

    // Simple record holder
    static class VehicleRecord {
        String vehicleNo, name, roll, status;
        VehicleRecord(String v, String n, String r, String s) {
            vehicleNo = v; name = n; roll = r; status = s;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.securiy_dashboard);

        // Firebase root
        dbRef = FirebaseDatabase.getInstance().getReference("Vehicles");

        // Views
        btnScanQR = findViewById(R.id.btnScanQR);
        btnAllow = findViewById(R.id.btnAllow);
        btnDeny = findViewById(R.id.btnDeny);
        btnExit = findViewById(R.id.btnExit);
        btnLogout = findViewById(R.id.btnLogout);
        btnAll = findViewById(R.id.btnAll);
        btnInside = findViewById(R.id.btnInside);

        tvScannedNumber = findViewById(R.id.tvScannedNumber);
        etSearch = findViewById(R.id.etSearch);

        listVehicles = findViewById(R.id.listVehicles);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listDisplay);
        listVehicles.setAdapter(adapter);

        // Request SMS permission if not granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, REQ_SEND_SMS);
        }

        // Button actions
        btnScanQR.setOnClickListener(v -> startScanner());
        btnAllow.setOnClickListener(v -> manualAllow());
        btnDeny.setOnClickListener(v -> manualDeny());
        btnExit.setOnClickListener(v -> exitVehicle());
        btnLogout.setOnClickListener(v -> doLogout());

        btnAll.setOnClickListener(v -> loadAllVehicles());
        btnInside.setOnClickListener(v -> loadInsideVehicles());

        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void afterTextChanged(android.text.Editable s) { applyFilter(s.toString()); }
            @Override public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            @Override public void onTextChanged(CharSequence s,int a,int b,int c){}
        });

        // initial load
        loadAllVehicles();

        // list item click: show details / allow quick actions (optional)
        listVehicles.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= listKeys.size()) return;
            String vNo = listKeys.get(position);
            scannedVehicleNo = vNo;
            tvScannedNumber.setText("Scanned: " + scannedVehicleNo);
            // optionally show quick dialog
            new AlertDialog.Builder(securiy_dashboard.this)
                    .setTitle("Vehicle selected")
                    .setMessage("Vehicle: " + vNo + "\nAllow entry or Exit?")
                    .setPositiveButton("Allow", (d,w) -> manualAllow())
                    .setNegativeButton("Exit", (d,w) -> exitVehicle())
                    .setNeutralButton("Cancel", null)
                    .show();
        });
    }

    // ---------------- SCAN QR ----------------
    private void startScanner() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setPrompt("Scan Vehicle QR");
        integrator.setOrientationLocked(false);
        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        IntentResult result = IntentIntegrator.parseActivityResult(req, res, data);

        if (result == null || result.getContents() == null) return;

        scannedVehicleNo = result.getContents().replaceAll("[^A-Za-z0-9]", "");
        tvScannedNumber.setText("Scanned: " + scannedVehicleNo);

        handleScanLogic();
    }

    // ---------------- SCAN HANDLER ----------------
    private void handleScanLogic() {
        if (scannedVehicleNo == null || scannedVehicleNo.isEmpty()) {
            Toast.makeText(this, "Scanned invalid", Toast.LENGTH_SHORT).show();
            return;
        }

        dbRef.child(scannedVehicleNo).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {

                if (!snap.exists()) {
                    Toast.makeText(securiy_dashboard.this, "Not registered", Toast.LENGTH_SHORT).show();
                    return;
                }

                Calendar cal = Calendar.getInstance();
                int hour = cal.get(Calendar.HOUR_OF_DAY);

                // Entry window = 7:00 - 9:59 (7..9)
                if (hour >= 7 && hour < 10) {
                    allowEntry(true);
                }
                // Exit window after 14:00
                else if (hour >= 14) {
                    autoExit(true);
                } else {
                    showPopupForManual();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {
                Toast.makeText(securiy_dashboard.this, "DB error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------------- POPUP ----------------
    private void showPopupForManual() {
        new AlertDialog.Builder(this)
                .setTitle("Outside Time Range")
                .setMessage("Allow this vehicle?")
                .setPositiveButton("ALLOW", (d,w)-> allowEntry(false))
                .setNegativeButton("DENY", (d,w)-> manualDeny())
                .show();
    }

    // ---------------- ALLOW ENTRY ----------------
    private void allowEntry(boolean auto) {
        if (scannedVehicleNo == null || scannedVehicleNo.isEmpty()) {
            Toast.makeText(this, "No vehicle scanned", Toast.LENGTH_SHORT).show();
            return;
        }

        dbRef.child(scannedVehicleNo).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!snapshot.exists()) {
                    Toast.makeText(securiy_dashboard.this, "Vehicle not found", Toast.LENGTH_SHORT).show();
                    return;
                }

                String parentMobile = snapshot.child("parentMobile").getValue(String.class);
                String studentName = snapshot.child("name").getValue(String.class);
                if (studentName == null) studentName = "student";

                // Update status
                updateStatus(scannedVehicleNo, "INSIDE");

                saveHistory("ENTRY");

                sendSMSToParent(parentMobile, studentName, true);

                Toast.makeText(securiy_dashboard.this, auto ? "Auto Entry Allowed" : "Entry Allowed", Toast.LENGTH_LONG).show();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(securiy_dashboard.this, "DB cancelled: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------------- AUTO EXIT ----------------
    private void autoExit(boolean auto) {
        if (scannedVehicleNo == null || scannedVehicleNo.isEmpty()) {
            Toast.makeText(this, "No vehicle scanned", Toast.LENGTH_SHORT).show();
            return;
        }

        dbRef.child(scannedVehicleNo).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!snapshot.exists()) {
                    Toast.makeText(securiy_dashboard.this, "Vehicle not found", Toast.LENGTH_SHORT).show();
                    return;
                }

                String parentMobile = snapshot.child("parentMobile").getValue(String.class);
                String studentName = snapshot.child("name").getValue(String.class);
                if (studentName == null) studentName = "student";

                updateStatus(scannedVehicleNo, "OUTSIDE");

                saveHistory("EXIT");

                sendSMSToParent(parentMobile, studentName, false);

                Toast.makeText(securiy_dashboard.this, auto ? "Auto Exit Done" : "Exit Done", Toast.LENGTH_LONG).show();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(securiy_dashboard.this, "DB cancelled: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // Update status helper
    private void updateStatus(String vehicleNo, String status) {
        if (vehicleNo == null || vehicleNo.isEmpty()) return;
        dbRef.child(vehicleNo).child("status").setValue(status);
    }

    // ---------------- MANUAL ----------------
    private void manualAllow() { allowEntry(false); }

    private void manualDeny() {
        if (scannedVehicleNo == null || scannedVehicleNo.isEmpty()) {
            Toast.makeText(this, "No vehicle scanned", Toast.LENGTH_SHORT).show();
            return;
        }
        saveHistory("DENIED");
        Toast.makeText(this, "Vehicle Denied", Toast.LENGTH_LONG).show();
    }

    private void exitVehicle() { autoExit(false); }

    // ---------------- HISTORY ----------------
    private void saveHistory(String act) {
        if (scannedVehicleNo == null || scannedVehicleNo.isEmpty()) return;
        String t = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        FirebaseDatabase.getInstance().getReference("History")
                .child(scannedVehicleNo)
                .push()
                .setValue(act + " at " + t);
    }

    // ---------------- VEHICLES LIST ----------------
    // Use single-value reads to avoid duplicate listeners
    private void loadAllVehicles() {
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                vehicleCache.clear();
                for (DataSnapshot c : s.getChildren()) {
                    vehicleCache.add(new VehicleRecord(
                            c.getKey(),
                            c.child("name").getValue(String.class),
                            c.child("roll").getValue(String.class),
                            c.child("status").getValue(String.class)
                    ));
                }
                refreshList();
            }
            @Override public void onCancelled(@NonNull DatabaseError e){
                Toast.makeText(securiy_dashboard.this, "Load failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadInsideVehicles() {
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                vehicleCache.clear();
                for (DataSnapshot c : s.getChildren()) {
                    String stat = c.child("status").getValue(String.class);
                    if ("INSIDE".equalsIgnoreCase(stat)) {
                        vehicleCache.add(new VehicleRecord(
                                c.getKey(),
                                c.child("name").getValue(String.class),
                                c.child("roll").getValue(String.class),
                                "INSIDE"));
                    }
                }
                refreshList();
            }
            @Override public void onCancelled(@NonNull DatabaseError e){
                Toast.makeText(securiy_dashboard.this, "Load failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void refreshList() {
        listDisplay.clear();
        listKeys.clear();

        for (VehicleRecord r : vehicleCache) {
            String name = r.name == null ? "" : r.name;
            String roll = r.roll == null ? "" : r.roll;
            String status = r.status == null ? "" : r.status;
            listDisplay.add(r.vehicleNo + " — " + name + " | " + roll + " | " + status);
            listKeys.add(r.vehicleNo);
        }

        adapter.notifyDataSetChanged();
    }

    private void applyFilter(String q) {
        q = q == null ? "" : q.toLowerCase();
        ArrayList<String> newList = new ArrayList<>();

        for (VehicleRecord r : vehicleCache) {
            if ((r.vehicleNo != null && r.vehicleNo.toLowerCase().contains(q)) ||
                    (r.name != null && r.name.toLowerCase().contains(q)) ||
                    (r.roll != null && r.roll.toLowerCase().contains(q))) {

                String name = r.name == null ? "" : r.name;
                String roll = r.roll == null ? "" : r.roll;
                String status = r.status == null ? "" : r.status;
                newList.add(r.vehicleNo + " — " + name + " | " + roll + " | " + status);
            }
        }

        listDisplay.clear();
        listDisplay.addAll(newList);
        adapter.notifyDataSetChanged();
    }

    // ---------------- LOGOUT ----------------
    private void doLogout() {
        SharedPreferences prefs = getSharedPreferences("GateSecurePrefs", MODE_PRIVATE);
        prefs.edit().clear().apply();

        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }

    // ---------------- SMS SENDER ----------------
    private void sendSMSToParent(String parentMobile, String studentName, boolean isEntry) {

        if (parentMobile == null) {
            Toast.makeText(this, "Parent number missing", Toast.LENGTH_SHORT).show();
            return;
        }

        parentMobile = parentMobile.trim();

        // Basic validation length (you can add more validation or country code handling)
        if (parentMobile.length() < 6) {
            Toast.makeText(this, "Invalid parent number: " + parentMobile, Toast.LENGTH_LONG).show();
            return;
        }

        // Check permission at runtime
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, REQ_SEND_SMS);
            Toast.makeText(this, "SMS permission requested - try again", Toast.LENGTH_LONG).show();
            return;
        }

        String time = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        String msg;
        if (isEntry) {
            msg = "MVSR ENGINEERING COLLEGE\n\n" +
                    "Dear Parent,\n" +
                    "Your ward " + (studentName != null ? ("*" + studentName + "*") : "student") +
                    " ENTERED the campus on:\n" +
                    time + "\n\n" +
                    "- MVSR Security Desk";
        } else {
            msg = "MVSR ENGINEERING COLLEGE\n\n" +
                    "Dear Parent,\n" +
                    "Your ward " + (studentName != null ? ("*" + studentName + "*") : "student") +
                    " EXITED the campus on:\n" +
                    time + "\n\n" +
                    "- MVSR Security Desk";
        }

        try {
            SmsManager sms = SmsManager.getDefault();
            ArrayList<String> parts = sms.divideMessage(msg);
            sms.sendMultipartTextMessage(parentMobile, null, parts, null, null);
            // Optional: don't always show Toast for success in background auto; but it's helpful for debugging
            Toast.makeText(this, "SMS sent to " + parentMobile, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "SMS Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ---------------- PERMISSION RESULT ----------------
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_SEND_SMS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "SMS permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "SMS permission denied. SMS notifications won't work.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
