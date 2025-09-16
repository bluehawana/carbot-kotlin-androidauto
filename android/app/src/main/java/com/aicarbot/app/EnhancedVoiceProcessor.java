package com.aicarbot.app;

import android.content.Context;
import android.content.Intent;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;
import java.util.ArrayList;

public class EnhancedVoiceProcessor implements RecognitionListener {
    private static final String TAG = "EnhancedVoiceProcessor";
    private static EnhancedVoiceProcessor instance;
    private SpeechRecognizer speechRecognizer;
    private Context context;
    private VoiceProcessorListener listener;
    private boolean isListening = false;
    private Handler mainHandler;
    private AudioRecord testAudioRecord;
    private AutomaticGainControl agc;
    private NoiseSuppressor noiseSuppressor;
    private int retryCount = 0;
    private static final int MAX_RETRIES = 2;
    private String lastPartial = "";
    private long lastPartialTime = 0;
    
    // Audio monitoring
    private Thread audioMonitorThread;
    private boolean isMonitoring = false;
    
    public interface VoiceProcessorListener {
        void onVoiceReady();
        void onVoiceStart();
        void onVoiceResult(String result);
        void onVoiceError(String error);
        void onPartialResult(String partial);
        void onAudioLevel(float level);
    }
    
    private EnhancedVoiceProcessor(Context context) {
        this.context = context.getApplicationContext();
        this.mainHandler = new Handler(Looper.getMainLooper());
        initializeSpeechRecognizer();
        testAudioCapture();
    }
    
    public static synchronized EnhancedVoiceProcessor getInstance(Context context) {
        if (instance == null) {
            instance = new EnhancedVoiceProcessor(context);
        }
        return instance;
    }
    
    private void testAudioCapture() {
        // Test if we can capture audio directly
        try {
            int bufferSize = AudioRecord.getMinBufferSize(
                16000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            );
            
            testAudioRecord = new AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                16000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize * 2
            );
            
            if (testAudioRecord.getState() == AudioRecord.STATE_INITIALIZED) {
                Log.d(TAG, "Direct audio capture available - can monitor levels");
                
                // Try to enable AGC if available
                if (AutomaticGainControl.isAvailable()) {
                    agc = AutomaticGainControl.create(testAudioRecord.getAudioSessionId());
                    if (agc != null) {
                        agc.setEnabled(true);
                        Log.d(TAG, "Automatic Gain Control enabled");
                    }
                }
                
                // Try to enable noise suppressor
                if (NoiseSuppressor.isAvailable()) {
                    noiseSuppressor = NoiseSuppressor.create(testAudioRecord.getAudioSessionId());
                    if (noiseSuppressor != null) {
                        noiseSuppressor.setEnabled(true);
                        Log.d(TAG, "Noise Suppressor enabled");
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize audio monitoring", e);
        }
    }
    
    private void startAudioMonitoring() {
        if (testAudioRecord == null || testAudioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
            return;
        }
        
        isMonitoring = true;
        audioMonitorThread = new Thread(() -> {
            try {
                testAudioRecord.startRecording();
                short[] buffer = new short[1024];
                
                while (isMonitoring) {
                    int read = testAudioRecord.read(buffer, 0, buffer.length);
                    if (read > 0) {
                        // Calculate RMS
                        double sum = 0;
                        for (int i = 0; i < read; i++) {
                            sum += buffer[i] * buffer[i];
                        }
                        double rms = Math.sqrt(sum / read);
                        float db = (float)(20 * Math.log10(rms / 32768.0));
                        
                        // Check if we're getting actual audio
                        if (rms > 100) { // Threshold for detecting speech
                            Log.d(TAG, "Audio detected! RMS: " + rms + ", dB: " + db);
                        }
                        
                        // Notify UI of audio levels
                        if (listener != null) {
                            mainHandler.post(() -> listener.onAudioLevel(db));
                        }
                    }
                    
                    Thread.sleep(50); // Update every 50ms
                }
            } catch (Exception e) {
                Log.e(TAG, "Audio monitoring error", e);
            } finally {
                if (testAudioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                    testAudioRecord.stop();
                }
            }
        });
        audioMonitorThread.start();
    }
    
    private void stopAudioMonitoring() {
        isMonitoring = false;
        if (audioMonitorThread != null) {
            try {
                audioMonitorThread.join(500);
            } catch (InterruptedException e) {
                Log.w(TAG, "Audio monitor thread interrupted");
            }
        }
    }
    
    private void initializeSpeechRecognizer() {
        try {
            if (speechRecognizer != null) {
                speechRecognizer.destroy();
            }
            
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
        
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            
            // Use command and search model for simple commands
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, 
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
            intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.getPackageName());
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            
            // Optimize for car voice commands (more forgiving to avoid NO_MATCH)
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1000);
            
            isListening = true;
            
            // Start monitoring audio levels
            startAudioMonitoring();
            
            speechRecognizer.startListening(intent);
            Log.d(TAG, "Started listening for speech");
        } catch (Exception e) {
            Log.e(TAG, "Failed to start listening", e);
            isListening = false;
            stopAudioMonitoring();
            notifyError("Failed to start voice recognition: " + e.getMessage());
        }
    }
    
