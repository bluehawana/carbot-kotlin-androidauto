package com.aicarbot.app;

import android.content.Context;
import android.util.Log;

import com.aicarbot.app.config.PicovoiceConfig;

/**
 * Wrapper for wake word detection that prefers Picovoice Porcupine when available,
 * and falls back to a simulated wake word detector otherwise.
 */
public class WakeWordDetectorWrapper {
    private static final String TAG = "WakeWordDetectorWrapper";
    private final Context context;
    private WakeWordListener listener;

    private SimulatedWakeWordDetector simulatedDetector;
    private PorcupineWakeWordDetector porcupineDetector;
    private boolean usePicovoice = false;
    private boolean isListening = false;
    private static WakeWordDetectorWrapper instance;

    public interface WakeWordListener {
        void onWakeWordDetected();
        void onError(String error);
    }

    private WakeWordDetectorWrapper(Context context) {
        this.context = context.getApplicationContext();
        this.simulatedDetector = SimulatedWakeWordDetector.getInstance(this.context);
        this.porcupineDetector = new PorcupineWakeWordDetector(this.context);
    }

    public static synchronized WakeWordDetectorWrapper getInstance(Context context) {
        if (instance == null) {
            instance = new WakeWordDetectorWrapper(context);
        }
        return instance;
    }

    public void setSensitivity(float s) {
        try {
            if (porcupineDetector != null) porcupineDetector.setSensitivity(s);
        } catch (Exception ignored) {}
    }

    public void setListener(WakeWordListener listener) {
        this.listener = listener;

        // Bridge simulated detector callbacks
        simulatedDetector.setListener(new SimulatedWakeWordDetector.WakeWordListener() {
            @Override
            public void onWakeWordDetected() {
                if (WakeWordDetectorWrapper.this.listener != null) {
                    WakeWordDetectorWrapper.this.listener.onWakeWordDetected();
                }
            }

            @Override
            public void onError(String error) {
                if (WakeWordDetectorWrapper.this.listener != null) {
                    WakeWordDetectorWrapper.this.listener.onError(error);
                }
            }
        });

        // Bridge porcupine detector callbacks
        porcupineDetector.setListener(new PorcupineWakeWordDetector.WakeWordListener() {
            @Override
            public void onWakeWordDetected() {
                if (WakeWordDetectorWrapper.this.listener != null) {
                    WakeWordDetectorWrapper.this.listener.onWakeWordDetected();
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Porcupine error: " + error);
                // Fallback to simulated if Porcupine fails at runtime
                usePicovoice = false;
                if (WakeWordDetectorWrapper.this.listener != null) {
                    WakeWordDetectorWrapper.this.listener.onError(error);
                }
            }
        });
    }

    public void initialize(String accessKey) {
        // Decide detector based on key + asset presence
        PicovoiceConfig cfg = new PicovoiceConfig(context);
        boolean keyOk = cfg.isValidKeyConfigured();
        boolean assetOk = porcupineDetector.isSupported();
        usePicovoice = keyOk && assetOk;

        if (usePicovoice) {
            Log.d(TAG, "Initializing Picovoice (Porcupine) wake word detector");
            porcupineDetector.initialize(accessKey);
        } else {
            if (!keyOk) Log.w(TAG, "Picovoice key not configured. Using simulated wake word detector.");
            if (!assetOk) Log.w(TAG, "Wake word model asset missing. Using simulated wake word detector.");
            Log.d(TAG, "Initializing simulated wake word detector");
            simulatedDetector.initialize(accessKey);
        }
    }

    public void startListening() {
        if (isListening) {
            Log.w(TAG, "Already listening for wake word");
            return;
        }
        if (usePicovoice) {
            Log.d(TAG, "Starting Picovoice wake word listening");
            porcupineDetector.startListening();
        } else {
            Log.d(TAG, "Starting simulated wake word listening");
            simulatedDetector.startListening();
        }
        isListening = true;
    }

    public void stopListening() {
        if (!isListening) return;
        if (usePicovoice) {
            porcupineDetector.stopListening();
        } else {
            simulatedDetector.stopListening();
        }
        isListening = false;
    }

    public void destroy() {
        stopListening();
        if (porcupineDetector != null) {
            porcupineDetector.destroy();
            porcupineDetector = null;
        }
        if (simulatedDetector != null) {
            simulatedDetector.destroy();
            simulatedDetector = null;
        }
        instance = null;
    }
}
