package com.micronimbus.doctorshaheb;

import android.app.AlarmManager;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;
import java.util.List;

public class MedicineTime extends AppCompatActivity {

    private AlarmDatabaseHelper dbHelper;
    private LinearLayout alarmContainer;
    private EditText etMedicineName;
    private Button btnPickTime, btnAddAlarm;
    private TextView tvSelectedTime;
    private ImageButton backBtn; // Fixed: Declared missing variable

    private int selectedHour = -1;
    private int selectedMinute = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_time);

        backBtn = findViewById(R.id.back);
        backBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        dbHelper = new AlarmDatabaseHelper(this);
        etMedicineName = findViewById(R.id.etMedicineName);
        btnPickTime = findViewById(R.id.btnPickTime);
        btnAddAlarm = findViewById(R.id.btnAddAlarm);
        tvSelectedTime = findViewById(R.id.tvSelectedTime);
        alarmContainer = findViewById(R.id.alarmContainer);

        btnPickTime.setOnClickListener(v -> showTimePickerDialog());

        btnAddAlarm.setOnClickListener(v -> {
            String medicineName = etMedicineName.getText().toString().trim();
            if (medicineName.isEmpty()) {
                Toast.makeText(this, "Enter medicine name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedHour == -1) {
                Toast.makeText(this, "Pick a time first", Toast.LENGTH_SHORT).show();
                return;
            }

            long id = dbHelper.addAlarm(new MedicineAlarm(0, medicineName, selectedHour, selectedMinute));
            AlarmUtils.setAlarm(this, (int) id, medicineName, selectedHour, selectedMinute);

            Toast.makeText(this, "Alarm Added", Toast.LENGTH_SHORT).show();
            etMedicineName.setText("");
            tvSelectedTime.setText("No time selected");
            selectedHour = -1;
            loadAlarms();
        });

        // Permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (!am.canScheduleExactAlarms()) startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        loadAlarms();
        requestIgnoreBatteryOptimizations();
    }

    private void showTimePickerDialog() { // Fixed: This method is now properly closed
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
            text.setTextColor(android.graphics.Color.BLACK);
            text.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(v -> openEditDialog(alarm));

            Button delete = new Button(this);
            delete.setText("Delete");
            delete.setOnClickListener(v -> {
                AlarmUtils.cancelAlarm(this, alarm.id);
                dbHelper.deleteAlarm(alarm.id);
                loadAlarms();
            });

            row.addView(text); row.addView(edit); row.addView(delete);
            alarmContainer.addView(row);
        }
    }

    private void openEditDialog(MedicineAlarm alarm) {
        new TimePickerDialog(this, (view, hour, minute) -> {
            alarm.hour = hour; alarm.minute = minute;
            dbHelper.updateAlarm(alarm);
            AlarmUtils.setAlarm(this, alarm.id, alarm.medicineName, hour, minute);
            loadAlarms();
        }, alarm.hour, alarm.minute, true).show();
    }

    private void requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        }
    }
}