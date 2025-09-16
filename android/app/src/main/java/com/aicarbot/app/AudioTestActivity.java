package com.aicarbot.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Button;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.AudioFormat;
import android.util.Log;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.speech.SpeechRecognizer;

public class AudioTestActivity extends Activity {
    private static final String TAG = "AudioTest";
    private TextView statusText;
    private Button testButton;
    private AudioRecord audioRecord;
    private boolean isRecording = false;
    private static final int SAMPLE_RATE = 16000;
    private static final int PERMISSION_REQUEST_RECORD_AUDIO = 1;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Simple UI
        statusText = new TextView(this);
        statusText.setPadding(20, 20, 20, 20);
        testButton = new Button(this);
        testButton.setText("Test Microphone");
        testButton.setOnClickListener(v -> testMicrophone());
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.addView(statusText);
        layout.addView(testButton);
        setContentView(layout);
        
        checkPermissions();
    }
    
    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PERMISSION_REQUEST_RECORD_AUDIO);
            } else {
                runDiagnostics();
            }
        } else {
            runDiagnostics();
        }
    }
    
    private void runDiagnostics() {
        StringBuilder status = new StringBuilder();
        status.append("=== AUDIO DIAGNOSTICS ===\n\n");
        
        // Check speech recognition availability
        status.append("Speech Recognition Available: ")
              .append(SpeechRecognizer.isRecognitionAvailable(this))
              .append("\n\n");
        
        // Check audio record permission
        boolean hasPermission = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        status.append("RECORD_AUDIO Permission: ")
              .append(hasPermission ? "GRANTED" : "DENIED")
              .append("\n\n");
        
        // Check audio sources
        status.append("Testing Audio Sources:\n");
        int[] sources = {
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.DEFAULT
        };
        String[] sourceNames = {"MIC", "VOICE_RECOGNITION", "DEFAULT"};
        
        for (int i = 0; i < sources.length; i++) {
            boolean works = testAudioSource(sources[i]);
            status.append("• ").append(sourceNames[i]).append(": ")
                  .append(works ? "✓ WORKS" : "✗ FAILED")
                  .append("\n");
        }
        
        statusText.setText(status.toString());
    }
    
    private boolean testAudioSource(int audioSource) {
        try {
            int bufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            );
            
            if (bufferSize <= 0) {
                return false;
            }
            
            AudioRecord test = new AudioRecord(
                audioSource,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            );
            
            boolean works = test.getState() == AudioRecord.STATE_INITIALIZED;
            test.release();
            return works;
        } catch (Exception e) {
            Log.e(TAG, "Failed to test audio source " + audioSource, e);
            return false;
        }
    }
    
    private void testMicrophone() {
        if (isRecording) {
            stopRecording();
        } else {
            startRecording();
        }
    }
    
    private void startRecording() {
        try {
            int bufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            );
            
            audioRecord = new AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            );
            
            if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
                statusText.setText("Failed to initialize AudioRecord!");
                return;
            }
            
            audioRecord.startRecording();
            isRecording = true;
            testButton.setText("Stop Recording");
            
            // Monitor audio levels
            new Thread(() -> {
                short[] buffer = new short[bufferSize];
                while (isRecording) {
                    int read = audioRecord.read(buffer, 0, buffer.length);
                    if (read > 0) {
                        // Calculate RMS
                        double sum = 0;
                        for (short sample : buffer) {
                            sum += sample * sample;
                        }
                        double rms = Math.sqrt(sum / buffer.length);
                        double db = 20 * Math.log10(rms / 32767.0);
                        
                        runOnUiThread(() -> {
                            statusText.setText(String.format(
                                "Recording...\nAudio Level: %.1f dB\nBuffer size: %d\nSamples read: %d",
                                db, bufferSize, read
                            ));
                        });
                    }
                    
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            }).start();
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to start recording", e);
            statusText.setText("Error: " + e.getMessage());
        }
    }
    
    private void stopRecording() {
        isRecording = false;
        if (audioRecord != null) {
            audioRecord.stop();
            audioRecord.release();
            audioRecord = null;
        }
        testButton.setText("Test Microphone");
        runDiagnostics();
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                runDiagnostics();
            } else {
                statusText.setText("Microphone permission denied!");
            }
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isRecording) {
            stopRecording();
        }
    }
}