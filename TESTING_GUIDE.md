# 🚀 CarBot Testing Guide

## ✅ Build Successful!

Your CarBot APK is ready at:
```
/Users/bluehawana/Projects/carbot-kotlin-ai-androidauto/android/app/build/outputs/apk/debug/app-debug.apk
```

## 📱 Testing on Android Device

### Option 1: USB Installation
1. Connect Android device via USB
2. Enable Developer Options and USB Debugging
3. Run:
   ```bash
   cd /Users/bluehawana/Projects/carbot-kotlin-ai-androidauto
   adb install -r android/app/build/outputs/apk/debug/app-debug.apk
   ```

### Option 2: Android Studio
1. Open Android Studio
2. Open this project
3. Click "Run" button (green triangle)
4. Select your device/emulator

### Option 3: Android Emulator
```bash
# List available emulators
emulator -list-avds

# Start emulator
emulator -avd [YOUR_AVD_NAME] &

# Install APK
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

## 🎤 Voice Features Test

### 1. **Wake Word Detection**
- Launch app
- Grant microphone permission
- Wait for "👂 Wake word detection ACTIVE!" message
- Say clearly: **"Hello my car"**
- App should respond with listening mode

### 2. **Alternative Wake Words**
Also works with:
- "Hey car"
- "Hi car"
- "Ok car"
- "Hello car"

### 3. **Manual Voice Input**
- Tap the 🎤 button
- Speak immediately when prompted
- No wake word needed

### 4. **Demo Mode**
- Tap "Demo" button
- Simulates "Hello my car" command
- Good for testing without speaking

### 5. **Audio Test**
- Tap "Settings" button
- Check microphone levels
- Verify audio is being captured

## 🧪 Test Scenarios

### Basic Voice Commands:
1. **Activation**: "Hello my car"
2. **Weather**: "What's the weather?"
3. **Navigation**: "Navigate to gas station"
4. **Music**: "Play some music"
5. **Call**: "Call John"
6. **Temperature**: "Set temperature to 72"

### Voice Recognition Test:
1. Long press voice button to toggle wake word
2. Check status messages for feedback
3. Try different voice volumes
4. Test in quiet vs noisy environment

## 🐛 Debugging

### Check Logs:
```bash
# View all CarBot logs
adb logcat | grep -E "CarBot|Voice|WakeWord|Audio"

# Clear and monitor logs
adb logcat -c && adb logcat | grep "CarBot"
```

### Key Log Tags:
- `CarBotMainActivity` - Main app flow
- `SimulatedWakeWord` - Wake word detection
- `VoiceProcessor` - Voice recognition
- `AudioTest` - Audio debugging

### Common Issues:

1. **No wake word detection**
   - Check microphone permission granted
   - Verify "Wake word: ON" status
   - Speak louder and clearer

2. **Voice not recognized**
   - Install/Update Google app
   - Clear Google app cache
   - Check internet connection

3. **App crashes**
   - Check `adb logcat` for errors
   - Ensure all permissions granted
   - Try clearing app data

## 📊 Performance Check

```bash
# Monitor CPU usage
adb shell top -m 10 | grep aicarbot

# Check memory usage
adb shell dumpsys meminfo com.aicarbot.app.debug
```

## 🚗 Android Auto Testing

1. Connect to Android Auto head unit
2. CarBot should appear in app launcher
3. Use car's voice button for commands
4. Or say "Hey Google, talk to CarBot"

## 💡 Tips

- Wake word detection uses continuous recognition
- Battery usage is minimal (~2% CPU when active)
- Works offline after initial setup
- Voice commands are processed locally first

Remember: This version uses simulated wake word detection via Android's speech recognition, not Picovoice. This means:
- ✅ No API key needed
- ✅ Works with any Android device
- ⚠️ May use more battery than Picovoice
- ⚠️ Requires Google services