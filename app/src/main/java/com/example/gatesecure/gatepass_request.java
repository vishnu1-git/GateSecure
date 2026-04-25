package com.example.gatesecure;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;

public class gatepass_request extends AppCompatActivity {

    EditText etNameGP, etRollGP, etReasonGP, etMessageGP;
    Button btnSubmitGP;

    DatabaseReference gpRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.gatepass_request);

        etNameGP = findViewById(R.id.etNameGP);
        etRollGP = findViewById(R.id.etRollGP);
        etReasonGP = findViewById(R.id.etReasonGP);
        etMessageGP = findViewById(R.id.etMessageGP);
        btnSubmitGP = findViewById(R.id.btnSubmitGP);

        // Get roll from previous screen
        String studentRoll = getIntent().getStringExtra("roll");
        etRollGP.setText(studentRoll);

        gpRef = FirebaseDatabase.getInstance().getReference("GatePass");

        btnSubmitGP.setOnClickListener(v -> submitGatepass());
    }

    private void submitGatepass() {

        String name = etNameGP.getText().toString().trim();
        String roll = etRollGP.getText().toString().trim();
        String reason = etReasonGP.getText().toString().trim();
        String msg = etMessageGP.getText().toString().trim();

        if (name.isEmpty()) {
            etNameGP.setError("Enter name");
            return;
        }
        if (reason.isEmpty()) {
            etReasonGP.setError("Enter reason");
            return;
        }

        String gpId = String.valueOf(System.currentTimeMillis());

        HashMap<String, Object> map = new HashMap<>();
        map.put("gpId", gpId);
        map.put("name", name);
        map.put("roll", roll);
        map.put("reason", reason);
        map.put("message", msg);
        map.put("status", "PENDING");

        gpRef.child(roll).child(gpId)
                .setValue(map)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Gatepass Requested Successfully!",
                            Toast.LENGTH_LONG).show();

                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }
}
