#!/bin/bash

echo "=== Capturing Voice Recognition Logs ==="
echo "Please reproduce the issue now (tap microphone, speak 'Hello my car')"
echo "Press Ctrl+C when done"
echo ""

# Clear previous logs
adb logcat -c

# Capture logs with voice-related tags
adb logcat -v time \
    CarBotMainActivity:V \
    VoiceProcessor:V \
    SimpleVoiceTest:V \
    AudioTest:V \
    SpeechRecognizer:V \
    RecognitionService:V \
    AudioRecord:V \
    AudioFlinger:V \
    *:S