# 🚀 Quick Steps to Fix CarBot Voice Recognition

## 1. Get Picovoice API Key (Required for Wake Word)
- Go to: https://console.picovoice.ai/
- Sign up for free account
- Copy your Access Key

## 2. Add API Key to Project
Edit `/android/app/src/main/java/com/aicarbot/app/config/PicovoiceConfig.java`:
```java
// Replace this line:
private static final String DEFAULT_ACCESS_KEY = "YOUR_PICOVOICE_ACCESS_KEY_HERE";
// With:
private static final String DEFAULT_ACCESS_KEY = "your-actual-key-here";
```

## 3. Clean and Rebuild
```bash
cd android
./gradlew clean
./gradlew assembleDebug
```

## 4. Install and Test
```bash
# Install on device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 5. Test Voice Features
1. **Launch CarBot app**
2. **Grant microphone permission** when prompted
3. **Wait for "Wake word detection ACTIVE!"** message
4. **Say "Hey Jarvis"** clearly
5. **After beep, say your command** (e.g., "What's the weather?")

## 6. Troubleshooting Commands
- **Tap voice button**: Manual voice input (no wake word needed)
- **Long press voice button**: Toggle wake word on/off
- **Tap Demo button**: Test without speaking
- **Tap Settings button**: Audio level test
- **Tap Help button**: Simple voice test

## Common Issues:

### "Speech recognition not available"
- Install/Update Google app from Play Store
- Clear Google app cache
- Restart device

### Can't detect wake word
- Check Picovoice API key is valid
- Speak louder and clearer
- Check audio test shows levels when speaking

### Voice not recognized
- Wait for "Ready for speech" message
- Speak immediately after beep
- Avoid background noise