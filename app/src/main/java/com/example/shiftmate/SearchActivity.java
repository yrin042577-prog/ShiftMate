package com.example.shiftmate;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class SearchActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_search);

        ListView jobsList = findViewById(R.id.listJobs);
        ArrayList<String> jobLabels = new ArrayList<>();
        ArrayList<Long> jobIds = new ArrayList<>();

        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        try {
            try (Cursor cursor = databaseHelper.getAllJobs()) {
                while (cursor.moveToNext()) {
                    long jobId = cursor.getLong(
                            cursor.getColumnIndexOrThrow("id")
                    );
                    String title = cursor.getString(
                            cursor.getColumnIndexOrThrow("title")
                    );
                    String employer = cursor.getString(
                            cursor.getColumnIndexOrThrow("employer")
                    );
                    double hourlyRate = cursor.getDouble(
                            cursor.getColumnIndexOrThrow("hourly_rate")
                    );

                    jobIds.add(jobId);
                    jobLabels.add(
                            title + " - " + employer + " | RM" + hourlyRate + "/hour"
                    );
                }
            }
        } finally {
            databaseHelper.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                jobLabels
        );
        jobsList.setAdapter(adapter);

        jobsList.setOnItemClickListener((parent, view, position, rowId) -> {
            Intent intent = new Intent(
                    SearchActivity.this,
                    JobDetailsActivity.class
            );
            intent.putExtra("job_id", jobIds.get(position));
            startActivity(intent);
        });
    }
}