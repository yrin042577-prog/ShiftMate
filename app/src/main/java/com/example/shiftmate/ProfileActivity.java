package com.example.shiftmate;

import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {

    private final String[] days = {
            "Monday", "Tuesday", "Wednesday", "Thursday",
            "Friday", "Saturday", "Sunday"
    };

    private final String[] periods = {
            "Morning", "Afternoon", "Evening"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        boolean[][] availability = new boolean[days.length][periods.length];
        DatabaseHelper databaseHelper = new DatabaseHelper(this);

        try {
            try (Cursor cursor = databaseHelper.getAvailability()) {
                while (cursor.moveToNext()) {
                    int day = cursor.getInt(
                            cursor.getColumnIndexOrThrow("day_of_week"));
                    String period = cursor.getString(
                            cursor.getColumnIndexOrThrow("time_period"));
                    boolean isAvailable = cursor.getInt(
                            cursor.getColumnIndexOrThrow("is_available")) == 1;

                    int periodIndex = findPeriodIndex(period);
                    if (day >= 1 && day <= days.length && periodIndex >= 0) {
                        availability[day - 1][periodIndex] = isAvailable;
                    }
                }
            }
        } finally {
            databaseHelper.close();
        }

        LinearLayout container = findViewById(R.id.availabilityContainer);

        for (int dayIndex = 0; dayIndex < days.length; dayIndex++) {
            TextView dayHeading = new TextView(this);
            dayHeading.setText(days[dayIndex]);
            dayHeading.setTextSize(20);
            dayHeading.setTextColor(Color.parseColor("#173C3A"));
            container.addView(dayHeading);

            for (int periodIndex = 0; periodIndex < periods.length; periodIndex++) {
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(periods[periodIndex]);
                checkBox.setChecked(availability[dayIndex][periodIndex]);
                container.addView(checkBox);

                final int selectedDay = dayIndex + 1;
                final String selectedPeriod = periods[periodIndex];

                checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    DatabaseHelper updateHelper = new DatabaseHelper(this);
                    long result;

                    try {
                        result = updateHelper.setAvailability(
                                selectedDay,
                                selectedPeriod,
                                isChecked
                        );
                    } finally {
                        updateHelper.close();
                    }

                    if (result == -1) {
                        Toast.makeText(this,
                                "Could not save availability.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }
    }

    private int findPeriodIndex(String period) {
        for (int i = 0; i < periods.length; i++) {
            if (periods[i].equals(period)) {
                return i;
            }
        }
        return -1;
    }
}