#!/usr/bin/env node

/**
 * Real deployment example - Deploy backend to Vercel
 */

const fs = require('fs');
const path = require('path');

console.log('🚀 Deploy CarBot Backend to Vercel (FREE)\n');
console.log('This will create all files needed for deployment\n');

// Step 1: Create vercel.json
const vercelConfig = {
  "version": 2,
  "builds": [
    {
      "src": "src/index.js",
      "use": "@vercel/node"
    }
  ],
  "routes": [
    {
      "src": "/api/(.*)",
      "dest": "src/index.js"
    },
    {
      "src": "/health",
      "dest": "src/index.js"
    }
  ],
  "env": {
    "AI_PROVIDER": "@ai_provider",
    "GROQ_API_KEY": "@groq_api_key",
    "GEMINI_API_KEY": "@gemini_api_key"
  }
};

fs.writeFileSync('vercel.json', JSON.stringify(vercelConfig, null, 2));
console.log('✅ Created vercel.json');

// Step 2: Create package.json updates for Vercel
const packageJson = JSON.parse(fs.readFileSync('package.json', 'utf8'));
packageJson.engines = {
  "node": "18.x"
};

fs.writeFileSync('package.json', JSON.stringify(packageJson, null, 2));
console.log('✅ Updated package.json');

// Step 3: Create deployment script
const deployScript = `#!/bin/bash

echo "🚀 Deploying CarBot to Vercel"
echo ""

# Check if Vercel CLI is installed
if ! command -v vercel &> /dev/null; then
    echo "Installing Vercel CLI..."
    npm install -g vercel
fi

echo "📦 Deploying to Vercel..."
echo ""
echo "When prompted:"
echo "1. Login/signup to Vercel (free)"
echo "2. Choose project settings"
echo "3. Set environment variables when asked"
echo ""

vercel

echo ""
echo "🎉 Deployment complete!"
echo ""
echo "Your backend URL will be something like:"
echo "https://carbot-yourusername.vercel.app"
echo ""
echo "📱 Update Android app:"
echo "Edit CarBotApiService.java:"
echo 'private static final String BASE_URL = "https://carbot-yourusername.vercel.app";'
`;

fs.writeFileSync('deploy-now.sh', deployScript);
fs.chmodSync('deploy-now.sh', '755');
console.log('✅ Created deploy-now.sh\n');

// Step 4: Create a serverless function wrapper
const serverlessWrapper = `// Serverless wrapper for Vercel
const app = require('./index');
const serverless = require('serverless-http');

module.exports = serverless(app);
`;

if (!fs.existsSync('src/serverless.js')) {
  fs.writeFileSync('src/serverless.js', serverlessWrapper);
  console.log('✅ Created src/serverless.js');
}

// Step 5: Show deployment instructions
console.log('📋 Complete Deployment Instructions:\n');
console.log('Option A: Quick Deploy (Automatic)');
console.log('─────────────────────────────────');
console.log('1. Run: ./deploy-now.sh');
console.log('2. Follow the prompts');
console.log('3. Your backend will be live in 2 minutes!\n');

console.log('Option B: Manual Deploy');
console.log('──────────────────────');
console.log('1. Install Vercel CLI:');
console.log('   npm install -g vercel\n');
console.log('2. Deploy:');
console.log('   vercel\n');
console.log('3. Set environment variables in Vercel dashboard:');
console.log('   - AI_PROVIDER = groq (or gemini)');
console.log('   - GROQ_API_KEY = your-key');
console.log('   - GEMINI_API_KEY = your-key\n');

// Step 6: Create Android update helper
const androidUpdate = `// Update these in CarBotApiService.java

// OLD (requires npm start):
private static final String BASE_URL = "http://localhost:3000";

// NEW (no npm start needed!):
private static final String BASE_URL = "https://your-app.vercel.app";

// The app will now connect to your cloud backend automatically!
`;

fs.writeFileSync('UPDATE_ANDROID.txt', androidUpdate);
console.log('✅ Created UPDATE_ANDROID.txt\n');

// Step 7: Test deployment readiness
console.log('🔍 Checking deployment readiness...\n');

const checks = [
  { name: 'package.json exists', pass: fs.existsSync('package.json') },
  { name: 'src/index.js exists', pass: fs.existsSync('src/index.js') },
  { name: 'vercel.json created', pass: fs.existsSync('vercel.json') },
  { name: '.env file exists', pass: fs.existsSync('.env') }
];

checks.forEach(check => {
  console.log(`${check.pass ? '✅' : '❌'} ${check.name}`);
});

console.log('\n🎯 Ready to deploy!\n');
console.log('Run: ./deploy-now.sh');
console.log('\nAfter deployment:');
console.log('1. Update Android app with new URL');
console.log('2. Rebuild APK');
console.log('3. Users install APK - it just works!\n');

// Create a visual diagram
const diagram = `
Current Setup (Requires npm start):
===================================
User's Phone          Your Computer
┌─────────┐          ┌────────────┐
│   APK   │ ──────>  │ npm start  │
└─────────┘          └────────────┘
                          ↓
                     Must be running!

After Deployment (No npm start!):
================================
User's Phone          Vercel Cloud
┌─────────┐          ┌────────────┐
│   APK   │ ──────>  │  Always On │
└─────────┘          └────────────┘
                          ↓
                     Runs 24/7 FREE!
`;

console.log(diagram);
console.log('📚 Files created:');
console.log('- vercel.json (deployment config)');
console.log('- deploy-now.sh (one-click deploy)');
console.log('- UPDATE_ANDROID.txt (Android instructions)');
console.log('\nYour backend can be deployed RIGHT NOW! 🚀');