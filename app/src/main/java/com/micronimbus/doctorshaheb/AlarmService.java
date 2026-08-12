package com.micronimbus.doctorshaheb;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AlarmService extends Service {

    private static final String TAG = "AlarmService";
    public static final String CHANNEL_ID = "medicine_reminder_channel";

    private MediaPlayer mediaPlayer;
    private PowerManager.WakeLock wakeLock;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String medicineName = intent.getStringExtra("medicineName");
        int alarmId = intent.getIntExtra("alarmId", 0);
        if (medicineName == null) medicineName = "your medicine";

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "doctorshaheb:MedicineAlarmWakeLock");
            wakeLock.acquire(60 * 1000L);
        }

        createNotificationChannel();

        Intent notificationIntent = new Intent(this, MedicineTime.class);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, alarmId, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Medicine Time!")
                .setContentText("Take your medicine: " + medicineName)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(contentIntent)
                .setFullScreenIntent(contentIntent, true)
                .setAutoCancel(true)
                .setOngoing(true);

        startForeground(1, builder.build());

        ensureAlarmVolumeAudible();
        playAlarmSound();

        return START_NOT_STICKY;
    }

    /**
     * If the device's dedicated Alarm stream is muted or very low, boost it.
     * USAGE_ALARM audio routes to this stream, separate from ringer/media volume —
     * it's the #1 reason an alarm plays "silently" even though the code runs fine.
     */
    private void ensureAlarmVolumeAudible() {
        AudioManager audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audioManager == null) return;
        int current = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
        if (current <= 0 && max > 0) {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, (int) (max * 0.7), 0);
            } catch (SecurityException e) {
                Log.w(TAG, "Could not raise alarm volume: " + e.getMessage());
            }
        }
    }

    private void playAlarmSound() {
        try {
            if (mediaPlayer != null) {
                if (mediaPlayer.isPlaying()) mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }

            // Build manually (instead of MediaPlayer.create) so the ALARM audio
            // attributes are applied BEFORE prepare() — setting them afterward
            // often fails to re-route the stream on many devices/OEM skins.
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());

            AssetFileDescriptor afd = getResources().openRawResourceFd(R.raw.alarm_sound);
            if (afd != null) {
                mediaPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                afd.close();
            }

            mediaPlayer.setLooping(true);
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error what=" + what + " extra=" + extra);
                return true;
            });
            mediaPlayer.setOnPreparedListener(MediaPlayer::start);
            mediaPlayer.prepareAsync();
        } catch (Exception e) {
            Log.e(TAG, "Failed to play alarm sound", e);
            stopSelf();
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return;

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Medicine Reminder", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Alerts you when it's time to take your medicine");
            channel.enableVibration(true);
            manager.createNotificationChannel(channel);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        super.onDestroy();
    }
}