package com.aicarbot.app;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import ai.picovoice.porcupine.PorcupineManager;
import ai.picovoice.porcupine.PorcupineManagerCallback;

/**
 * Real wake word detector backed by Picovoice Porcupine.
 * Uses the trained phrase: "Hello My Car" via Hello-My-car_en_android_v3_0_0.ppn
 */
public class PorcupineWakeWordDetector {
    private static final String TAG = "PorcupineWake";

    // Asset file name of the trained wake word
    private static final String MODEL_ASSET = "Hello-My-car_en_android_v3_0_0.ppn";

    // Defaults tuned for car environment (adjustable)
    private float sensitivity = 0.8f; // 0.0 – 1.0
    private static final long DETECTION_DEBOUNCE_MS = 1500; // avoid double triggers

    public interface WakeWordListener {
        void onWakeWordDetected();
        void onError(String error);
    }

    private final Context context;
    private PorcupineManager porcupineManager;
    private WakeWordListener listener;
    private boolean isListening = false;
    private long lastDetectionTimeMs = 0;

    public void setSensitivity(float s) {
        if (s < 0.1f) s = 0.1f;
        if (s > 0.95f) s = 0.95f;
        this.sensitivity = s;
    }

    public PorcupineWakeWordDetector(Context context) {
        this.context = context.getApplicationContext();
    }

    public void setListener(WakeWordListener listener) {
        this.listener = listener;
    }

    public boolean isSupported() {
        // We consider support available if the asset exists
        try (InputStream ignored = context.getAssets().open(MODEL_ASSET)) {
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Wake word model asset missing: " + MODEL_ASSET, e);
            return false;
        }
    }

    public void initialize(String accessKey) {
        try {
            String keywordPath = copyAssetToInternalStorage(MODEL_ASSET);

            porcupineManager = new PorcupineManager.Builder()
                    .setAccessKey(accessKey)
                    .setKeywordPath(keywordPath)
                    .setSensitivity(sensitivity)
                    .build(context, new PorcupineManagerCallback() {
                        @Override
                        public void invoke(int keywordIndex) {
                            long now = System.currentTimeMillis();
                            if (now - lastDetectionTimeMs < DETECTION_DEBOUNCE_MS) {
                                Log.d(TAG, "Wake word ignored (debounce window)");
                                return;
                            }
                            lastDetectionTimeMs = now;
                            Log.d(TAG, "WAKE WORD DETECTED by Porcupine (index=" + keywordIndex + ")");
                            if (listener != null) listener.onWakeWordDetected();
                        }
                    });

            Log.d(TAG, "Porcupine manager initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Porcupine", e);
            if (listener != null) listener.onError("Picovoice init failed: " + e.getMessage());
        }
    }

    public void startListening() {
        if (porcupineManager == null) {
            if (listener != null) listener.onError("Porcupine not initialized");
            return;
        }
        if (isListening) return;
        try {
            porcupineManager.start();
            isListening = true;
            Log.d(TAG, "Porcupine listening started");
        } catch (Exception e) {
            Log.e(TAG, "Failed to start Porcupine", e);
            if (listener != null) listener.onError("Picovoice start failed: " + e.getMessage());
        }
    }

    public void stopListening() {
        if (porcupineManager == null) return;
        if (!isListening) return;
        try {
            porcupineManager.stop();
        } catch (Exception e) {
            Log.w(TAG, "Error stopping Porcupine", e);
        }
        isListening = false;
        Log.d(TAG, "Porcupine listening stopped");
    }

    public void destroy() {
        stopListening();
        if (porcupineManager != null) {
            try {
                porcupineManager.delete();
            } catch (Exception e) {
                Log.w(TAG, "Error deleting Porcupine", e);
            }
            porcupineManager = null;
        }
    }

    private String copyAssetToInternalStorage(String assetName) throws IOException {
        File outFile = new File(context.getFilesDir(), assetName);
        if (outFile.exists() && outFile.length() > 0) {
            return outFile.getAbsolutePath();
        }

        AssetManager am = context.getAssets();
        try (InputStream in = am.open(assetName); FileOutputStream out = new FileOutputStream(outFile)) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
        return outFile.getAbsolutePath();
    }
}
