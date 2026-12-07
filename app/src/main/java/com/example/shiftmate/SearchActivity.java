package com.example.shiftmate;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.ArrayList;
import java.util.Locale;

public class SearchActivity extends AppCompatActivity {

    private FusedLocationProviderClient fusedLocationClient;
    private TextView currentLocationView;
    private ListView jobsList;
    private final ArrayList<Long> jobIds = new ArrayList<>();
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_search);

        currentLocationView = findViewById(R.id.tvCurrentLocation);
        jobsList = findViewById(R.id.listJobs);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                permissions -> {
                    boolean fineGranted = Boolean.TRUE.equals(
                            permissions.get(Manifest.permission.ACCESS_FINE_LOCATION));
                    boolean coarseGranted = Boolean.TRUE.equals(
                            permissions.get(Manifest.permission.ACCESS_COARSE_LOCATION));

                    if (fineGranted || coarseGranted) {
                        showCurrentLocation();
                    } else {
                        currentLocationView.setText(
                                "Location permission denied. You can still browse jobs.");
                    }
                }
        );

        Button locationButton = findViewById(R.id.btnUseLocation);
        locationButton.setOnClickListener(v -> requestLocationPermission());

        jobsList.setOnItemClickListener((parent, view, position, rowId) -> {
            Intent intent = new Intent(
                    SearchActivity.this,
                    JobDetailsActivity.class
            );
            intent.putExtra("job_id", jobIds.get(position));
            startActivity(intent);
        });

        loadJobs(null, null);
    }

    private void requestLocationPermission() {
        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (fineGranted || coarseGranted) {
            showCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void showCurrentLocation() {
        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            currentLocationView.setText("Location permission is required.");
            return;
        }

        fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                null
        ).addOnSuccessListener(this, location -> {
            if (location == null) {
                currentLocationView.setText(
                        "Location unavailable. Check emulator location settings.");
                return;
            }

            currentLocationView.setText(String.format(
                    Locale.getDefault(),
                    "Current location: %.5f, %.5f",
                    location.getLatitude(),
                    location.getLongitude()
            ));

            loadJobs(location.getLatitude(), location.getLongitude());
        }).addOnFailureListener(this, error ->
                currentLocationView.setText("Could not get location."));
    }

    private void loadJobs(Double currentLatitude, Double currentLongitude) {
        ArrayList<String> jobLabels = new ArrayList<>();
        jobIds.clear();

        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        try {
            try (Cursor cursor = databaseHelper.getAllJobs()) {
                while (cursor.moveToNext()) {
                    long jobId = cursor.getLong(
                            cursor.getColumnIndexOrThrow("id"));
                    String title = cursor.getString(
                            cursor.getColumnIndexOrThrow("title"));
                    String employer = cursor.getString(
                            cursor.getColumnIndexOrThrow("employer"));
                    double hourlyRate = cursor.getDouble(
                            cursor.getColumnIndexOrThrow("hourly_rate"));

                    String distanceLabel = "";
                    int latitudeColumn = cursor.getColumnIndexOrThrow("latitude");
                    int longitudeColumn = cursor.getColumnIndexOrThrow("longitude");

                    if (currentLatitude != null
                            && currentLongitude != null
                            && !cursor.isNull(latitudeColumn)
                            && !cursor.isNull(longitudeColumn)) {
                        double jobLatitude = cursor.getDouble(latitudeColumn);
                        double jobLongitude = cursor.getDouble(longitudeColumn);
                        float[] distanceResults = new float[1];

                        Location.distanceBetween(
                                currentLatitude,
                                currentLongitude,
                                jobLatitude,
                                jobLongitude,
                                distanceResults
                        );

                        distanceLabel = String.format(
                                Locale.getDefault(),
                                " | %.1f km away",
                                distanceResults[0] / 1000f
                        );
                    }

                    jobIds.add(jobId);
                    jobLabels.add(
                            title + " - " + employer
                                    + " | RM" + hourlyRate + "/hour"
                                    + distanceLabel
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
    }
}