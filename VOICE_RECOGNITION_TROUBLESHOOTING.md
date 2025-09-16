# Voice Recognition Troubleshooting Guide

## Overview
This guide helps troubleshoot voice recognition issues in the CarBot app where the app doesn't respond to voice input and only shows "dengdeng dengdeng" sounds.

## Recent Improvements Made

### 1. Enhanced Voice Processor
- Added support for on-device speech recognition (Android 12+)
- Improved error handling and logging
- Added audio level monitoring (RMS)
- Better timeout configurations for car environment

### 2. Added Diagnostic Tools
- **AudioTestActivity**: Tests microphone hardware access
- **SimpleVoiceTest**: Tests basic speech recognition functionality
- Both accessible via Settings and Help buttons in the main app

### 3. Improved Logging
- Added detailed logging at each stage of voice recognition
- Logs audio parameters when microphone becomes ready
- Shows partial results as user speaks

## Testing Steps

### 1. Basic Hardware Test
1. Open the CarBot app
2. Tap the **Settings** button to launch AudioTestActivity
3. Check the diagnostics shown:
   - Speech Recognition Available: Should be `true`
   - RECORD_AUDIO Permission: Should be `GRANTED`
   - Audio Sources: At least one should show ✓ WORKS
4. Tap "Test Microphone" and speak
   - You should see audio levels changing
   - DB values should fluctuate when you speak

### 2. Speech Recognition Test
1. From the main app, tap the **Help** button to launch SimpleVoiceTest
2. Tap "Start Listening"
3. Speak clearly (try "Hello my car")
4. You should see:
   - "Ready! Speak now..."
   - "Speech detected!" when you start speaking
   - Audio level indicators
   - Recognition results

### 3. Main App Voice Test
1. In the main CarBot app, tap the microphone button
2. Watch the status text for these stages:
   - "Starting voice recognition..."
   - "🎤 Listening... Say something!"
   - "🗣️ Speaking detected..." (when you speak)
   - Final recognition result

## Common Issues and Solutions

### Issue: "No speech match" error
**Solutions:**
1. Speak louder and clearer
2. Reduce background noise
3. Wait for "Ready" message before speaking
4. Try shorter phrases first

### Issue: "Speech recognition not available"
**Solutions:**
1. Ensure Google app is installed and updated
2. Go to Settings > Apps > Google > App info
3. Clear cache and data
4. Reinstall Google app if needed

### Issue: No audio level changes
**Solutions:**
1. Check microphone permissions in Android settings
2. Restart the device
3. Test microphone in other apps (Google Assistant)
4. Check for lint/debris in microphone hole

### Issue: "Audio recording error"
**Solutions:**
1. Close other apps using microphone
2. Disable Bluetooth if connected
3. Check Do Not Disturb settings
4. Restart the app

## Device-Specific Checks

### For Real Devices:
1. **Permissions**: Settings > Apps > CarBot > Permissions > Microphone = Allow
2. **Google Services**: Ensure Google Play Services is updated
3. **Language**: Settings > System > Languages > Ensure English (US) is available
4. **Offline Recognition**: Download offline speech recognition data:
   - Settings > System > Languages & input > On-device speech recognition
   - Download English (US) language pack

### For Emulators:
1. Enable microphone in AVD settings
2. Allow microphone access when prompted by emulator
3. Use host computer's microphone

## Debug Information to Collect

When reporting issues, please provide:

1. **Device Info:**
   - Android version
   - Device model
   - Google app version

2. **From AudioTestActivity:**
   - Screenshot of diagnostics
   - Which audio sources work

3. **From SimpleVoiceTest:**
   - Exact error messages
   - Whether partial results appear

4. **Logcat output:**
   ```bash
   adb logcat -s CarBotMainActivity:V VoiceProcessor:V SimpleVoiceTest:V AudioTest:V
   ```

## Quick Fixes to Try

1. **Force Stop and Restart:**
   ```bash
   adb shell am force-stop com.aicarbot.app
   adb shell am start -n com.aicarbot.app/.MainActivity
   ```

2. **Clear App Data:**
   ```bash
   adb shell pm clear com.aicarbot.app
   ```

3. **Check Microphone Permission:**
   ```bash
   adb shell dumpsys package com.aicarbot.app | grep -A 5 "android.permission.RECORD_AUDIO"
   ```

4. **Test with ADB:**
   ```bash
   # Test if speech recognition works at system level
   adb shell am start -a android.speech.action.RECOGNIZE_SPEECH
   ```

## Expected Behavior

When working correctly, you should see:
1. "🎤 Listening... Say something!" when microphone is ready
2. "🗣️ Speaking detected..." when you start speaking
3. "Hearing: [your words]..." showing partial results
4. Final recognition result
5. AI response from backend (or offline response)

## Next Steps

If issues persist after trying these solutions:
1. Run the diagnostic activities and note results
2. Check logcat for specific error messages
3. Try the SimpleVoiceTest to isolate the issue
4. Report findings with device info and logs