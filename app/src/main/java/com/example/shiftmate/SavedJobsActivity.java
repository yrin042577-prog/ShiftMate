package com.example.shiftmate;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import android.widget.Toast;
import android.content.Intent;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class SavedJobsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_jobs);

        TextView emptyMessage = findViewById(R.id.tvEmptySavedJobs);
        ListView savedJobsList = findViewById(R.id.listSavedJobs);

        ArrayList<String> jobItems = new ArrayList<>();
        DatabaseHelper databaseHelper = new DatabaseHelper(this);
        ArrayList<Long> savedJobIds = new ArrayList<>();

        try {
            try (Cursor cursor = databaseHelper.getSavedJobs()) {
                while (cursor.moveToNext()) {
                    long jobId = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
                    savedJobIds.add(jobId);
                    savedJobIds.add(cursor.getLong(
                            cursor.getColumnIndexOrThrow("id")));
                    String title = cursor.getString(
                            cursor.getColumnIndexOrThrow("title")
                    );
                    String employer = cursor.getString(
                            cursor.getColumnIndexOrThrow("employer")
                    );
                    double hourlyRate = cursor.getDouble(
                            cursor.getColumnIndexOrThrow("hourly_rate")
                    );

                    jobItems.add(
                            title + " - " + employer + " | RM" + hourlyRate + "/hour"
                    );
                }
            }
        } finally {
            databaseHelper.close();
        }

        if (jobItems.isEmpty()) {
            emptyMessage.setVisibility(View.VISIBLE);
            savedJobsList.setVisibility(View.GONE);
        } else {
            emptyMessage.setVisibility(View.GONE);
            savedJobsList.setVisibility(View.VISIBLE);

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_list_item_1,
                    jobItems
            );
            savedJobsList.setAdapter(adapter);
            savedJobsList.setOnItemClickListener((parent, view, position, rowId) -> {
                Intent intent = new Intent(
                        SavedJobsActivity.this,
                        JobDetailsActivity.class
                );
                intent.putExtra("job_id", savedJobIds.get(position));
                startActivity(intent);
            });
            savedJobsList.setOnItemLongClickListener((parent, view, position, rowId) -> {
                long selectedJobId = savedJobIds.get(position);

                new AlertDialog.Builder(this)
                        .setTitle("Remove saved job?")
                        .setMessage("Remove this job from your saved jobs?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Remove", (dialog, which) -> {
                            DatabaseHelper removeHelper = new DatabaseHelper(this);
                            int removedRows;

                            try {
                                removedRows = removeHelper.removeSavedJob(selectedJobId);
                            } finally {
                                removeHelper.close();
                            }

                            if (removedRows > 0) {
                                Toast.makeText(this, "Job removed.", Toast.LENGTH_SHORT).show();
                                recreate();
                            } else {
                                Toast.makeText(this, "Saved job was not found.", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .show();

                return true;
            });
        }
    }
}