package com.micronimbus.doctorshaheb;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.util.List;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            AlarmDatabaseHelper dbHelper = new AlarmDatabaseHelper(context);
            List<MedicineAlarm> alarms = dbHelper.getAllAlarms();
            for (MedicineAlarm alarm : alarms) {
                AlarmUtils.setAlarm(context, alarm.id, alarm.medicineName, alarm.hour, alarm.minute);
            }
        }
    }
}