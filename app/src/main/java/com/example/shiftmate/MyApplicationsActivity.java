package com.example.shiftmate;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import java.util.TimeZone;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import androidx.appcompat.app.AlertDialog;
import android.widget.Toast;

public class MyApplicationsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_applications);




        TextView emptyMessage = findViewById(R.id.tvEmptyApplications);
        ListView applicationsList = findViewById(R.id.listApplications);
        ArrayList<String> applicationItems = new ArrayList<>();
        ArrayList<Long> applicationIds = new ArrayList<>();

        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        try {
            try (Cursor cursor = databaseHelper.getApplications()) {
                while (cursor.moveToNext()) {
                    long applicationId = cursor.getLong(
                            cursor.getColumnIndexOrThrow("application_id"));
                    applicationIds.add(applicationId);
                    String title = cursor.getString(
                            cursor.getColumnIndexOrThrow("title"));
                    String employer = cursor.getString(
                            cursor.getColumnIndexOrThrow("employer"));
                    String status = cursor.getString(
                            cursor.getColumnIndexOrThrow("status"));
                    long appliedAt = cursor.getLong(
                            cursor.getColumnIndexOrThrow("applied_at"));

                    SimpleDateFormat dateFormat =
                            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    dateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Kuala_Lumpur"));

                    String appliedDate = dateFormat.format(new Date(appliedAt));

                    applicationItems.add(
                            title + " - " + employer
                                    + "\nApplied: " + appliedDate
                                    + "\nStatus: " + status
                    );
                }
            }
        } finally {
            databaseHelper.close();
        }

        if (applicationItems.isEmpty()) {
            emptyMessage.setVisibility(View.VISIBLE);
            applicationsList.setVisibility(View.GONE);
        } else {
            emptyMessage.setVisibility(View.GONE);
            applicationsList.setVisibility(View.VISIBLE);

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_list_item_1,
                    applicationItems
            );

            applicationsList.setAdapter(adapter);

            applicationsList.setOnItemClickListener((parent, view, position, rowId) -> {
                String[] statuses = {"Pending", "Confirmed", "Completed"};

                new AlertDialog.Builder(this)
                        .setTitle("Update application status")
                        .setItems(statuses, (dialog, which) -> {
                            long applicationId = applicationIds.get(position);
                            String selectedStatus = statuses[which];

                            DatabaseHelper statusHelper = new DatabaseHelper(this);
                            int updatedRows;

                            try {
                                updatedRows = statusHelper.updateApplicationStatus(
                                        applicationId,
                                        selectedStatus
                                );
                            } finally {
                                statusHelper.close();
                            }

                            if (updatedRows > 0) {
                                recreate();
                            } else {
                                Toast.makeText(this,
                                        "Application was not found.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        })
                        .show();
            });
        }
    }
}