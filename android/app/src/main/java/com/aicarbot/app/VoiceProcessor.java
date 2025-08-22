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

public class VoiceProcessor implements RecognitionListener {
    private static final String TAG = "VoiceProcessor";
    private static VoiceProcessor instance;
    private SpeechRecognizer speechRecognizer;
    private Context context;
    private VoiceProcessorListener listener;
    private boolean isListening = false;
    private int retryCount = 0;
    private static final int MAX_RETRIES = 3;
    private Handler mainHandler;

    public interface VoiceProcessorListener {
        void onVoiceReady();
        void onVoiceStart();
        void onVoiceResult(String result);
        void onVoiceError(String error);
        void onPartialResult(String partial);
    }

    private VoiceProcessor(Context context) {
        this.context = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
        initializeSpeechRecognizer();
    }

    public static synchronized VoiceProcessor getInstance(Context context) {
        if (instance == null) {
            instance = new VoiceProcessor(context);
        }
        return instance;
    }

    private void initializeSpeechRecognizer() {
        try {
            if (speechRecognizer != null) {
                speechRecognizer.destroy();
            }
            
            // Check if speech recognition is available
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                Log.e(TAG, "Speech recognition is not available on this device");
                notifyError("Speech recognition not available. Please check Google app is installed and updated.");
                return;
            }
            
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
            speechRecognizer.setRecognitionListener(this);
            Log.d(TAG, "SpeechRecognizer initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize SpeechRecognizer", e);
        }
    }

    public void setListener(VoiceProcessorListener listener) {
        this.listener = listener;
    }

    public synchronized void startListening() {
        if (isListening) {
            Log.w(TAG, "Already listening, ignoring start request");
            return;
        }

        if (speechRecognizer == null) {
            Log.e(TAG, "SpeechRecognizer is null, attempting to reinitialize");
            initializeSpeechRecognizer();
            if (speechRecognizer == null) {
                notifyError("Failed to initialize speech recognizer");
                return;
            }
        }
        
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            notifyError("Speech recognition not available. Please ensure Google app is installed and updated.");
            return;
        }

        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
            intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.getPackageName());
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            
            // Use Google app for speech recognition
            // Comment out package restriction to allow system to choose the best recognizer
            // intent.setPackage("com.google.android.googlequicksearchbox");
            
            // Optimized timeout settings for better recognition
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000);

            isListening = true;
            speechRecognizer.startListening(intent);
            Log.d(TAG, "Started listening for speech");
        } catch (Exception e) {
            Log.e(TAG, "Failed to start listening", e);
            isListening = false;
            notifyError("Failed to start voice recognition: " + e.getMessage());
        }
    }

    public synchronized void stopListening() {
        if (!isListening) return;
        
        try {
            if (speechRecognizer != null) {
                speechRecognizer.stopListening();
            }
            isListening = false;
            retryCount = 0;
            Log.d(TAG, "Stopped listening");
        } catch (Exception e) {
            Log.e(TAG, "Error stopping listening", e);
        }
    }

    public void destroy() {
        stopListening();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        instance = null;
    }

    private void notifyOnMainThread(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            mainHandler.post(action);
        }
    }

    private void notifyError(String error) {
        Log.e(TAG, "Voice error: " + error);
        notifyOnMainThread(() -> {
            if (listener != null) {
                listener.onVoiceError(error);
            }
        });
    }

    private void retryIfNeeded(String error) {
        if (retryCount < MAX_RETRIES && 
            (error.contains("No speech match") || error.contains("Network") || error.contains("timeout"))) {
            
            retryCount++;
            Log.w(TAG, "Retrying voice recognition, attempt " + retryCount + "/" + MAX_RETRIES);
            
            // Wait a bit before retrying
            mainHandler.postDelayed(() -> {
                if (!isListening) {
                    startListening();
                }
            }, 1000);
        } else {
            retryCount = 0;
            notifyError(error);
        }
    }

    // RecognitionListener implementation
    @Override
    public void onReadyForSpeech(Bundle params) {
        Log.d(TAG, "Ready for speech");
        notifyOnMainThread(() -> {
            if (listener != null) {
                listener.onVoiceReady();
            }
        });
    }

    @Override
    public void onBeginningOfSpeech() {
        Log.d(TAG, "Beginning of speech detected");
        notifyOnMainThread(() -> {
            if (listener != null) {
                listener.onVoiceStart();
            }
        });
    }

    @Override
    public void onRmsChanged(float rmsdB) {
        // Optional: could use this for voice level indicators
    }

    @Override
    public void onBufferReceived(byte[] buffer) {
        // Not used for SpeechRecognizer
    }

    @Override
    public void onEndOfSpeech() {
        Log.d(TAG, "End of speech");
    }

    @Override
    public void onError(int error) {
        isListening = false;
        String errorMessage = getErrorText(error);
        Log.e(TAG, "Speech recognition error: " + errorMessage + " (code: " + error + ")");
        
        // Log additional diagnostic information
        Log.e(TAG, "Error details - isListening: " + isListening + ", retryCount: " + retryCount);
        
        // Handle specific errors with retry logic
        if (error == SpeechRecognizer.ERROR_NO_MATCH) {
            retryIfNeeded("No speech match detected - please speak clearly");
        } else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
            retryIfNeeded("Network error - retrying...");
        } else if (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
            retryIfNeeded("Speech timeout - please try speaking again");
        } else if (error == SpeechRecognizer.ERROR_AUDIO) {
            // Audio errors need reinit
            initializeSpeechRecognizer();
            retryIfNeeded("Audio error - reinitializing...");
        } else {
            notifyError(errorMessage);
        }
    }

    @Override
    public void onResults(Bundle results) {
        isListening = false;
        retryCount = 0; // Reset on success
        
        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) {
            String result = matches.get(0);
            Log.d(TAG, "Speech result: " + result);
            Log.d(TAG, "All matches: " + matches.toString());
            
            notifyOnMainThread(() -> {
                if (listener != null) {
                    listener.onVoiceResult(result);
                }
            });
        } else {
            // Use the last partial result if it's recent (within 500ms)
            if (!lastPartialResult.isEmpty() && 
                (System.currentTimeMillis() - lastPartialResultTime < 500)) {
                
                Log.w(TAG, "No final results, using recent partial result: " + lastPartialResult);
                String result = lastPartialResult;
                lastPartialResult = ""; // Clear it
                
                notifyOnMainThread(() -> {
                    if (listener != null) {
                        listener.onVoiceResult(result);
                    }
                });
            } else {
                Log.w(TAG, "No speech matches returned");
                notifyError("No speech detected");
            }
        }
    }

    private String lastPartialResult = "";
    private long lastPartialResultTime = 0;
    
    @Override
    public void onPartialResults(Bundle partialResults) {
        ArrayList<String> partialMatches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (partialMatches != null && !partialMatches.isEmpty()) {
            String partial = partialMatches.get(0);
            Log.d(TAG, "Partial result: " + partial);
            
            // Store the latest partial result
            lastPartialResult = partial;
            lastPartialResultTime = System.currentTimeMillis();
            
            notifyOnMainThread(() -> {
                if (listener != null) {
                    listener.onPartialResult(partial);
                }
            });
        }
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
        Log.d(TAG, "Speech event: " + eventType);
    }

    private String getErrorText(int errorCode) {
        switch(errorCode) {
            case SpeechRecognizer.ERROR_AUDIO:
                return "Audio recording error";
            case SpeechRecognizer.ERROR_CLIENT:
                return "Client side error";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "Insufficient permissions";
            case SpeechRecognizer.ERROR_NETWORK:
                return "Network error";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "Network timeout";
            case SpeechRecognizer.ERROR_NO_MATCH:
                return "No speech match";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "Recognition service busy";
            case SpeechRecognizer.ERROR_SERVER:
                return "Server error";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "No speech input";
            default:
                return "Unknown error " + errorCode;
        }
    }
}