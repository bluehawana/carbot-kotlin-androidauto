package com.aicarbot.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.view.View;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.content.Intent;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.Locale;
import java.util.List;
import android.content.pm.PackageManager;
import android.Manifest;
import android.os.Build;
import android.support.v4.media.MediaBrowserCompat;
import android.support.v4.media.session.MediaControllerCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.Context;
import android.util.Log;
import android.os.Handler;
import com.google.android.material.button.MaterialButton;
import com.aicarbot.app.config.PicovoiceConfig;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    
    private static final String TAG = "CarBotMainActivity";
    private MediaBrowserCompat mediaBrowser;
    private MediaControllerCompat mediaController;
    private VoiceTriggerReceiver voiceTriggerReceiver;
    private CarBotApiService apiService;
    private CloudAIService cloudAIService;
    private boolean backendConnected = false;
    
    private static final int PERMISSION_REQUEST_RECORD_AUDIO = 1;
    private static final int PERMISSION_REQUEST_ALL = 2;
    private TextView statusText;
    private TextView connectionText;
    private MaterialButton voiceButton;
    private MaterialButton demoButton;
    private MaterialButton settingsButton;
    private MaterialButton helpButton;
    private LinearLayout voiceAnimation;
    private View connectionStatus;
    private VoiceProcessor voiceProcessor;
    private EnhancedVoiceProcessor enhancedVoiceProcessor;
    private TextToSpeech textToSpeech;
    private boolean isListening = false;
    private boolean isAwake = false;
    private boolean ttsSpeaking = false;
    private WakeWordDetectorWrapper wakeWordDetector;
    private PicovoiceConfig picovoiceConfig;
    private boolean wakeWordActive = false;
    private WakeWordService wakeService;
    private boolean wakeBound = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // Initialize views
        initializeViews();
        
        // Initialize API services
        apiService = new CarBotApiService();
        cloudAIService = new CloudAIService(this);
        try {
            android.content.SharedPreferences prefs = getSharedPreferences("cloud_ai_prefs", MODE_PRIVATE);
            String serverUrl = prefs.getString("server_url", "");
            if (serverUrl != null && !serverUrl.trim().isEmpty()) {
                apiService.setServerUrl(serverUrl.trim());
                Log.d(TAG, "Using configured Server URL: " + serverUrl.trim());
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to load Server URL from prefs", e);
        }
        
        // Test backend connection
        testBackendConnection();
        
        // Initialize MediaSession integration (optional - app works without it)
        try {
            initializeMediaSession();
            
            // Register voice trigger receiver
            voiceTriggerReceiver = new VoiceTriggerReceiver();
            IntentFilter filter = new IntentFilter("com.aicarbot.app.VOICE_TRIGGER");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(voiceTriggerReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(voiceTriggerReceiver, filter);
            }
        } catch (Exception e) {
            Log.e(TAG, "MediaSession initialization failed, continuing without it", e);
        }
        
        // Start and bind the foreground Wake Word service
        try {
            Intent svc = new Intent(this, WakeWordService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc);
            } else {
                startService(svc);
            }
            bindService(svc, wakeConn, Context.BIND_AUTO_CREATE);
        } catch (Exception e) {
            Log.e(TAG, "Failed to start wake service", e);
        }
        
        // Check for audio permission
        Log.d(TAG, "Checking audio permissions...");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ArrayList<String> permissionsNeeded = new ArrayList<>();
            
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.RECORD_AUDIO);
            }
            
            // Check for POST_NOTIFICATIONS permission on Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS);
                }
            }
            
            if (!permissionsNeeded.isEmpty()) {
                Log.w(TAG, "Requesting permissions: " + permissionsNeeded);
                requestPermissions(permissionsNeeded.toArray(new String[0]), PERMISSION_REQUEST_ALL);
            } else {
                Log.d(TAG, "All permissions already granted");
                initializeSpeechComponents();
            }
        } else {
            Log.d(TAG, "Pre-M device, no runtime permissions needed");
            initializeSpeechComponents();
        }
    }
    
    private void initializeViews() {
        statusText = findViewById(R.id.statusText);
        connectionText = findViewById(R.id.connectionText);
        voiceButton = findViewById(R.id.voiceButton);
        demoButton = findViewById(R.id.demoButton);
        settingsButton = findViewById(R.id.settingsButton);
        helpButton = findViewById(R.id.helpButton);
        voiceAnimation = findViewById(R.id.voiceAnimation);
        connectionStatus = findViewById(R.id.connectionStatus);
        MaterialButton wakeToggleButton = findViewById(R.id.wakeToggleButton);
        
        // Set click listeners
        voiceButton.setOnClickListener(v -> startListening());
        demoButton.setOnClickListener(v -> {
            statusText.setText("🚗 Demo Mode: Simulating 'Hello my car' command");
            processCommand("Hello my car");
        });
        settingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
        });
        helpButton.setOnClickListener(v -> {
            // Launch simple voice test for debugging
            Intent intent = new Intent(this, SimpleVoiceTest.class);
            startActivity(intent);
        });
        
        // Visible wake toggle
        wakeToggleButton.setOnClickListener(v -> toggleWakeWordDetection());
    }
    
    private void testBackendConnection() {
        updateConnectionStatus("⚡ Connecting to AI backend...", false);
        
        apiService.checkHealth(new CarBotApiService.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    Log.d(TAG, "Backend connection successful: " + response);
                    backendConnected = true;
                    updateConnectionStatus("✅ Connected to AI backend", true);
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Log.w(TAG, "Backend connection failed: " + error);
                    backendConnected = false;
                    if (cloudAIService.hasApiKey()) {
                        updateConnectionStatus("✅ Direct AI mode (cloud)", true);
                    } else {
                        updateConnectionStatus("⚠️ Offline demo mode (set API key in Settings)", false);
                    }
                });
            }
        });
    }
    
    private void updateConnectionStatus(String message, boolean connected) {
        connectionText.setText(message);
        connectionStatus.setBackgroundResource(connected ? 
            R.drawable.status_indicator_green : R.drawable.status_indicator);
        try {
            TextView badge = findViewById(R.id.connectionBadge);
            if (badge != null) {
                badge.setText(connected ? (message.contains("Direct AI") ? "Direct Cloud" : "Backend") : "Offline");
            }
        } catch (Exception ignored) {}
    }
    
    private void showVoiceAnimation(boolean show) {
        voiceAnimation.setVisibility(show ? View.VISIBLE : View.GONE);
        voiceButton.setText(show ? "🎤 Listening..." : "🎤 Speak to CarBot");
        voiceButton.setEnabled(!show);
    }
    
    private void initializeMediaSession() {
        // Create MediaBrowser to connect to MediaSessionService
        mediaBrowser = new MediaBrowserCompat(this,
            new ComponentName(this, MediaSessionService.class),
            connectionCallbacks,
            null);
        
        Log.d(TAG, "MediaBrowser created");
    }
    
    private final MediaBrowserCompat.ConnectionCallback connectionCallbacks =
        new MediaBrowserCompat.ConnectionCallback() {
            @Override
            public void onConnected() {
                Log.d(TAG, "MediaBrowser connected");
                
                // Get the token for the MediaSession
                try {
                    mediaController = new MediaControllerCompat(MainActivity.this,
                        mediaBrowser.getSessionToken());
                    
                    // Set the Media Controller as the Activity's media controller
                    MediaControllerCompat.setMediaController(MainActivity.this, mediaController);
                    
                    // Don't auto-start playback - wait for user interaction
                    Log.d(TAG, "MediaController ready for user interaction");
                    
                } catch (Exception e) {
                    Log.e(TAG, "Failed to create MediaController", e);
                }
            }
            
            @Override
            public void onConnectionSuspended() {
                Log.d(TAG, "MediaBrowser connection suspended");
            }
            
            @Override
            public void onConnectionFailed() {
                Log.e(TAG, "MediaBrowser connection failed");
            }
        };
    
    private class VoiceTriggerReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String commandHint = intent.getStringExtra("command_hint");
            Log.d(TAG, "Voice trigger received with hint: " + commandHint);
            
            runOnUiThread(() -> {
                if ("next".equals(commandHint)) {
                    statusText.setText("🎤 Ready for 'next' command...");
                    processCommand("play next song");
                } else if ("previous".equals(commandHint)) {
                    statusText.setText("🎤 Ready for 'previous' command...");
                    processCommand("play previous song");
                } else {
                    statusText.setText("🎤 Voice activated! Ready for command...");
                    startListening();
                }
            });
        }
    }
    
    private void initializeSpeechComponents() {
        // Initialize TTS
        textToSpeech = new TextToSpeech(this, this);
        
        // Initialize Picovoice config
        picovoiceConfig = new PicovoiceConfig(this);
        
        // Wake word handled by WakeWordService; will start when toggled on
    
        // Check if voice recognition is available
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.setText("Voice recognition not available on this device.\nUsing demo mode instead.");
            Log.w(TAG, "Speech recognition not available");
            return;
        }
        
        // Initialize enhanced voice processor with improved handling
        try {
            // Try enhanced processor first
            enhancedVoiceProcessor = EnhancedVoiceProcessor.getInstance(this);
            enhancedVoiceProcessor.setListener(new EnhancedVoiceProcessor.VoiceProcessorListener() {
                @Override
                public void onVoiceReady() {
                    Log.d(TAG, "=== ENHANCED MICROPHONE READY - LISTENING NOW ===");
                    statusText.setText("🎤 Enhanced Listening Active!\n\nSpeak clearly: 'Hello my car'");
                    showVoiceAnimation(true);
                }
                
                @Override
                public void onVoiceStart() {
                    Log.d(TAG, "=== SPEECH DETECTED - USER IS SPEAKING ===");
                    statusText.setText("🗣️ Speech detected! Keep talking...");
                }
                
                @Override
                public void onVoiceResult(String result) {
                    Log.d(TAG, "=== SPEECH RECOGNIZED: \"" + result + "\"");
                    showVoiceAnimation(false);
                    isListening = false;
                    processCommand(result);
                    // Wake word resumes after TTS response completes
                }
                
                @Override
                public void onVoiceError(String error) {
                    Log.e(TAG, "=== ENHANCED VOICE ERROR: " + error);
                    if (error != null && (error.contains("No speech") || error.contains("no speech") || error.contains("No speech match"))) {
                        statusText.setText("Didn’t catch that. Listening again...");
                        showVoiceAnimation(true);
                        isListening = true;
                        // Auto-retry
                        enhancedVoiceProcessor.startListening();
                    } else {
                        statusText.setText("Voice issue: " + error + "\n\nTap below to try again.");
                        showVoiceAnimation(false);
                        isListening = false;
                    }
                }
                
                @Override
                public void onPartialResult(String partial) {
                    Log.d(TAG, "=== PARTIAL RESULT: \"" + partial + "\"");
                    statusText.setText("Hearing: \"" + partial + "\"...\n\nKeep speaking!");
                }
                
                @Override
                public void onAudioLevel(float level) {
                    // Show audio level in status (but don't spam the UI)
                    if (level > -30.0f) {
                        Log.v(TAG, "Audio level: " + level + " dB");
                    }
                }
            });
            
            Log.d(TAG, "Enhanced voice processor initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize enhanced voice processor, falling back to standard", e);
            
            // Fallback to regular voice processor
            try {
                voiceProcessor = VoiceProcessor.getInstance(this);
                voiceProcessor.setListener(new VoiceProcessor.VoiceProcessorListener() {
                    @Override
                    public void onVoiceReady() {
                        Log.d(TAG, "=== MICROPHONE READY - LISTENING NOW ===");
                        statusText.setText("🎤 Listening... Say something!\n\nTry: 'Hello my car'");
                        showVoiceAnimation(true);
                    }
                    
                    @Override
                    public void onVoiceStart() {
                        Log.d(TAG, "=== SPEECH DETECTED - USER IS SPEAKING ===");
                        statusText.setText("🗣️ Speaking detected... Keep talking!");
                    }
                    
                    @Override
                    public void onVoiceResult(String result) {
                        Log.d(TAG, "=== SPEECH RECOGNIZED: \"" + result + "\"");
                        showVoiceAnimation(false);
                        isListening = false;
                        processCommand(result);
                        // Wake word resumes after TTS response completes
                    }
                    
                    @Override
                    public void onVoiceError(String error) {
                        Log.e(TAG, "=== VOICE ERROR: " + error);
                        if (error != null && (error.contains("No speech") || error.contains("no speech") || error.contains("No speech match"))) {
                            statusText.setText("Didn’t catch that. Listening again...");
                            showVoiceAnimation(true);
                            isListening = true;
                            voiceProcessor.startListening();
                        } else {
                            statusText.setText("Voice issue: " + error + "\n\nTap below to speak!");
                            showVoiceAnimation(false);
                            isListening = false;
                        }
                    }
                    
                    @Override
                    public void onPartialResult(String partial) {
                        Log.d(TAG, "=== PARTIAL RESULT: \"" + partial + "\"");
                        statusText.setText("Hearing: \"" + partial + "\"...");
                    }
                });
                
                Log.d(TAG, "Standard voice processor initialized successfully");
            } catch (Exception e2) {
                Log.e(TAG, "Failed to initialize any voice processor", e2);
                statusText.setText("Voice processor initialization failed.\nUsing demo mode.");
            }
        }
    }
    
    private void startListening() {
        if (isListening) {
            Log.w(TAG, "Already listening, ignoring start request");
            return;
        }
        
        Log.d(TAG, "=== STARTING VOICE RECOGNITION ===");
        Log.d(TAG, "Enhanced voice processor available: " + (enhancedVoiceProcessor != null));
        Log.d(TAG, "Standard voice processor available: " + (voiceProcessor != null));
        Log.d(TAG, "Speech recognition available: " + SpeechRecognizer.isRecognitionAvailable(this));
        
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.setText("❌ Speech recognition not available!\n\nPlease check:\n• Google app is installed\n• Speech services are enabled");
            return;
        }
        
        // Try enhanced processor first
        if (enhancedVoiceProcessor != null) {
            statusText.setText("🎤 Starting enhanced voice recognition...\n\nSpeak loudly and clearly!");
            isListening = true;
            Log.d(TAG, "Using enhanced voice processor");
            enhancedVoiceProcessor.startListening();
        } else if (voiceProcessor != null) {
            statusText.setText("🎤 Starting voice recognition...\n\nPlease speak clearly!");
            isListening = true;
            Log.d(TAG, "Using standard voice processor");
            voiceProcessor.startListening();
        } else {
            statusText.setText("❌ Voice processors not initialized!\n\nPlease restart the app.");
            Log.e(TAG, "No voice processors available");
        }
    }
    
    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = textToSpeech.setLanguage(Locale.US);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e(TAG, "TTS language not supported");
            }
            
            // Set slower speech rate for better clarity in car environment
            textToSpeech.setSpeechRate(0.85f); // 85% of normal speed
            textToSpeech.setPitch(1.0f); // Normal pitch

            // Track TTS speaking and chain flows
            textToSpeech.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                    ttsSpeaking = true;
                }

                @Override
                public void onDone(String utteranceId) {
                    ttsSpeaking = false;
                    if ("UTT_WAKE".equals(utteranceId)) {
                        runOnUiThread(() -> startListening());
                    } else if ("UTT_RESPONSE".equals(utteranceId)) {
                        runOnUiThread(() -> {
                            isAwake = false;
                            if (wakeWordActive && wakeService != null && !isListening) {
                                wakeService.startListening();
                                statusText.append("\n\n\ud83d\udc42 Listening for wake word...");
                            }
                        });
                    }
                }

                @Override
                public void onError(String utteranceId) {
                    ttsSpeaking = false;
                }
            });

            // Don't speak on init
            
            // Auto-start wake word detection if available
            if (wakeWordDetector != null && picovoiceConfig.isValidKeyConfigured()) {
                new Handler().postDelayed(() -> {
                    if (!wakeWordActive) {
                        toggleWakeWordDetection();
                    }
                }, 2000);
            }
        }
    }
    
    private void processCommand(String command) {
        statusText.setText("You: \"" + command + "\"\n\n🤖 Thinking...");
        
        Log.d(TAG, "=== PROCESSING COMMAND: " + command);

        // Prefer direct cloud if configured and backend not connected
        if (cloudAIService != null && cloudAIService.hasApiKey() && !backendConnected) {
            cloudAIService.generateResponse(command, new CloudAIService.AiCallback() {
                @Override
                public void onSuccess(String aiResponse) {
                    runOnUiThread(() -> {
                        statusText.setText("You: \"" + command + "\"\n\nCarBot: " + aiResponse + "\n\n💬 Ready for next question!");
                        speakResponse(aiResponse);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Log.e(TAG, "Cloud AI failed: " + error);
                        String fallbackResponse = generateResponse(command);
                        statusText.setText("You: \"" + command + "\"\n\nCarBot (offline): " + fallbackResponse + "\n\n💬 Ready for next question!");
                        speakResponse(fallbackResponse);
                    });
                }
            });
            return;
        }

        // Else use backend (or as primary when connected)
        apiService.sendVoiceCommand(command, new CarBotApiService.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    try {
                        Log.d(TAG, "=== API SUCCESS! Response: " + response);
                        
                        // Parse JSON response
                        com.google.gson.JsonParser parser = new com.google.gson.JsonParser();
                        com.google.gson.JsonObject jsonResponse = parser.parse(response).getAsJsonObject();
                        
                        String aiResponse = "I heard: " + command;
                        if (jsonResponse.has("response")) {
                            aiResponse = jsonResponse.get("response").getAsString();
                            Log.d(TAG, "=== GOT AI RESPONSE: " + aiResponse);
                        } else if (jsonResponse.has("message")) {
                            aiResponse = jsonResponse.get("message").getAsString();
                            Log.d(TAG, "=== GOT MESSAGE: " + aiResponse);
                        }
                        
                        statusText.setText("You: \"" + command + "\"\n\nCarBot: " + aiResponse + "\n\n💬 Ready for next question!");
                        speakResponse(aiResponse);
                        
                    } catch (Exception e) {
                        Log.e(TAG, "=== ERROR parsing API response: " + response, e);
                        String fallbackResponse = generateResponse(command);
                        statusText.setText("You: \"" + command + "\"\n\nCarBot: " + fallbackResponse + "\n\n💬 Ready for next question!");
                        speak(fallbackResponse);
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Log.e(TAG, "=== API CALL FAILED: " + error);
                    if (cloudAIService != null && cloudAIService.hasApiKey()) {
                        cloudAIService.generateResponse(command, new CloudAIService.AiCallback() {
                            @Override
                            public void onSuccess(String aiResponse) {
                                statusText.setText("You: \"" + command + "\"\n\nCarBot: " + aiResponse + "\n\n💬 Ready for next question!");
                                speakResponse(aiResponse);
                            }
                            @Override
                            public void onError(String err2) {
                                String fallbackResponse = generateResponse(command);
                                statusText.setText("You: \"" + command + "\"\n\nCarBot (offline): " + fallbackResponse + "\n\n💬 Ready for next question!");
                                speakResponse(fallbackResponse);
                            }
                        });
                    } else {
                        String fallbackResponse = generateResponse(command);
                        statusText.setText("You: \"" + command + "\"\n\nCarBot (offline): " + fallbackResponse + "\n\n💬 Ready for next question!");
                        speakResponse(fallbackResponse);
                    }
                });
            }
        });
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
    
    private String generateResponse(String command) {
        command = command.toLowerCase();
        
        if (command.contains("hello") && command.contains("car")) {
            return "Hello! CarBot activated! I'm your intelligent car assistant. I can help with navigation, weather, music, calls, and car controls. What would you like me to do?";
        } else if (command.contains("hello") || command.contains("hi")) {
            return "Hello! I'm CarBot, your AI car assistant. How can I help you today?";
        } else if (command.contains("weather")) {
            return "I'd love to check the weather for you! Please make sure I'm connected to the internet and try again.";
        } else if (command.contains("navigate") || command.contains("directions")) {
            return "I can help with navigation! Where would you like to go?";
        } else if (command.contains("music") || command.contains("play")) {
            return "I can control your music. What would you like to listen to?";
        } else if (command.contains("call")) {
            return "I can make calls for you. Who would you like to call?";
        } else if (command.contains("temperature") || command.contains("climate")) {
            return "I can adjust the climate. What temperature would you prefer?";
        } else if (command.contains("status") || command.contains("car")) {
            return "All car systems are functioning normally. How else can I assist you?";
        } else {
            return "I heard: \"" + command + "\". I'm still learning! Try asking about navigation, weather, music, calls, or car status.";
        }
    }
    
    private void speak(String text) {
        if (textToSpeech != null) {
            android.os.Bundle params = new android.os.Bundle();
            textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, params, "UTT_GENERIC");
        }
    }

    private void speakResponse(String text) {
        if (textToSpeech != null) {
            android.os.Bundle params = new android.os.Bundle();
            textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, params, "UTT_RESPONSE");
        }
    }
    
    private void showSettings() {
        statusText.setText("⚙️ Settings panel coming soon!\n\nHere you'll be able to:\n• Configure voice settings\n• Adjust AI personality\n• Manage car integrations\n• Update server settings");
    }
    
    private void showHelp() {
        statusText.setText("❓ CarBot Help\n\nTry saying:\n• \"Hello my car\" - Activate CarBot\n• \"What's the weather?\" - Get weather info\n• \"Navigate to...\" - Get directions\n• \"Play music\" - Control music\n• \"Call someone\" - Make phone calls\n\nTap the demo button to test without speaking!");
    }
    
    @Override
    protected void onStart() {
        super.onStart();
        if (mediaBrowser != null && !mediaBrowser.isConnected()) {
            try {
                mediaBrowser.connect();
            } catch (Exception e) {
                Log.e(TAG, "Failed to connect MediaBrowser", e);
            }
        }
    }
    
    @Override
    protected void onStop() {
        super.onStop();
        if (MediaControllerCompat.getMediaController(this) != null) {
            MediaControllerCompat.getMediaController(this).unregisterCallback(controllerCallback);
        }
        if (mediaBrowser != null && mediaBrowser.isConnected()) {
            mediaBrowser.disconnect();
        }
        if (wakeBound) {
            try { unbindService(wakeConn); } catch (Exception ignored) {}
            wakeBound = false;
        }
    }
    
    private MediaControllerCompat.Callback controllerCallback =
        new MediaControllerCompat.Callback() {
            @Override
            public void onPlaybackStateChanged(PlaybackStateCompat state) {
                Log.d(TAG, "Playback state changed: " + state.getState());
            }
        };
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Unregister voice trigger receiver
        if (voiceTriggerReceiver != null) {
            try {
                unregisterReceiver(voiceTriggerReceiver);
            } catch (Exception e) {
                Log.w(TAG, "Failed to unregister receiver", e);
            }
        }
        
        // Clean up MediaBrowser
        if (mediaBrowser != null && mediaBrowser.isConnected()) {
            mediaBrowser.disconnect();
        }
        
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        if (enhancedVoiceProcessor != null) {
            enhancedVoiceProcessor.destroy();
        }
        if (voiceProcessor != null) {
            voiceProcessor.destroy();
        }
        if (wakeWordDetector != null) {
            wakeWordDetector.destroy();
        }
    }
    
    // Bind to wake service and react on wake
    private final android.content.ServiceConnection wakeConn = new android.content.ServiceConnection() {
        @Override
        public void onServiceConnected(android.content.ComponentName name, android.os.IBinder service) {
            WakeWordService.LocalBinder binder = (WakeWordService.LocalBinder) service;
            wakeService = binder.getService();
            wakeBound = true;
            wakeService.setListener(new WakeWordService.Listener() {
                @Override public void onWake() {
                    runOnUiThread(() -> {
                        if (ttsSpeaking || isListening || isAwake) return;
                        if (wakeWordActive && wakeService != null) wakeService.stopListening();
                        isAwake = true;
                        statusText.setText("🎙️ Listening for your command...");
                        startListening();
                    });
                }
                @Override public void onError(String error) {
                    Log.e(TAG, "Wake service error: " + error);
                }
            });
        }
        @Override
        public void onServiceDisconnected(android.content.ComponentName name) {
            wakeBound = false;
            wakeService = null;
        }
    };
    
    private void toggleWakeWordDetection() {
        if (!wakeBound || wakeService == null) {
            statusText.setText("❌ Wake word detector not initialized!\n\nPlease restart the app.");
            return;
        }
        
        if (wakeWordActive) {
            // Stop wake word detection
            wakeService.stopListening();
            wakeWordActive = false;
            voiceButton.setText("🎤 Speak to CarBot");
            statusText.setText("🔇 Wake word detection STOPPED\n\nLong press voice button to re-enable.\n\nTap to speak manually.");
            updateConnectionStatus("🔇 Wake word: OFF", false);
            try {
                MaterialButton btn = findViewById(R.id.wakeToggleButton);
                if (btn != null) btn.setText("Wake: OFF");
            } catch (Exception ignored) {}
        } else {
            // Start wake word detection
            wakeService.startListening();
            wakeWordActive = true;
            voiceButton.setText("🎙️ Listening for wake word...");
            statusText.setText("👂 Wake word detection ACTIVE!\n\nSay \"Hello my car\" to activate.");
            updateConnectionStatus("✅ Wake word: ON", true);
            try {
                MaterialButton btn = findViewById(R.id.wakeToggleButton);
                if (btn != null) btn.setText("Wake: ON");
            } catch (Exception ignored) {}
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_RECORD_AUDIO || requestCode == PERMISSION_REQUEST_ALL) {
            boolean audioGranted = false;
            
            for (int i = 0; i < permissions.length; i++) {
                if (permissions[i].equals(Manifest.permission.RECORD_AUDIO)) {
                    audioGranted = grantResults[i] == PackageManager.PERMISSION_GRANTED;
                    break;
                }
            }
            
            if (audioGranted) {
                initializeSpeechComponents();
            } else {
                statusText.setText("❌ Microphone permission denied\n\nPlease enable microphone access in Settings to use voice commands.\n\nYou can still use the Demo button!");
            }
        }
    }
}
