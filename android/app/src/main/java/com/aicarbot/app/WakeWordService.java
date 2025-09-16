package com.aicarbot.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.aicarbot.app.config.PicovoiceConfig;

public class WakeWordService extends Service {
    private static final String TAG = "WakeWordService";
    private static final String CHANNEL_ID = "carbot_wake_channel";
    private static final int NOTIF_ID = 1001;

    public interface Listener {
        void onWake();
        void onError(String error);
    }

    private final IBinder binder = new LocalBinder();
    private Listener listener;
    private WakeWordDetectorWrapper detector;
    private boolean active = false;

    public class LocalBinder extends Binder {
        public WakeWordService getService() { return WakeWordService.this; }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(NOTIF_ID, buildNotification("Listening for \"Hello my car\""));

        detector = WakeWordDetectorWrapper.getInstance(getApplicationContext());
        detector.setListener(new WakeWordDetectorWrapper.WakeWordListener() {
            @Override public void onWakeWordDetected() {
                if (listener != null) listener.onWake();
            }
            @Override public void onError(String error) {
                if (listener != null) listener.onError(error);
            }
        });

        // Initialize with configured key and sensitivity
        try {
            PicovoiceConfig cfg = new PicovoiceConfig(getApplicationContext());
            String key = cfg.getAccessKey();
            float sens = cfg.getSensitivity();
            detector.setSensitivity(sens);
            detector.initialize(key);
        } catch (Exception e) {
            Log.e(TAG, "Initialization error", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Keep running until explicitly stopped
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopListening();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    public void setListener(Listener l) { this.listener = l; }

    public void startListening() {
        if (active) return;
        detector.startListening();
        active = true;
        updateNotification("Listening for \"Hello my car\"");
    }

    public void stopListening() {
        if (!active) return;
        detector.stopListening();
        active = false;
        updateNotification("Wake word paused");
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "CarBot Wake Word",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Wake word detection running");
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification(String text) {
        Intent notifyIntent = new Intent(this, MainActivity.class);
        notifyIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, notifyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("CarBot")
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
    }

    private void updateNotification(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        nm.notify(NOTIF_ID, buildNotification(text));
    }
}
