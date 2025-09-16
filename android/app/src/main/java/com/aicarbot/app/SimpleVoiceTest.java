package com.aicarbot.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Button;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.content.Intent;
import java.util.ArrayList;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import android.media.AudioManager;
import android.content.Context;

public class SimpleVoiceTest extends Activity implements RecognitionListener {
    private static final String TAG = "SimpleVoiceTest";
    private TextView statusText;
    private TextView resultText;
    private Button testButton;
    private SpeechRecognizer speechRecognizer;
    private boolean isListening = false;
    private static final int PERMISSION_REQUEST_RECORD_AUDIO = 1;
    private AudioManager audioManager;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Simple UI
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(20, 20, 20, 20);
        
        statusText = new TextView(this);
        statusText.setText("Simple Voice Recognition Test\n\n");
        statusText.setTextSize(18f);
        
        resultText = new TextView(this);
        resultText.setText("Press button to start...\n");
        resultText.setTextSize(16f);
        
        testButton = new Button(this);
        testButton.setText("Start Listening");
        testButton.setOnClickListener(v -> toggleListening());
        
        layout.addView(statusText);
        layout.addView(resultText);
        layout.addView(testButton);
        setContentView(layout);
        
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        
        // Check permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PERMISSION_REQUEST_RECORD_AUDIO);
            } else {
                initializeSpeechRecognizer();
            }
        } else {
            initializeSpeechRecognizer();
        }
    }
    
    private void initializeSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.setText("Speech recognition not available!");
            testButton.setEnabled(false);
            return;
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(this);
        statusText.setText("Speech recognizer ready!\n\n");
    }
    
    private void toggleListening() {
        if (isListening) {
            stopListening();
        } else {
            startListening();
        }
    }
    
    private void startListening() {
        if (speechRecognizer == null) {
            resultText.setText("Speech recognizer not initialized!");
            return;
        }
        
        // Request audio focus
        int result = audioManager.requestAudioFocus(
            null,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        );
        
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        
        isListening = true;
        testButton.setText("Stop Listening");
        resultText.setText("Starting...\n");
        
        speechRecognizer.startListening(intent);
    }
    
    private void stopListening() {
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
        }
        isListening = false;
        testButton.setText("Start Listening");
        
        // Release audio focus
        audioManager.abandonAudioFocus(null);
    }
    
    // RecognitionListener methods
    @Override
    public void onReadyForSpeech(Bundle params) {
        Log.d(TAG, "onReadyForSpeech");
        resultText.append("Ready! Speak now...\n");
    }
    
    @Override
    public void onBeginningOfSpeech() {
        Log.d(TAG, "onBeginningOfSpeech");
        resultText.append("Speech detected!\n");
    }
    
    @Override
    public void onRmsChanged(float rmsdB) {
        // Show audio level
        if (rmsdB > 0 && isListening) {
            statusText.setText(String.format("Audio Level: %.1f dB", rmsdB));
        }
    }
    
    @Override
    public void onBufferReceived(byte[] buffer) {
        Log.d(TAG, "onBufferReceived");
    }
    
    @Override
    public void onEndOfSpeech() {
        Log.d(TAG, "onEndOfSpeech");
        resultText.append("Speech ended.\n");
    }
    
    @Override
    public void onError(int error) {
        Log.e(TAG, "onError: " + error);
        String errorText = getErrorText(error);
        resultText.append("ERROR: " + errorText + "\n");
        stopListening();
    }
    
    @Override
    public void onResults(Bundle results) {
        Log.d(TAG, "onResults");
        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) {
            resultText.append("\nRESULTS:\n");
            for (int i = 0; i < matches.size(); i++) {
                resultText.append((i + 1) + ". " + matches.get(i) + "\n");
            }
        }
        stopListening();
    }
    
    @Override
    public void onPartialResults(Bundle partialResults) {
        Log.d(TAG, "onPartialResults");
        ArrayList<String> matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) {
            resultText.setText("Hearing: \"" + matches.get(0) + "\"...\n");
        }
    }
    
    @Override
    public void onEvent(int eventType, Bundle params) {
        Log.d(TAG, "onEvent: " + eventType);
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
    
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initializeSpeechRecognizer();
            } else {
                statusText.setText("Microphone permission denied!");
                testButton.setEnabled(false);
            }
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
    }
}