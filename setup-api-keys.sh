#!/bin/bash

echo "🔧 CarBot API Configuration Helper"
echo "================================="
echo ""

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Function to update .env file
update_env() {
    local key=$1
    local value=$2
    if grep -q "^$key=" .env; then
        # Update existing key
        sed -i '' "s/^$key=.*/$key=$value/" .env
    else
        # Add new key
        echo "$key=$value" >> .env
    fi
}

# Check current status
echo "📊 Current Configuration:"
echo ""

# Test API keys
node test-api-keys.js
echo ""

# Menu
echo "🔧 Configuration Options:"
echo ""
echo "1. Set up Groq API (Free, Fast LLM)"
echo "2. Set up Picovoice API (Wake Word Detection)"
echo "3. Switch AI Provider"
echo "4. Start Backend Server"
echo "5. Test Voice on Android"
echo "6. Exit"
echo ""

read -p "Choose an option (1-6): " choice

case $choice in
    1)
        echo ""
        echo -e "${BLUE}Setting up Groq API...${NC}"
        echo ""
        echo "1. Go to: https://console.groq.com/"
        echo "2. Sign up for free account"
        echo "3. Create an API key"
        echo ""
        read -p "Enter your Groq API key: " groq_key
        if [ ! -z "$groq_key" ]; then
            update_env "GROQ_API_KEY" "$groq_key"
            update_env "AI_PROVIDER" "groq"
            echo -e "${GREEN}✅ Groq API configured!${NC}"
            echo ""
            echo "Testing Groq API..."
            node -e "
            require('dotenv').config();
            const https = require('https');
            const data = JSON.stringify({
                messages: [{role: 'user', content: 'Say hello'}],
                model: 'llama3-8b-8192'
            });
            const options = {
                hostname: 'api.groq.com',
                path: '/openai/v1/chat/completions',
                method: 'POST',
                headers: {
                    'Authorization': 'Bearer $groq_key',
                    'Content-Type': 'application/json'
                }
            };
            const req = https.request(options, (res) => {
                if (res.statusCode === 200) {
                    console.log('✅ Groq API is working!');
                } else {
                    console.log('❌ Groq API test failed:', res.statusCode);
                }
            });
            req.on('error', (e) => console.log('❌ Error:', e.message));
            req.write(data);
            req.end();
            "
        fi
        ;;
    
    2)
        echo ""
        echo -e "${BLUE}Setting up Picovoice Wake Word Detection...${NC}"
        echo ""
        echo "1. Go to: https://console.picovoice.ai/"
        echo "2. Sign up for free account"
        echo "3. Copy your Access Key"
        echo ""
        read -p "Enter your Picovoice Access Key: " pv_key
        if [ ! -z "$pv_key" ]; then
            update_env "PICOVOICE_ACCESS_KEY" "$pv_key"
            
            # Update Android config
            PICO_CONFIG="android/app/src/main/java/com/aicarbot/app/config/PicovoiceConfig.java"
            if [ -f "$PICO_CONFIG" ]; then
                sed -i '' "s/YOUR_PICOVOICE_ACCESS_KEY_HERE/$pv_key/" "$PICO_CONFIG"
                echo -e "${GREEN}✅ Picovoice configured in Android app!${NC}"
            fi
        fi
        ;;
    
    3)
        echo ""
        echo -e "${BLUE}Available AI Providers:${NC}"
        echo ""
        echo "1. gemini (Google Gemini - Currently active)"
        echo "2. groq (Fast, Free LLM)"
        echo "3. openai (GPT-4)"
        echo "4. ollama (Local AI)"
        echo ""
        read -p "Choose provider (1-4): " provider_choice
        case $provider_choice in
            1) update_env "AI_PROVIDER" "gemini" ;;
            2) update_env "AI_PROVIDER" "groq" ;;
            3) update_env "AI_PROVIDER" "openai" ;;
            4) update_env "AI_PROVIDER" "ollama" ;;
        esac
        echo -e "${GREEN}✅ AI Provider updated!${NC}"
        ;;
    
    4)
        echo ""
        echo -e "${BLUE}Starting Backend Server...${NC}"
        echo ""
        if [ -f "package.json" ]; then
            echo "Installing dependencies..."
            npm install
            echo ""
            echo "Starting server..."
            npm start
        else
            echo -e "${RED}❌ No package.json found. Are you in the project root?${NC}"
        fi
        ;;
    
    5)
        echo ""
        echo -e "${BLUE}Testing Voice on Android...${NC}"
        echo ""
        if [ -f "test-carbot.sh" ]; then
            ./test-carbot.sh
        else
            echo "Run these commands:"
            echo "1. adb install -r android/app/build/outputs/apk/debug/app-debug.apk"
            echo "2. adb logcat | grep CarBot"
        fi
        ;;
    
    6)
        echo "Exiting..."
        exit 0
        ;;
    
    *)
        echo -e "${RED}Invalid option${NC}"
        ;;
esac

echo ""
echo "Run this script again to configure other options."