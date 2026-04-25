package com.example.gatesecure;

import androidx.appcompat.app.AppCompatActivity;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.google.zxing.BarcodeFormat;

import android.content.ContentValues;
import android.provider.MediaStore;
import java.io.OutputStream;

import java.util.HashMap;

public class register_vehicle extends AppCompatActivity {

    EditText etName, etRoll, etVehicleNo, etParentMobile, etStudentMobile;
    Spinner spBranch, spSection;
    Button btnSaveVehicle, btnSaveQR, btnGenerateQR;
    ImageView ivQRPreview;

    DatabaseReference dbRef;
    String vehicleNo;

    Bitmap qrBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.register_vehicle);

        dbRef = FirebaseDatabase.getInstance().getReference("Vehicles");

        etName = findViewById(R.id.etName);
        etRoll = findViewById(R.id.etRoll);
        etVehicleNo = findViewById(R.id.etVehicleNo);
        etParentMobile = findViewById(R.id.etModel);
        etStudentMobile = findViewById(R.id.etStudentMobile);

        spBranch = findViewById(R.id.spBranch);
        spSection = findViewById(R.id.spSection);

        btnSaveVehicle = findViewById(R.id.btnSaveVehicle);
        btnSaveQR = findViewById(R.id.btnSaveQR);
        btnGenerateQR = findViewById(R.id.btnGenerateQR);

        ivQRPreview = findViewById(R.id.ivQRPreview);

        // Set Branch List
        String[] branches = {"CSE", "ECE", "EEE", "IT", "MECH", "CIVIL"};
        spBranch.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, branches));

        // Set Section List
        String[] sections = {"A", "B", "C", "D"};
        spSection.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sections));

        String incomingRoll = getIntent().getStringExtra("roll");
        if (incomingRoll != null) etRoll.setText(incomingRoll);

        btnGenerateQR.setOnClickListener(v -> generateQRButtonClicked());
        btnSaveQR.setOnClickListener(v -> saveQRImage());
        btnSaveVehicle.setOnClickListener(v -> saveVehicle());
    }

    private void generateQRButtonClicked() {

        vehicleNo = etVehicleNo.getText().toString().trim().toUpperCase();
        vehicleNo = vehicleNo.replaceAll("[^A-Za-z0-9]", "");

        if (vehicleNo.isEmpty()) {
            Toast.makeText(this, "Enter vehicle number first!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            qrBitmap = encoder.encodeBitmap(vehicleNo, BarcodeFormat.QR_CODE, 600, 600);
            ivQRPreview.setImageBitmap(qrBitmap);
            Toast.makeText(this, "QR Generated!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "QR Generation Failed!", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveQRImage() {

        if (qrBitmap == null) {
            Toast.makeText(this, "Generate QR first!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, vehicleNo + "_QR.jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GateSecure");

            OutputStream out = getContentResolver().openOutputStream(
                    getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            );

            qrBitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
            out.close();

            Toast.makeText(this, "QR Saved to Gallery!", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this, "Save Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveVehicle() {

        String name = etName.getText().toString().trim();
        String roll = etRoll.getText().toString().trim();
        String parentMobile = etParentMobile.getText().toString().trim();
        String studentMobile = etStudentMobile.getText().toString().trim();

        String branch = spBranch.getSelectedItem().toString();
        String section = spSection.getSelectedItem().toString();

        if (qrBitmap == null) {
            Toast.makeText(this, "Generate QR first!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (name.isEmpty() || roll.isEmpty() || vehicleNo.isEmpty()
                || parentMobile.isEmpty() || studentMobile.isEmpty()) {
            Toast.makeText(this, "Please fill all fields!", Toast.LENGTH_SHORT).show();
            return;
        }

        HashMap<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("roll", roll);
        map.put("vehicleNo", vehicleNo);
        map.put("parentMobile", parentMobile);
        map.put("studentMobile", studentMobile);
        map.put("branch", branch);
        map.put("section", section);
        map.put("status", "OUTSIDE");

        dbRef.child(vehicleNo).setValue(map)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Vehicle Registered Successfully!", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
