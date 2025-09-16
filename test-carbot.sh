#!/bin/bash

echo "🚗 CarBot Voice Assistant Test Script"
echo "===================================="

# Colors for output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Check if APK exists
APK_PATH="android/app/build/outputs/apk/debug/app-debug.apk"
if [ ! -f "$APK_PATH" ]; then
    echo -e "${RED}❌ APK not found! Build the app first with:${NC}"
    echo "   cd android && ./gradlew assembleDebug"
    exit 1
fi

echo -e "${GREEN}✅ APK found at: $APK_PATH${NC}"
echo ""

# Check ADB
if ! command -v adb &> /dev/null; then
    echo -e "${RED}❌ ADB not found! Install Android SDK tools${NC}"
    exit 1
fi

# Check for connected devices
echo "🔍 Checking for connected devices..."
DEVICES=$(adb devices | grep -v "List" | grep device)

if [ -z "$DEVICES" ]; then
    echo -e "${YELLOW}⚠️  No devices connected!${NC}"
    echo ""
    echo "Options:"
    echo "1. Connect an Android device via USB with debugging enabled"
    echo "2. Start an Android emulator:"
    echo "   emulator -list-avds  # List available emulators"
    echo "   emulator -avd [AVD_NAME] &  # Start emulator"
    echo ""
    echo "3. Or open Android Studio and run from there"
    exit 1
fi

echo -e "${GREEN}✅ Found device(s):${NC}"
adb devices -l
echo ""

# Install APK
echo "📲 Installing CarBot..."
if adb install -r "$APK_PATH"; then
    echo -e "${GREEN}✅ CarBot installed successfully!${NC}"
else
    echo -e "${RED}❌ Installation failed${NC}"
    exit 1
fi

# Launch app
echo ""
echo "🚀 Launching CarBot..."
adb shell monkey -p com.aicarbot.app.debug -c android.intent.category.LAUNCHER 1

echo ""
echo -e "${GREEN}✨ CarBot is now running on your device!${NC}"
echo ""
echo "📱 Test Instructions:"
echo "1. Grant microphone permission when prompted"
echo "2. Wait for 'Wake word detection ACTIVE!' message"
echo "3. Say 'Hello my car' to activate"
echo "4. Or tap the 🎤 button for manual input"
echo ""
echo "🔍 To view logs:"
echo "   adb logcat | grep CarBot"
echo ""
echo "🎭 Test Commands:"
echo "   - 'Hello my car' (wake word)"
echo "   - 'What's the weather?'"
echo "   - 'Navigate to gas station'"
echo "   - 'Play music'"
echo "   - 'Call mom'"
echo ""
echo "Happy testing! 🎉"