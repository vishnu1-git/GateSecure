package com.example.gatesecure;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class qr_stud extends AppCompatActivity {

    TextView tvPending, tvRejected, tvName, tvRoll, tvReason;
    View layoutApproved;

    DatabaseReference gpRef;
    String studentRoll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.qr_stud1);

        tvPending = findViewById(R.id.tvPending);
        tvRejected = findViewById(R.id.tvRejected);

        tvName = findViewById(R.id.tvName);
        tvRoll = findViewById(R.id.tvRoll);
        tvReason = findViewById(R.id.tvReason);

        layoutApproved = findViewById(R.id.layoutApproved);

        studentRoll = getIntent().getStringExtra("roll");

        if (studentRoll == null) {
            Toast.makeText(this, "Roll not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        gpRef = FirebaseDatabase.getInstance().getReference("GatePass").child(studentRoll);

        loadGatepassStatus();
    }

    private void loadGatepassStatus() {

        gpRef.limitToLast(1).addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!snapshot.exists()) {
                    tvPending.setVisibility(View.VISIBLE);
                    tvPending.setText("No GatePass Request Found");
                    return;
                }

                for (DataSnapshot gp : snapshot.getChildren()) {

                    String status = gp.child("status").getValue(String.class);
                    String name = gp.child("name").getValue(String.class);
                    String roll = gp.child("roll").getValue(String.class);
                    String reason = gp.child("reason").getValue(String.class);

                    updateUI(status, name, roll, reason);
                }
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateUI(String status, String name, String roll, String reason) {

        // Hide all first
        tvPending.setVisibility(View.GONE);
        tvRejected.setVisibility(View.GONE);
        layoutApproved.setVisibility(View.GONE);

        switch (status) {

            case "PENDING":
                tvPending.setVisibility(View.VISIBLE);
                break;

            case "REJECTED":
                tvRejected.setVisibility(View.VISIBLE);
                break;

            case "APPROVED":
                layoutApproved.setVisibility(View.VISIBLE);

                tvName.setText("Name: " + name);
                tvRoll.setText("Roll Number: " + roll);
                tvReason.setText("Reason: " + reason);

                break;
        }
    }
}
