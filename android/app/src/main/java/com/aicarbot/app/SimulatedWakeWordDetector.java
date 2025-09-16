package com.aicarbot.app;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;
import java.util.ArrayList;

/**
 * Simulated wake word detector using Android's built-in speech recognition
 * Continuously listens for "Hello my car" or similar phrases
 */
public class SimulatedWakeWordDetector implements RecognitionListener {
    private static final String TAG = "SimulatedWakeWord";
    private Context context;
    private SpeechRecognizer speechRecognizer;
    private WakeWordListener listener;
    private boolean isListening = false;
    private Handler mainHandler;
    private static SimulatedWakeWordDetector instance;
    private boolean shouldRestart = true;
    
    public interface WakeWordListener {
        void onWakeWordDetected();
        void onError(String error);
    }
    
    private SimulatedWakeWordDetector(Context context) {
        this.context = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
        initializeSpeechRecognizer();
    }
    
    public static synchronized SimulatedWakeWordDetector getInstance(Context context) {
        if (instance == null) {
            instance = new SimulatedWakeWordDetector(context);
        }
        return instance;
    }
    
    public void setListener(WakeWordListener listener) {
        this.listener = listener;
    }
    
    private void initializeSpeechRecognizer() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
        speechRecognizer.setRecognitionListener(this);
        Log.d(TAG, "Speech recognizer initialized for wake word detection");
    }
    
    public void initialize(String accessKey) {
        // No initialization needed for simulated version
        Log.d(TAG, "Simulated wake word detector initialized");
    }
    
    public void startListening() {
        if (isListening) {
            Log.w(TAG, "Already listening for wake word");
            return;
        }
        
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e(TAG, "Speech recognition not available");
            if (listener != null) {
                listener.onError("Speech recognition not available");
            }
            return;
        }
        
        shouldRestart = true;
        isListening = true;
        startRecognition();
        Log.d(TAG, "Started listening for wake word");
    }
    
    private void startRecognition() {
        if (!shouldRestart || !isListening) {
            return;
        }
        
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, 
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1000);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            
            speechRecognizer.startListening(intent);
            Log.v(TAG, "Recognition started");
        } catch (Exception e) {
            Log.e(TAG, "Failed to start recognition", e);
            // Retry after a delay
            mainHandler.postDelayed(this::startRecognition, 1000);
        }
    }
    
    public void stopListening() {
        shouldRestart = false;
        isListening = false;
        
        if (speechRecognizer != null) {
            try {
                speechRecognizer.stopListening();
                speechRecognizer.cancel();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping speech recognizer", e);
            }
        }
        Log.d(TAG, "Stopped listening for wake word");
    }
    
    public void destroy() {
        stopListening();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        instance = null;
    }
    
    private String normalize(String input) {
        if (input == null) return "";
        // Lowercase, replace non-letters with space, collapse spaces, trim
        String cleaned = input.toLowerCase()
            .replaceAll("[^a-z]", " ")
            .replaceAll("\\s+", " ")
            .trim();
        return cleaned;
    }

    private boolean checkForWakeWord(String text) {
        // Only accept the exact phrase "hello my car" (case/spacing-insensitive)
        return "hello my car".equals(normalize(text));
    }

    private long lastDetectionTimeMs = 0;
    private static final long DETECTION_DEBOUNCE_MS = 3500;
    
    @Override
    public void onReadyForSpeech(Bundle params) {
        Log.v(TAG, "Ready for speech");
    }
    
    @Override
    public void onBeginningOfSpeech() {
        Log.v(TAG, "Speech started");
    }
    
    @Override
    public void onRmsChanged(float rmsdB) {
        // Audio level monitoring
    }
    
    @Override
    public void onBufferReceived(byte[] buffer) {
        // Not used
    }
    
    @Override
    public void onEndOfSpeech() {
        Log.v(TAG, "Speech ended");
    }
    
    @Override
    public void onError(int error) {
        Log.v(TAG, "Recognition error: " + error);
        
        // Restart recognition after a delay if we're still listening
        if (isListening && shouldRestart) {
            mainHandler.postDelayed(this::startRecognition, 500);
        }
    }
    
    @Override
    public void onResults(Bundle results) {
        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null) {
            for (String match : matches) {
                Log.v(TAG, "Recognition result: " + match);
                if (checkForWakeWord(match)) {
                    Log.d(TAG, "WAKE WORD DETECTED: " + match);
                    long now = System.currentTimeMillis();
                    if (now - lastDetectionTimeMs < DETECTION_DEBOUNCE_MS) {
                        Log.d(TAG, "Wake word ignored due to debounce window");
                        return;
                    }
                    lastDetectionTimeMs = now;
                    if (listener != null) {
                        listener.onWakeWordDetected();
                    }
                    // Pause wake word detection until explicitly restarted by owner
                    shouldRestart = false;
                    return;
                }
            }
        }
        
        // Continue listening
        if (isListening && shouldRestart) {
            mainHandler.postDelayed(this::startRecognition, 100);
        }
    }
    
    @Override
    public void onPartialResults(Bundle partialResults) {
        ArrayList<String> partialMatches = 
            partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (partialMatches != null && !partialMatches.isEmpty()) {
            String partial = partialMatches.get(0);
            Log.v(TAG, "Partial: " + partial);
            
            // Check partial results for wake word
            if (checkForWakeWord(partial)) {
                Log.d(TAG, "Wake word detected in partial result!");
                long now = System.currentTimeMillis();
                if (now - lastDetectionTimeMs < DETECTION_DEBOUNCE_MS) {
                    Log.d(TAG, "Partial wake word ignored due to debounce window");
                    return;
                }
                lastDetectionTimeMs = now;
                if (listener != null) {
                    listener.onWakeWordDetected();
                }
                // Stop current recognition and pause until explicitly restarted
                try { speechRecognizer.stopListening(); } catch (Exception ignore) {}
                shouldRestart = false;
            }
        }
    }
    
    @Override
    public void onEvent(int eventType, Bundle params) {
        // Not used
    }
}
