package com.micronimbus.doctorshaheb;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Calendar;
import java.util.List;

public class MedicineTime extends AppCompatActivity {

    private AlarmDatabaseHelper dbHelper;
    private LinearLayout alarmContainer;
    private EditText etMedicineName;
    private Button btnPickTime, btnAddAlarm;
    private TextView tvSelectedTime;

    private int selectedHour = -1;
    private int selectedMinute = -1;

    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_time);

        // If this screen was opened by tapping the alarm notification, stop the
        // ringing service now that the user has acknowledged it.
        stopService(new Intent(this, AlarmService.class));

        ImageButton backBtn = findViewById(R.id.back);
        backBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        dbHelper = new AlarmDatabaseHelper(this);

        etMedicineName = findViewById(R.id.etMedicineName);
        btnPickTime = findViewById(R.id.btnPickTime);
        btnAddAlarm = findViewById(R.id.btnAddAlarm);
        tvSelectedTime = findViewById(R.id.tvSelectedTime);
        alarmContainer = findViewById(R.id.alarmContainer);

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!granted) {
                        Toast.makeText(this, "Notifications are off — you won't see medicine alerts", Toast.LENGTH_LONG).show();
                    }
                });

        btnPickTime.setOnClickListener(v -> showTimePickerDialog());

        btnAddAlarm.setOnClickListener(v -> {
            String medicineName = etMedicineName.getText().toString().trim();
            if (medicineName.isEmpty()) {
                Toast.makeText(this, "Enter medicine name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedHour == -1 || selectedMinute == -1) {
                Toast.makeText(this, "Pick a time first", Toast.LENGTH_SHORT).show();
                return;
            }

            long id = dbHelper.addAlarm(new MedicineAlarm(0, medicineName, selectedHour, selectedMinute));
            AlarmUtils.setAlarm(this, (int) id, medicineName, selectedHour, selectedMinute);

            Toast.makeText(this, "Alarm Added", Toast.LENGTH_SHORT).show();

            etMedicineName.setText("");
            tvSelectedTime.setText("No time selected");
            selectedHour = -1;
            selectedMinute = -1;

            loadAlarms();
        });

        loadAlarms();
        requestNotificationPermission();
        requestExactAlarmPermissionIfNeeded();
        requestIgnoreBatteryOptimizations();
    }

    private void showTimePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute1) -> {
                    selectedHour = hourOfDay;
                    selectedMinute = minute1;
                    tvSelectedTime.setText(String.format("Selected time: %02d:%02d", selectedHour, selectedMinute));
                }, hour, minute, true);
        timePickerDialog.show();
    }

    private void loadAlarms() {
        alarmContainer.removeAllViews();
        List<MedicineAlarm> alarms = dbHelper.getAllAlarms();
        for (MedicineAlarm alarm : alarms) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);

            TextView text = new TextView(this);
            text.setText(alarm.medicineName + " at " + String.format("%02d:%02d", alarm.hour, alarm.minute));
            text.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(v -> openEditDialog(alarm));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(v -> {
                AlarmUtils.cancelAlarm(this, alarm.id);
                dbHelper.deleteAlarm(alarm.id);
                Toast.makeText(this, "Alarm Deleted", Toast.LENGTH_SHORT).show();
                loadAlarms();
            });

            row.addView(text);
            row.addView(edit);
            row.addView(delete);

            alarmContainer.addView(row);
        }
    }

    private void openEditDialog(MedicineAlarm alarm) {
        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    alarm.hour = hourOfDay;
                    alarm.minute = minute;
                    dbHelper.updateAlarm(alarm);
                    AlarmUtils.setAlarm(this, alarm.id, alarm.medicineName, hourOfDay, minute);
                    Toast.makeText(this, "Alarm Updated", Toast.LENGTH_SHORT).show();
                    loadAlarms();
                }, alarm.hour, alarm.minute, true);
        timePickerDialog.show();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void requestExactAlarmPermissionIfNeeded() {
        if (!AlarmUtils.canScheduleExact(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("Allow exact alarms")
                    .setMessage("To ring at the exact time you pick, DoctorShaheb needs the \"Alarms & reminders\" permission. Without it, reminders may be delayed by the system.")
                    .setPositiveButton("Open Settings", (d, w) -> AlarmUtils.requestExactAlarmPermission(this))
                    .setNegativeButton("Later", null)
                    .show();
        }
    }

    private void requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            String packageName = getPackageName();
            if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
                Intent intent = new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                startActivity(intent);
            }
        }
    }
}