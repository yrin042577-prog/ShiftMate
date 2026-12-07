package com.example.shiftmate;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.content.ContentValues;
import android.database.Cursor;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "shiftmate.db";
    private static final int DATABASE_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE jobs (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "title TEXT NOT NULL, " +
                        "employer TEXT NOT NULL, " +
                        "hourly_rate REAL NOT NULL DEFAULT 0, " +
                        "location TEXT NOT NULL, " +
                        "latitude REAL, " +
                        "longitude REAL, " +
                        "employment_type TEXT NOT NULL, " +
                        "working_days TEXT NOT NULL, " +
                        "shift_time TEXT NOT NULL, " +
                        "description TEXT NOT NULL DEFAULT ''" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE saved_jobs (" +
                        "job_id INTEGER PRIMARY KEY, " +
                        "saved_at TEXT NOT NULL, " +
                        "FOREIGN KEY(job_id) REFERENCES jobs(id) ON DELETE CASCADE" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE applications (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "job_id INTEGER NOT NULL, " +
                        "applied_at TEXT NOT NULL, " +
                        "status TEXT NOT NULL DEFAULT 'Pending', " +
                        "FOREIGN KEY(job_id) REFERENCES jobs(id) ON DELETE CASCADE" +
                        ")"
        );

        db.execSQL(
                "CREATE TABLE availability (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "day_of_week INTEGER NOT NULL, " +
                        "time_period TEXT NOT NULL, " +
                        "is_available INTEGER NOT NULL DEFAULT 0, " +
                        "UNIQUE(day_of_week, time_period)" +
                        ")"
        );
    }
    public long insertJob(
            String title,
            String employer,
            double hourlyRate,
            String location,
            String employmentType,
            String workingDays,
            String shiftTime,
            String description
    ) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("employer", employer);
        values.put("hourly_rate", hourlyRate);
        values.put("location", location);
        values.put("employment_type", employmentType);
        values.put("working_days", workingDays);
        values.put("shift_time", shiftTime);
        values.put("description", description);

        return db.insert("jobs", null, values);
    }
    public Cursor getAllJobs() {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                "jobs",
                new String[]{"id","title","employer","hourly_rate","latitude",
                        "longitude","working_days","shift_time"},
                null,
                null,
                null,
                null,
                "id ASC"
        );
    }
    public int updateJobHourlyRate(long jobId, double hourlyRate) {
        ContentValues values = new ContentValues();
        values.put("hourly_rate", hourlyRate);

        SQLiteDatabase db = getWritableDatabase();
        return db.update(
                "jobs",
                values,
                "id = ?",
                new String[]{String.valueOf(jobId)}
        );
    }
    public int updateJobCoordinates(long jobId, double latitude, double longitude) {
        ContentValues values = new ContentValues();
        values.put("latitude", latitude);
        values.put("longitude", longitude);

        SQLiteDatabase db = getWritableDatabase();
        return db.update(
                "jobs",
                values,
                "id = ?",
                new String[]{String.valueOf(jobId)}
        );
    }
    public int deleteJob(long jobId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                "jobs",
                "id = ?",
                new String[]{String.valueOf(jobId)}
        );
    }
    public long saveJob(long jobId) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("job_id", jobId);
        values.put("saved_at", String.valueOf(System.currentTimeMillis()));

        return db.insertWithOnConflict(
                "saved_jobs",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );
    }

    public int removeSavedJob(long jobId) {
        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                "saved_jobs",
                "job_id = ?",
                new String[]{String.valueOf(jobId)}
        );
    }

    public Cursor getSavedJobs() {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT jobs.id, jobs.title, jobs.employer, " +
                        "jobs.hourly_rate, jobs.location, " +
                        "jobs.working_days, jobs.shift_time, saved_jobs.saved_at " +
                        "FROM saved_jobs " +
                        "INNER JOIN jobs ON jobs.id = saved_jobs.job_id " +
                        "ORDER BY saved_jobs.saved_at DESC",
                null
        );
    }
    public Cursor getJobById(long jobId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                "jobs",
                null,
                "id = ?",
                new String[]{String.valueOf(jobId)},
                null,
                null,
                null
        );
    }
    public long applyForJob(long jobId) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("job_id", jobId);
        values.put("applied_at", String.valueOf(System.currentTimeMillis()));
        values.put("status", "Pending");

        return db.insert("applications", null, values);
    }

    public Cursor getApplications() {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT applications.id AS application_id, " +
                        "applications.job_id AS job_id, " +
                        "jobs.title AS title, " +
                        "jobs.employer AS employer, " +
                        "applications.applied_at AS applied_at, " +
                        "applications.status AS status " +
                        "FROM applications " +
                        "INNER JOIN jobs ON jobs.id = applications.job_id " +
                        "ORDER BY applications.applied_at DESC",
                null
        );
    }

    public int updateApplicationStatus(long applicationId, String status) {
        if (!"Pending".equals(status)
                && !"Confirmed".equals(status)
                && !"Completed".equals(status)) {
            throw new IllegalArgumentException("Invalid application status: " + status);
        }

        ContentValues values = new ContentValues();
        values.put("status", status);

        SQLiteDatabase db = getWritableDatabase();
        return db.update(
                "applications",
                values,
                "id = ?",
                new String[]{String.valueOf(applicationId)}
        );
    }
    public long setAvailability(
            int dayOfWeek,
            String timePeriod,
            boolean isAvailable
    ) {
        if (dayOfWeek < 1 || dayOfWeek > 7) {
            throw new IllegalArgumentException("dayOfWeek must be 1-7");
        }

        if (!"Morning".equals(timePeriod)
                && !"Afternoon".equals(timePeriod)
                && !"Evening".equals(timePeriod)) {
            throw new IllegalArgumentException("Invalid time period: " + timePeriod);
        }

        ContentValues values = new ContentValues();
        values.put("day_of_week", dayOfWeek);
        values.put("time_period", timePeriod);
        values.put("is_available", isAvailable ? 1 : 0);

        SQLiteDatabase db = getWritableDatabase();
        return db.insertWithOnConflict(
                "availability",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
        );
    }

    public Cursor getAvailability() {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                "availability",
                new String[]{"day_of_week", "time_period", "is_available"},
                null,
                null,
                null,
                null,
                "day_of_week ASC, time_period ASC"
        );
    }

    public int deleteAvailability(int dayOfWeek, String timePeriod) {
        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                "availability",
                "day_of_week = ? AND time_period = ?",
                new String[]{String.valueOf(dayOfWeek), timePeriod}
        );
    }
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE jobs ADD COLUMN latitude REAL");
            db.execSQL("ALTER TABLE jobs ADD COLUMN longitude REAL");
        }
    }
}