    public synchronized void stopListening() {
        if (!isListening) return;
        
        try {
            stopAudioMonitoring();
            if (speechRecognizer != null) {
                speechRecognizer.stopListening();
            }
            isListening = false;
            Log.d(TAG, "Stopped listening");
        } catch (Exception e) {
            Log.e(TAG, "Error stopping listening", e);
        }
    }
    
    public void destroy() {
        stopListening();
        if (testAudioRecord != null) {
            testAudioRecord.release();
            testAudioRecord = null;
        }
        if (agc != null) {
            agc.release();
            agc = null;
        }
        if (noiseSuppressor != null) {
            noiseSuppressor.release();
            noiseSuppressor = null;
        }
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
    
    // RecognitionListener implementation
    @Override
    public void onReadyForSpeech(Bundle params) {
        Log.d(TAG, "Ready for speech - speak now!");
        notifyOnMainThread(() -> {
            if (listener != null) {
                listener.onVoiceReady();
            }
        });
    }
    
    @Override
    public void onBeginningOfSpeech() {
        Log.d(TAG, "Speech detected!");
        notifyOnMainThread(() -> {
            if (listener != null) {
                listener.onVoiceStart();
            }
        });
    }
    
    @Override
    public void onRmsChanged(float rmsdB) {
        // This is called frequently with audio level
        if (rmsdB > 0) {
            Log.v(TAG, "RMS from recognizer: " + rmsdB);
        }
    }
    
    @Override
    public void onBufferReceived(byte[] buffer) {
        // Not used
    }
    
    @Override
    public void onEndOfSpeech() {
        Log.d(TAG, "End of speech");
        stopAudioMonitoring();
    }
    
    @Override
    public void onError(int error) {
        isListening = false;
        stopAudioMonitoring();
        
        String errorMessage = getErrorText(error);
        Log.e(TAG, "Speech recognition error: " + errorMessage + " (code: " + error + ")");
        
        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
            // Use recent partial as final if available
            if (!lastPartial.isEmpty() && (System.currentTimeMillis() - lastPartialTime) < 1000) {
                final String result = lastPartial;
                lastPartial = "";
                notifyOnMainThread(() -> {
                    if (listener != null) listener.onVoiceResult(result);
                });
                return;
            }
            // Silent auto-retry a couple of times to avoid showing errors
            if (retryCount < MAX_RETRIES) {
                retryCount++;
                Log.w(TAG, "No match/timeout, retrying (" + retryCount + "/" + MAX_RETRIES + ")");
                mainHandler.postDelayed(this::startListening, 350);
                return;
            }
            // After retries, reset and notify minimal error
            retryCount = 0;
            notifyError("No speech detected");
        } else {
            retryCount = 0;
            notifyError(errorMessage);
        }
    }
    
    @Override
    public void onResults(Bundle results) {
        isListening = false;
        stopAudioMonitoring();
        retryCount = 0;
        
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
            Log.w(TAG, "No speech matches returned");
            notifyError("No speech detected");
        }
    }
    
    @Override
    public void onPartialResults(Bundle partialResults) {
        ArrayList<String> partialMatches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (partialMatches != null && !partialMatches.isEmpty()) {
            String partial = partialMatches.get(0);
            Log.d(TAG, "Partial result: " + partial);
            
            // Store for possible fallback
            lastPartial = partial;
            lastPartialTime = System.currentTimeMillis();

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
