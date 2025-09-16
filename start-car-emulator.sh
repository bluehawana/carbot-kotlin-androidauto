#!/bin/bash

echo "🚗 Starting Android Automotive Emulator for CarBot Testing"
echo "======================================================="

# Start the Automotive emulator
echo "🚀 Starting Autoauto_with_Google_Play emulator..."
echo "This may take a few minutes on first launch..."

# Start emulator in background
emulator -avd Autoauto_with_Google_Play -no-snapshot-load &
EMULATOR_PID=$!

echo "⏳ Waiting for emulator to boot..."
echo "   (This can take 2-3 minutes)"

# Wait for device to be ready
adb wait-for-device

# Wait for boot completion
while [ "$(adb shell getprop sys.boot_completed 2>/dev/null)" != "1" ]; do
    sleep 2
    echo -n "."
done
echo ""

echo "✅ Emulator is ready!"
echo ""

# Install CarBot
echo "📲 Installing CarBot on Android Automotive emulator..."
if adb install -r android/app/build/outputs/apk/debug/app-debug.apk; then
    echo "✅ CarBot installed successfully!"
else
    echo "❌ Installation failed. Make sure the APK is built."
    exit 1
fi

echo ""
echo "🎉 CarBot is ready to test on Android Automotive!"
echo ""
echo "📱 Testing Instructions:"
echo "1. Look for CarBot in the app drawer"
echo "2. Grant microphone permission"
echo "3. Test wake word: 'Hello my car'"
echo "4. Or use the steering wheel voice button"
echo ""
echo "🔍 Monitor logs with:"
echo "   adb logcat | grep CarBot"
echo ""
echo "🎤 Voice Commands to Try:"
echo "   - 'Hello my car' (wake word)"
echo "   - 'Navigate to work'"
echo "   - 'Play my driving playlist'"
echo "   - 'Call home'"
echo "   - 'Set temperature to 72 degrees'"
echo ""
echo "The emulator window should appear shortly..."