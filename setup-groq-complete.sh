#!/bin/bash

echo "🚀 CarBot Complete Setup with Groq LLM"
echo "======================================"
echo ""

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m'

# Function to update .env
update_env() {
    local key=$1
    local value=$2
    if grep -q "^$key=" .env; then
        sed -i '' "s/^$key=.*/$key=$value/" .env
    else
        echo "$key=$value" >> .env
    fi
}

# Step 1: Check .env file
if [ ! -f .env ]; then
    echo -e "${YELLOW}Creating .env file...${NC}"
    cp .env.example .env
fi

# Step 2: Get Groq API Key
echo -e "${BLUE}Step 1: Configure Groq API${NC}"
echo ""
echo "Get your free API key from: https://console.groq.com/"
echo ""
read -p "Enter your Groq API key: " groq_key

if [ -z "$groq_key" ]; then
    echo -e "${RED}❌ No API key provided${NC}"
    exit 1
fi

# Update .env with Groq settings
update_env "AI_PROVIDER" "groq"
update_env "GROQ_API_KEY" "$groq_key"
update_env "FALLBACK_PROVIDER" "groq"

echo -e "${GREEN}✅ Groq configured as main LLM${NC}"

# Step 3: Test Groq API
echo ""
echo -e "${BLUE}Testing Groq API...${NC}"

node -e "
require('dotenv').config();
const https = require('https');
const data = JSON.stringify({
    messages: [{role: 'user', content: 'Say hello'}],
    model: 'llama3-8b-8192',
    max_tokens: 50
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
    let body = '';
    res.on('data', chunk => body += chunk);
    res.on('end', () => {
        if (res.statusCode === 200) {
            const response = JSON.parse(body);
            console.log('✅ Groq API is working!');
            console.log('Response:', response.choices[0].message.content);
        } else {
            console.log('❌ Groq API test failed:', res.statusCode);
            console.log(body);
        }
    });
});

req.on('error', (e) => console.error('❌ Error:', e.message));
req.write(data);
req.end();
"

# Step 4: Deployment Options
echo ""
echo -e "${BLUE}Step 2: Choose Backend Deployment${NC}"
echo ""
echo "1. Deploy to Cloud (Recommended - No npm start needed!)"
echo "2. Keep Local (Requires npm start)"
echo ""
read -p "Choose option (1-2): " deploy_choice

if [ "$deploy_choice" = "1" ]; then
    echo ""
    echo -e "${BLUE}Cloud Deployment Instructions:${NC}"
    echo ""
    echo "Option A: Deploy to Render (FREE)"
    echo "1. Push code to GitHub"
    echo "2. Go to https://render.com"
    echo "3. New > Web Service > Connect your repo"
    echo "4. Set environment variables:"
    echo "   - AI_PROVIDER = groq"
    echo "   - GROQ_API_KEY = $groq_key"
    echo ""
    echo "Option B: Deploy to Railway (FREE)"
    echo "1. Install Railway CLI: npm i -g @railway/cli"
    echo "2. Run: railway login"
    echo "3. Run: railway init"
    echo "4. Run: railway up"
    echo "5. Set env vars in Railway dashboard"
    echo ""
    echo "After deployment, update Android app:"
    echo "Edit CarBotApiService.java:"
    echo 'private static final String BASE_URL = "https://your-app.up.railway.app";'
else
    echo ""
    echo -e "${BLUE}Local Setup:${NC}"
    echo "Backend configured for local use"
    echo "Start with: npm start"
fi

# Step 5: Create test file
cat > test-groq-setup.js << 'EOF'
require('dotenv').config();
const AIProvider = require('./src/ai/aiProvider');

console.log('\n🧪 CarBot Configuration Test\n');
console.log('AI Provider:', process.env.AI_PROVIDER);
console.log('Groq API Key:', process.env.GROQ_API_KEY ? '✅ Configured' : '❌ Missing');

async function test() {
    try {
        const ai = new AIProvider();
        console.log('\nProvider:', ai.provider);
        console.log('Model:', ai.model);
        console.log('Base URL:', ai.baseURL);
        
        console.log('\n🤖 Testing AI response...');
        const response = await ai.generateResponse([
            { role: 'user', content: 'Say "CarBot with Groq is ready!" in exactly 5 words.' }
        ]);
        
        console.log('✅ Response:', response.content);
        console.log('\n🎉 Setup complete! Your CarBot is ready with Groq LLM!');
    } catch (error) {
        console.error('❌ Error:', error.message);
    }
}

test();
EOF

# Step 6: Summary
echo ""
echo -e "${GREEN}✅ Setup Complete!${NC}"
echo ""
echo "📋 Configuration Summary:"
echo "• AI Provider: Groq"
echo "• Model: llama3-8b-8192" 
echo "• API Key: Configured"
echo ""
echo "🧪 Test your setup:"
echo "   node test-groq-setup.js"
echo ""
echo "🚀 Start backend:"
echo "   npm start"
echo ""
echo "📱 Install on Android:"
echo "   ./test-carbot.sh"
echo ""

# Make test file executable
chmod +x test-groq-setup.js