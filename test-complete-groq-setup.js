#!/usr/bin/env node

/**
 * Complete Groq setup test - Shows exactly how it works
 */

const https = require('https');
const fs = require('fs');

console.log('🚀 Complete Groq + Backend Demo\n');

// Step 1: Simulate Groq API configuration
console.log('📋 Step 1: Groq API Configuration\n');
console.log('To get a FREE Groq API key:');
console.log('1. Go to https://console.groq.com/');
console.log('2. Sign up (free)');
console.log('3. Create API key');
console.log('4. Copy it here\n');

// For demo, we'll test with current config
const currentProvider = process.env.AI_PROVIDER;
const hasGroqKey = process.env.GROQ_API_KEY && process.env.GROQ_API_KEY !== 'your-groq-api-key';
const hasGeminiKey = process.env.GEMINI_API_KEY && process.env.GEMINI_API_KEY !== 'your-gemini-api-key';

console.log(`Current setup:`);
console.log(`- AI Provider: ${currentProvider}`);
console.log(`- Groq key: ${hasGroqKey ? '✅ Would work if configured' : '❌ Not configured'}`);
console.log(`- Gemini key: ${hasGeminiKey ? '✅ Configured' : '❌ Not configured'}\n`);

// Step 2: Show what happens in each scenario
console.log('🔄 Step 2: Testing Different Scenarios\n');

console.log('Scenario A: User installs APK (Current situation)');
console.log('───────────────────────────────────────────────');
console.log('1. User: Installs app-debug.apk');
console.log('2. User: Opens app, says "Hello my car"');
console.log('3. App: Tries to connect to http://localhost:3000');
console.log('4. Result: ❌ FAILS - No backend running on their phone!\n');

console.log('Scenario B: With Cloud Backend');
console.log('─────────────────────────────');
console.log('1. You: Deploy backend to Railway/Vercel');
console.log('2. You: Update APK to use https://carbot.railway.app');
console.log('3. User: Installs APK');
console.log('4. User: Says "Hello my car"');
console.log('5. Result: ✅ WORKS - Backend is always running in cloud!\n');

// Step 3: Create actual test files
console.log('📝 Step 3: Creating Test Files\n');

// Create a Groq configuration file
const groqConfig = `# Quick Groq Setup

1. Get your free API key from https://console.groq.com/

2. Update .env:
   AI_PROVIDER=groq
   GROQ_API_KEY=gsk_your_actual_key_here

3. Groq is now your main LLM!

Benefits:
- 10x faster than GPT-3.5
- Free tier: 30 requests/minute
- Models: Llama 3 70B, Mixtral, etc.
`;

fs.writeFileSync('GROQ_SETUP.txt', groqConfig);
console.log('✅ Created GROQ_SETUP.txt');

// Create a deployment guide
const deployGuide = `# Deploy Backend - No More npm start!

## Option 1: Railway (Recommended)

\`\`\`bash
# Install Railway CLI
npm install -g @railway/cli

# Login
railway login

# Deploy
railway init
railway up

# Your app is now at: https://your-app.up.railway.app
\`\`\`

## Option 2: Vercel

\`\`\`bash
# Install Vercel CLI  
npm install -g vercel

# Deploy
vercel

# Your app is now at: https://your-app.vercel.app
\`\`\`

## Option 3: Render

1. Push to GitHub
2. Go to render.com
3. New > Web Service
4. Connect GitHub repo
5. Deploy!

## Update Android App

Edit CarBotApiService.java:
\`\`\`java
private static final String BASE_URL = "https://your-app.railway.app";
\`\`\`

Rebuild APK:
\`\`\`bash
cd android
./gradlew assembleDebug
\`\`\`

Now users just install APK - backend runs 24/7 in cloud!
`;

fs.writeFileSync('DEPLOY_BACKEND.md', deployGuide);
console.log('✅ Created DEPLOY_BACKEND.md\n');

// Step 4: Test with current provider
console.log('🧪 Step 4: Testing Current AI Provider\n');

const AIProvider = require('./src/ai/aiProvider');

async function testCurrentSetup() {
    try {
        const ai = new AIProvider();
        console.log(`Testing with ${ai.provider}...`);
        
        const messages = [{
            role: 'user',
            content: 'Say "Hello from CarBot" in exactly 4 words'
        }];
        
        const response = await ai.generateResponse(messages);
        console.log(`✅ AI Response: ${response.content}`);
        console.log(`   Provider used: ${response.provider}`);
        
    } catch (error) {
        console.log(`❌ Error: ${error.message}`);
    }
}

// Create a simple cloud function example
const cloudFunction = `// Simple cloud function (Vercel/Netlify)
// File: api/chat.js

export default async function handler(req, res) {
  const { message } = req.body;
  
  // Your Groq API call here
  const response = await fetch('https://api.groq.com/openai/v1/chat/completions', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + process.env.GROQ_API_KEY,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      model: 'llama3-70b-8192',
      messages: [{ role: 'user', content: message }]
    })
  });
  
  const data = await response.json();
  res.json({ reply: data.choices[0].message.content });
}
`;

fs.writeFileSync('example-cloud-function.js', cloudFunction);
console.log('✅ Created example-cloud-function.js\n');

// Final summary
console.log('📊 Summary: Two Separate Issues\n');
console.log('1️⃣ Backend Must Run Somewhere:');
console.log('   Current: Your computer (npm start)');
console.log('   Better: Cloud service (always on)');
console.log('   Files created: DEPLOY_BACKEND.md\n');

console.log('2️⃣ Groq vs Gemini:');
console.log('   Current: AI_PROVIDER=gemini');
console.log('   Change to: AI_PROVIDER=groq');
console.log('   Files created: GROQ_SETUP.txt\n');

console.log('🎯 Next Steps:');
console.log('1. Choose: Deploy backend OR run locally');
console.log('2. Choose: Keep Gemini OR switch to Groq');
console.log('3. Read the created files for instructions\n');

// Run the test
testCurrentSetup().then(() => {
    console.log('\n✅ Test complete! Check the created files for setup instructions.');
}).catch(console.error);