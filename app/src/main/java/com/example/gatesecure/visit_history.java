package com.example.gatesecure;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;

public class visit_history extends AppCompatActivity {

    ListView listHistory;
    ArrayList<String> historyList;
    ArrayAdapter<String> adapter;

    String vehicleNo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.visit_history);

        listHistory = findViewById(R.id.listHistory);
        historyList = new ArrayList<>();

        // Get vehicle number from previous page
        vehicleNo = getIntent().getStringExtra("vehicleNo");

        if (vehicleNo == null) {
            Toast.makeText(this, "No Vehicle Registered!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        adapter = new ArrayAdapter<>(
                visit_history.this,
                android.R.layout.simple_list_item_1,
                historyList
        );

        listHistory.setAdapter(adapter);

        DatabaseReference ref = FirebaseDatabase.getInstance()
                .getReference("History")
                .child(vehicleNo);

        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                historyList.clear();

                for (DataSnapshot item : snapshot.getChildren()) {
                    String event = item.getValue(String.class);
                    if (event != null) historyList.add(event);
                }

                // Show most recent events first
                Collections.reverse(historyList);

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(DatabaseError error) {

            }
        });
    }
}
