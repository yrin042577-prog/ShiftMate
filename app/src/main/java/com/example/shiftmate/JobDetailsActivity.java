package com.example.shiftmate;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

public class JobDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_job_details);

        long jobId = getIntent().getLongExtra("job_id", -1);

        if (jobId == -1) {
            Toast.makeText(this, "Job information is missing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        TextView titleView = findViewById(R.id.tvJobTitle);
        TextView employerView = findViewById(R.id.tvEmployer);
        TextView rateView = findViewById(R.id.tvHourlyRate);
        TextView locationView = findViewById(R.id.tvLocation);
        TextView typeView = findViewById(R.id.tvEmploymentType);
        TextView daysView = findViewById(R.id.tvWorkingDays);
        TextView timeView = findViewById(R.id.tvShiftTime);
        TextView descriptionView = findViewById(R.id.tvDescription);
        Button saveButton = findViewById(R.id.btnSaveJob);
        Button applyButton = findViewById(R.id.btnApplyNow);

        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        try (Cursor cursor = databaseHelper.getJobById(jobId)) {
            if (!cursor.moveToFirst()) {
                Toast.makeText(this, "Job not found.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            titleView.setText(cursor.getString(cursor.getColumnIndexOrThrow("title")));
            employerView.setText(cursor.getString(cursor.getColumnIndexOrThrow("employer")));
            rateView.setText("RM" + cursor.getDouble(
                    cursor.getColumnIndexOrThrow("hourly_rate")) + "/hour");
            locationView.setText(cursor.getString(cursor.getColumnIndexOrThrow("location")));
            typeView.setText(cursor.getString(
                    cursor.getColumnIndexOrThrow("employment_type")));
            daysView.setText(cursor.getString(
                    cursor.getColumnIndexOrThrow("working_days")));
            timeView.setText(cursor.getString(
                    cursor.getColumnIndexOrThrow("shift_time")));
            descriptionView.setText(cursor.getString(
                    cursor.getColumnIndexOrThrow("description")));
        } finally {
            databaseHelper.close();
        }

        saveButton.setOnClickListener(v -> {
            DatabaseHelper saveHelper = new DatabaseHelper(this);
            long result = saveHelper.saveJob(jobId);
            saveHelper.close();

            if (result == -1) {
                Toast.makeText(this,
                        "Could not save. This job may already be saved.",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Job saved.", Toast.LENGTH_SHORT).show();
            }
        });
        applyButton.setOnClickListener(v -> {
            DatabaseHelper applicationHelper = new DatabaseHelper(this);
            long applicationId;

            try {
                applicationId = applicationHelper.applyForJob(jobId);
            } finally {
                applicationHelper.close();
            }

            if (applicationId == -1) {
                Toast.makeText(this,
                        "Application could not be saved.",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                        "Application submitted.",
                        Toast.LENGTH_SHORT).show();
                applyButton.setEnabled(false);
            }
        });
    }
}