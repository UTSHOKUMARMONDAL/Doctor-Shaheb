package com.micronimbus.doctorshaheb;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MyBroadReciver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String medicineName = intent.getStringExtra("medicineName");
        int alarmId = intent.getIntExtra("alarmId", -1);
        int hour = intent.getIntExtra("hour", -1);
        int minute = intent.getIntExtra("minute", -1);

        // Hand off to the foreground service — it plays the alarm sound and posts
        // the notification. Doing it here directly is unreliable because the
        // receiver only gets a few seconds of guaranteed runtime.
        Intent serviceIntent = new Intent(context, AlarmService.class);
        serviceIntent.putExtra("medicineName", medicineName);
        serviceIntent.putExtra("alarmId", alarmId);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }

        // Reschedule for the same time tomorrow so it repeats daily.
        if (alarmId != -1 && hour != -1 && minute != -1) {
            AlarmUtils.setAlarm(context, alarmId, medicineName, hour, minute);
        }
    }
}