package com.example.gatesecure;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class faculty_dashboard extends AppCompatActivity {

    // TAB BUTTONS
    Button btnTabVehicles, btnTabGatepass;

    // VEHICLE / INSIDE STUDENTS SECTION
    LinearLayout layoutVehicles;
    TextView tvCount;
    ListView listFaculty;
    EditText etSearchFaculty;

    // GATEPASS SECTION
    LinearLayout layoutGatepass;
    TextView tvGPCount;
    ListView listGatepassRequests;

    // LOGOUT
    Button btnLogoutFaculty;

    // FIREBASE
    DatabaseReference dbVehicles, dbGatepass;

    // ADAPTERS
    ArrayList<String> displayList = new ArrayList<>();
    ArrayList<String> vehicleKeys = new ArrayList<>();
    ArrayAdapter<String> adapterVehicles;

    ArrayList<String> gpDisplayList = new ArrayList<>();
    ArrayList<String> gpKeys = new ArrayList<>();
    ArrayAdapter<String> adapterGatepass;

    // MODEL
    class VehicleRecord {
        String vehicleNo, name, roll, status, branch, section;

        VehicleRecord(String v, String n, String r, String s, String b, String sec) {
            vehicleNo = v;
            name = n;
            roll = r;
            status = s;
            branch = b;
            section = sec;
        }
    }

    ArrayList<VehicleRecord> vehicleCache = new ArrayList<>();

    private static final int SMS_PERMISSION_REQUEST = 2001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.faculty_dashboard);

        // Request SMS permission (faculty might send SMS)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_REQUEST);
        }

        // UI
        btnTabVehicles = findViewById(R.id.btnTabVehicles);
        btnTabGatepass = findViewById(R.id.btnTabGatepass);

        layoutVehicles = findViewById(R.id.layoutVehicles);
        layoutGatepass = findViewById(R.id.layoutGatepass);

        etSearchFaculty = findViewById(R.id.etSearchFaculty);
        tvCount = findViewById(R.id.tvCount);
        listFaculty = findViewById(R.id.listFaculty);

        tvGPCount = findViewById(R.id.tvGPCount);
        listGatepassRequests = findViewById(R.id.listGatepassRequests);

        btnLogoutFaculty = findViewById(R.id.btnLogoutFaculty);

        // Firebase
        dbVehicles = FirebaseDatabase.getInstance().getReference("Vehicles");
        dbGatepass = FirebaseDatabase.getInstance().getReference("GatePass");

        // Adapters
        adapterVehicles = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        listFaculty.setAdapter(adapterVehicles);

        adapterGatepass = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, gpDisplayList);
        listGatepassRequests.setAdapter(adapterGatepass);

        // Default Tab
        showVehiclesTab();
        loadInsideVehicles();
        loadGatepassRequests();

        // Tab clicks
        btnTabVehicles.setOnClickListener(v -> showVehiclesTab());
        btnTabGatepass.setOnClickListener(v -> showGatepassTab());

        // Search functionality
        etSearchFaculty.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int ii, int iii) {}
            @Override public void onTextChanged(CharSequence s, int i, int ii, int iii) {}
            @Override public void afterTextChanged(Editable s) {
                filterList(s.toString().trim());
            }
        });

        // List item actions
        listFaculty.setOnItemClickListener((parent, view, pos, id) -> showVehicleActions(pos));
        listGatepassRequests.setOnItemClickListener((parent, view, pos, id) -> showGatepassActions(pos));

        // Logout
        btnLogoutFaculty.setOnClickListener(v -> {
            getSharedPreferences("GateSecurePrefs", MODE_PRIVATE).edit().clear().apply();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    // TAB SWITCHING
    private void showVehiclesTab() {
        layoutVehicles.setVisibility(LinearLayout.VISIBLE);
        layoutGatepass.setVisibility(LinearLayout.GONE);
        loadInsideVehicles();
    }

    private void showGatepassTab() {
        layoutVehicles.setVisibility(LinearLayout.GONE);
        layoutGatepass.setVisibility(LinearLayout.VISIBLE);
    }

    // LOAD INSIDE STUDENTS ONLY
    private void loadInsideVehicles() {
        dbVehicles.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {

                vehicleCache.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    String status = child.child("status").getValue(String.class);

                    if ("INSIDE".equalsIgnoreCase(status)) {

                        String v = child.getKey();
                        String name = child.child("name").getValue(String.class);
                        String roll = child.child("roll").getValue(String.class);

                        String branch = child.child("branch").getValue(String.class);
                        String section = child.child("section").getValue(String.class);

                        vehicleCache.add(new VehicleRecord(
                                v,
                                name != null ? name : "-",
                                roll != null ? roll : "-",
                                status,
                                branch != null ? branch : "-",
                                section != null ? section : "-"
                        ));
                    }
                }

                refreshVehicleList();
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // REFRESH LIST UI
    private void refreshVehicleList() {

        displayList.clear();
        vehicleKeys.clear();

        for (VehicleRecord r : vehicleCache) {

            String row =
                    r.name + " (" + r.roll + ")" +
                            "\nBranch: " + r.branch + "-" + r.section +
                            "\nStatus: " + r.status;

            displayList.add(row);
            vehicleKeys.add(r.vehicleNo);
        }

        adapterVehicles.notifyDataSetChanged();
        tvCount.setText(displayList.size() + " inside");

        filterList(etSearchFaculty.getText().toString().trim());
    }

    // FILTER LIST
    private void filterList(String q) {

        q = q.toLowerCase(Locale.ROOT);

        ArrayList<String> filtered = new ArrayList<>();
        ArrayList<String> keys = new ArrayList<>();

        for (VehicleRecord r : vehicleCache) {

            if ((r.name != null && r.name.toLowerCase().contains(q)) ||
                    (r.roll != null && r.roll.toLowerCase().contains(q)) ||
                    (r.branch != null && r.branch.toLowerCase().contains(q)) ||
                    (r.section != null && r.section.toLowerCase().contains(q))) {

                String row =
                        r.name + " (" + r.roll + ")" +
                                "\nBranch: " + r.branch + "-" + r.section +
                                "\nStatus: " + r.status;

                filtered.add(row);
                keys.add(r.vehicleNo);
            }
        }

        displayList.clear();
        displayList.addAll(filtered);

        vehicleKeys.clear();
        vehicleKeys.addAll(keys);

        adapterVehicles.notifyDataSetChanged();
        tvCount.setText(displayList.size() + " inside");
    }

    // CLICK ON STUDENT → OPTIONS (includes Send Message to Student + Parent)
    private void showVehicleActions(int pos) {

        if (pos >= vehicleKeys.size()) return;

        String vehicleNo = vehicleKeys.get(pos);

        VehicleRecord rec = null;
        for (VehicleRecord r : vehicleCache) {
            if (r.vehicleNo.equals(vehicleNo)) rec = r;
        }

        if (rec == null) return;

        String[] options = {"Visit History", "Get Location", "Send Message to Student", "Send Message to Parent", "Cancel"};

        VehicleRecord finalRec = rec;

        new AlertDialog.Builder(this)
                .setTitle(rec.name + " — " + rec.roll)
                .setItems(options, (d, w) -> {

                    if (w == 0) {
                        Intent i = new Intent(this, visit_history.class);
                        i.putExtra("vehicleNo", finalRec.vehicleNo);
                        startActivity(i);
                    }

                    if (w == 1) fetchStudentLocation(finalRec);

                    if (w == 2) sendMessageToStudent(finalRec);

                    if (w == 3) sendMessageToParent(finalRec);

                })
                .show();
    }

    // FETCH LIVE LOCATION FROM FIREBASE
    private void fetchStudentLocation(VehicleRecord rec) {

        DatabaseReference locRef =
                FirebaseDatabase.getInstance().getReference("Locations").child(rec.roll);

        locRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snap) {

                if (!snap.exists()) {
                    Toast.makeText(faculty_dashboard.this, "No location available", Toast.LENGTH_SHORT).show();
                    return;
                }

                Double lat = snap.child("lat").getValue(Double.class);
                Double lng = snap.child("lng").getValue(Double.class);

                if (lat == null || lng == null) {
                    Toast.makeText(faculty_dashboard.this, "Location missing", Toast.LENGTH_SHORT).show();
                    return;
                }

                String uri = "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + rec.name + ")";
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                mapIntent.setPackage("com.google.android.apps.maps");
                startActivity(mapIntent);
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // ---------------- NEW: Send Message to Student ----------------
    private void sendMessageToStudent(VehicleRecord rec) {

        EditText input = new EditText(this);
        input.setHint("Type your message to student");

        new AlertDialog.Builder(this)
                .setTitle("Message to " + rec.name)
                .setView(input)
                .setPositiveButton("Send", (d, w) -> {

                    String msg = input.getText().toString().trim();
                    if (msg.isEmpty()) {
                        Toast.makeText(this, "Message empty!", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // fetch student mobile from DB
                    dbVehicles.child(rec.vehicleNo).child("studentMobile").get()
                            .addOnSuccessListener(snap -> {
                                String phone = snap.getValue(String.class);

                                if (phone == null || phone.trim().length() < 6) {
                                    Toast.makeText(this, "Student mobile not found", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                // Send SMS
                                try {
                                    SmsManager sms = SmsManager.getDefault();
                                    String fullMsg = "MVSR COLLEGE\n\n" + msg;
                                    sms.sendTextMessage(phone, null, fullMsg, null, null);
                                    Toast.makeText(this, "Message Sent to Student!", Toast.LENGTH_SHORT).show();
                                } catch (Exception e) {
                                    Toast.makeText(this, "SMS failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                }
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Failed to get phone: " + e.getMessage(), Toast.LENGTH_SHORT).show());

                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------- NEW: Send Message to Parent ----------------
    private void sendMessageToParent(VehicleRecord rec) {

        EditText input = new EditText(this);
        input.setHint("Type your message to parent");

        new AlertDialog.Builder(this)
                .setTitle("Message to Parent of " + rec.name)
                .setView(input)
                .setPositiveButton("Send", (d, w) -> {

                    String msg = input.getText().toString().trim();
                    if (msg.isEmpty()) {
                        Toast.makeText(this, "Message empty!", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // fetch parent mobile from DB
                    dbVehicles.child(rec.vehicleNo).child("parentMobile").get()
                            .addOnSuccessListener(snap -> {
                                String phone = snap.getValue(String.class);

                                if (phone == null || phone.trim().length() < 6) {
                                    Toast.makeText(this, "Parent mobile not found", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                // Send SMS
                                try {
                                    SmsManager sms = SmsManager.getDefault();
                                    String fullMsg = "MVSR COLLEGE\n\n" + msg;
                                    sms.sendTextMessage(phone, null, fullMsg, null, null);
                                    Toast.makeText(this, "Message Sent to Parent!", Toast.LENGTH_SHORT).show();
                                } catch (Exception e) {
                                    Toast.makeText(this, "SMS failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                }
                            })
                            .addOnFailureListener(e -> Toast.makeText(this, "Failed to get phone: " + e.getMessage(), Toast.LENGTH_SHORT).show());

                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // GATEPASS LOADING
    private void loadGatepassRequests() {

        dbGatepass.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {

                gpDisplayList.clear();
                gpKeys.clear();

                for (DataSnapshot rollSnap : snapshot.getChildren()) {

                    String roll = rollSnap.getKey();

                    for (DataSnapshot gpSnap : rollSnap.getChildren()) {

                        String name = gpSnap.child("name").getValue(String.class);
                        String reason = gpSnap.child("reason").getValue(String.class);
                        String status = gpSnap.child("status").getValue(String.class);
                        String gpId = gpSnap.getKey();

                        if (!"PENDING".equals(status)) continue;

                        gpDisplayList.add(
                                roll + " — " + name +
                                        "\nReason: " + reason +
                                        "\nStatus: " + status
                        );

                        gpKeys.add(roll + "_" + gpId);
                    }
                }

                adapterGatepass.notifyDataSetChanged();
                tvGPCount.setText(gpDisplayList.size() + " pending requests");
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // GATEPASS ITEM CLICK
    private void showGatepassActions(int pos) {

        if (pos >= gpKeys.size()) return;

        String key = gpKeys.get(pos);
        String[] parts = key.split("_");

        String roll = parts[0];
        String gpId = parts[1];

        String[] options = {"Approve", "Reject", "Cancel"};

        new AlertDialog.Builder(this)
                .setTitle("GatePass Request")
                .setItems(options, (d, w) -> {

                    if (w == 0) updateGatepassStatus(roll, gpId, "APPROVED");
                    if (w == 1) updateGatepassStatus(roll, gpId, "REJECTED");

                })
                .show();
    }

    // UPDATE GATEPASS
    private void updateGatepassStatus(String roll, String gpId, String status) {

        DatabaseReference ref = dbGatepass.child(roll).child(gpId);

        HashMap<String, Object> map = new HashMap<>();
        map.put("status", status);

        if (status.equals("APPROVED")) map.put("message", "Approved by Faculty");
        if (status.equals("REJECTED")) map.put("message", "Rejected by Faculty");

        ref.updateChildren(map)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Updated to " + status, Toast.LENGTH_SHORT).show()
                )
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }
}
