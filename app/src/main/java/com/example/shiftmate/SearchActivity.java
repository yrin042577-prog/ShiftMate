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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
        boolean[][] availableTimes = new boolean[8][3];

        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        try {
            try (Cursor availabilityCursor = databaseHelper.getAvailability()) {
                while (availabilityCursor.moveToNext()) {
                    int day = availabilityCursor.getInt(
                            availabilityCursor.getColumnIndexOrThrow("day_of_week"));
                    String period = availabilityCursor.getString(
                            availabilityCursor.getColumnIndexOrThrow("time_period"));
                    int periodIndex = findPeriodIndex(period);

                    if (day >= 1 && day <= 7 && periodIndex >= 0) {
                        availableTimes[day][periodIndex] =
                                availabilityCursor.getInt(
                                        availabilityCursor.getColumnIndexOrThrow("is_available")) == 1;
                    }
                }
            }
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
                    String workingDays = cursor.getString(
                            cursor.getColumnIndexOrThrow("working_days"));
                    String shiftTime = cursor.getString(
                            cursor.getColumnIndexOrThrow("shift_time"));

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
                    String availabilityLabel =
                            isAvailabilityMatch(workingDays, shiftTime, availableTimes)
                                    ? " | Availability: Match"
                                    : " | Availability: No match";

                    jobIds.add(jobId);
                    jobLabels.add(
                            title + " - " + employer
                                    + " | RM" + hourlyRate + "/hour"
                                    + distanceLabel
                                    + availabilityLabel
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
    private boolean isAvailabilityMatch(
            String workingDays,
            String shiftTime,
            boolean[][] availableTimes
    ) {
        if (workingDays == null || shiftTime == null) {
            return false;
        }

        String[] days = workingDays.split("(?i)\\s*(?:,|&|/|\\band\\b)\\s*");
        ArrayList<Integer> periods = getRequiredPeriodIndexes(shiftTime);

        if (periods.isEmpty()) {
            return false;
        }

        for (String day : days) {
            int dayIndex = findDayIndex(day);
            if (dayIndex < 1) {
                return false;
            }

            for (int periodIndex : periods) {
                if (!availableTimes[dayIndex][periodIndex]) {
                    return false;
                }
            }
        }

        return true;
    }

    private ArrayList<Integer> getRequiredPeriodIndexes(String shiftTime) {
        ArrayList<Integer> periods = new ArrayList<>();
        if (shiftTime == null) {
            return periods;
        }

        Matcher matcher = Pattern.compile(
                "(?i)(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM)\\s*-\\s*" +
                        "(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM)"
        ).matcher(shiftTime.trim());

        if (matcher.matches()) {
            int startHour12 = Integer.parseInt(matcher.group(1));
            int startMinute = matcher.group(2) == null
                    ? 0 : Integer.parseInt(matcher.group(2));
            int endHour12 = Integer.parseInt(matcher.group(4));
            int endMinute = matcher.group(5) == null
                    ? 0 : Integer.parseInt(matcher.group(5));

            if (startHour12 < 1 || startHour12 > 12
                    || endHour12 < 1 || endHour12 > 12
                    || startMinute > 59 || endMinute > 59) {
                return periods;
            }

            int start = to24Hour(startHour12, matcher.group(3)) * 60 + startMinute;
            int end = to24Hour(endHour12, matcher.group(6)) * 60 + endMinute;

            if (end <= start) {
                return periods;
            }
            if (start < 12 * 60 && end > 0) {
                periods.add(0);
            }
            if (start < 18 * 60 && end > 12 * 60) {
                periods.add(1);
            }
            if (start < 24 * 60 && end > 18 * 60) {
                periods.add(2);
            }

            return periods;
        }

        String[] periodNames = shiftTime.split("(?i)\\s*(?:,|&|/|\\band\\b)\\s*");
        for (String periodName : periodNames) {
            int index = findPeriodIndex(periodName);
            if (index < 0) {
                return new ArrayList<>();
            }
            if (!periods.contains(index)) {
                periods.add(index);
            }
        }

        return periods;
    }

    private int to24Hour(int hour, String amPm) {
        hour %= 12;
        if ("PM".equalsIgnoreCase(amPm)) {
            hour += 12;
        }
        return hour;
    }

    private int findDayIndex(String day) {
        if (day == null) {
            return -1;
        }

        switch (day.trim().toLowerCase(Locale.ROOT)) {
            case "monday": return 1;
            case "tuesday": return 2;
            case "wednesday": return 3;
            case "thursday": return 4;
            case "friday": return 5;
            case "saturday": return 6;
            case "sunday": return 7;
            default: return -1;
        }
    }

    private int findPeriodIndex(String period) {
        if (period == null) {
            return -1;
        }

        switch (period.trim().toLowerCase(Locale.ROOT)) {
            case "morning": return 0;
            case "afternoon": return 1;
            case "evening": return 2;
            default: return -1;
        }
    }
}