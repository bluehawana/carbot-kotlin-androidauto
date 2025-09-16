# 🎤 CarBot Voice Setup & Troubleshooting Guide

## 🚀 Quick Start

1. **Required API Keys**
   - Get your free Picovoice Access Key from: https://console.picovoice.ai/
   - Get your Groq API Key from: https://console.groq.com/

2. **Add Keys to Project**
   ```java
   // In PicovoiceConfig.java, replace:
   private static final String DEFAULT_ACCESS_KEY = "YOUR_PICOVOICE_ACCESS_KEY_HERE";
   // With your actual key
   ```

3. **Build & Run**
   ```bash
   cd android
   ./gradlew clean
   ./gradlew assembleDebug
   # Install APK on device
   ```

## 🎯 Wake Word Detection

The app uses **"Hey Jarvis"** as the default wake word (built-in Picovoice keyword).

### To Use Wake Word:
1. Launch the app
2. Wait for "🎤 Wake word detection ACTIVE!" message
3. Say **"Hey Jarvis"** clearly
4. When you hear the beep, speak your command
5. Example: "What's the weather like?"

### Manual Voice Input:
- Tap the 🎤 button to speak without wake word
- Good for testing when wake word isn't working

## 🔧 Troubleshooting Voice Recognition

### Problem: "Voice recognition not available"
**Solutions:**
- Install/Update Google App from Play Store
- Go to Settings → Apps → Google → Voice → Enable
- Clear Google App cache and data
- Restart device

### Problem: "No speech match" or can't hear voice
**Solutions:**
1. **Check Microphone Permission:**
   - Settings → Apps → CarBot → Permissions → Microphone → Allow

2. **Test Microphone:**
   - Use the "Settings" button → Audio Test
   - Should see audio levels when speaking

3. **Speak Clearly:**
   - Wait for "Ready for speech" message
   - Speak immediately after the beep
   - Speak loudly and clearly
   - Avoid background noise

4. **Try Different Recognition Models:**
   - The app automatically tries different models
   - Wait for retry if first attempt fails

### Problem: Wake word not detecting
**Solutions:**
1. **Check Picovoice Key:**
   - Ensure you have a valid API key
   - Check logs for "Picovoice access key" messages

2. **Long Press Voice Button:**
   - Toggles wake word on/off
   - Should see "Wake word: ON" status

3. **Check Audio Levels:**
   - Wake word needs clear audio
   - Test with manual voice input first

## 📱 Device-Specific Issues

### Samsung Devices:
- Enable "Google Voice Typing" in keyboard settings
- Disable Bixby voice wake-up to avoid conflicts

### Xiaomi/MIUI:
- Grant "Display pop-up windows while running in background"
- Disable MIUI optimizations for CarBot

### OnePlus:
- Disable "Adaptive Battery" for CarBot
- Allow background activity

## 🎤 Testing Voice Components

### 1. Basic Voice Test:
```
Tap Help button → Simple Voice Test
```

### 2. Audio Level Test:
```
Tap Settings button → Audio Test
```

### 3. Demo Mode:
```
Tap Demo button → Simulates "Hello my car" command
```

## 🚗 Android Auto Integration

For Android Auto:
1. Connect phone to car via USB
2. CarBot appears in Android Auto launcher
3. Voice commands work through car's microphone
4. Say "Hey Google, talk to CarBot"

## 📊 Voice Recognition Tips

1. **Best Practices:**
   - Speak naturally but clearly
   - Avoid talking too fast
   - Complete sentences work better
   - Wait for audio confirmation

2. **Supported Commands:**
   - "Hello my car" - Activation phrase
   - "What's the weather?"
   - "Navigate to [location]"
   - "Play music"
   - "Call [contact]"
   - "Set temperature to [degrees]"

3. **Command Structure:**
   - Simple, direct commands work best
   - Avoid complex sentences initially
   - Build up to more complex requests

## 🐛 Debug Mode

To enable debug logs:
1. Long press the Help button
2. Check logcat for detailed voice logs:
```bash
adb logcat | grep -E "VoiceProcessor|EnhancedVoice|WakeWord|CarBot"
```

## 📝 Logs to Check

Important log tags:
- `VoiceProcessor` - Basic voice recognition
- `EnhancedVoiceProcessor` - Enhanced recognition with audio monitoring
- `WakeWordDetector` - Wake word detection
- `CarBotMainActivity` - Main app flow
- `AudioTest` - Microphone testing

## 🆘 Still Having Issues?

1. **Clear App Data:**
   ```
   Settings → Apps → CarBot → Storage → Clear Data
   ```

2. **Reinstall Google App:**
   - Uninstall updates
   - Update to latest version

3. **Check System Audio:**
   ```
   Settings → Sound → Voice Assistant
   ```

4. **Factory Reset Voice Data:**
   ```
   Settings → Google → Search, Assistant & Voice → Voice → Delete Voice Model
   ```

## 💡 Pro Tips

1. **For Development:**
   - Use emulator with Virtual Microphone
   - Test on multiple devices
   - Use Demo mode for consistent testing

2. **For Production:**
   - Implement fallback commands
   - Add visual feedback for audio levels
   - Cache voice models for offline use

3. **Performance:**
   - Wake word uses ~2% CPU when active
   - Voice recognition uses ~10% during processing
   - Battery impact is minimal

Remember: Voice recognition quality depends heavily on:
- Microphone quality
- Background noise
- Internet connection (for cloud recognition)
- Google services availability