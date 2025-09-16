#!/bin/bash

# 🚗 CarBot Android Auto Launcher
# Enhanced with Gemini AI Support

echo "🚗 CarBot Android Auto - AI Voice Assistant"
echo "═══════════════════════════════════════════════"
echo ""

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

# Load environment variables from .env file
if [ -f .env ]; then
    export $(cat .env | grep -v '^#' | xargs)
    echo -e "${GREEN}✅ Environment variables loaded${NC}"
    echo "   AI Provider: $AI_PROVIDER"
    if [ "$AI_PROVIDER" = "gemini" ] && [ ! -z "$GEMINI_API_KEY" ]; then
        echo -e "   Gemini API: ${GREEN}✅ Configured${NC}"
    fi
else
    echo -e "${RED}❌ No .env file found${NC}"
    echo "   Please copy .env.example to .env and set your API keys"
    exit 1
fi

export NODE_ENV="production"

# Start backend in background
echo "🎤 Starting voice processing backend..."
node src/index.js &
BACKEND_PID=$!

# Wait for backend to be ready
echo "⏳ Waiting for backend to initialize..."
sleep 5

# Test backend connectivity
echo "🔍 Testing backend connectivity..."
if curl -s http://localhost:3000/health > /dev/null; then
    echo "✅ Backend ready!"
else
    echo "❌ Backend failed to start"
    kill $BACKEND_PID 2>/dev/null
    exit 1
fi

echo ""
echo "🎯 CarBot is ready!"
echo "📱 For Android Auto: Use API endpoints directly"
echo "💻 For terminal: Run './carbot-cli.js'"
echo ""
echo "🚀 Performance optimized for automotive use"
echo "🔧 No web interface bloat - Pure efficiency"
echo ""

# Keep backend running
echo "Press Ctrl+C to stop CarBot..."
trap "echo ''; echo '🛑 Stopping CarBot...'; kill $BACKEND_PID 2>/dev/null; exit 0" INT

# Performance monitoring
while true; do
    sleep 10
    if ! kill -0 $BACKEND_PID 2>/dev/null; then
        echo "❌ Backend process died, restarting..."
        node src/index.js &
        BACKEND_PID=$!
        sleep 5
    fi
done