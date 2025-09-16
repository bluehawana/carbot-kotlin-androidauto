#!/bin/bash

echo "🚀 CarBot Cloudflare Worker Setup"
echo "=================================="

# Check if wrangler is installed
if ! command -v wrangler &> /dev/null; then
    echo "❌ Wrangler CLI not found. Installing..."
    npm install -g wrangler
fi

cd cloudflare

echo ""
echo "📝 Step 1: Login to Cloudflare"
echo "This will open your browser for authentication"
wrangler login

echo ""
echo "📝 Step 2: Set your Groq API key"
echo "Enter your Groq API key when prompted:"
wrangler secret put GROQ_API_KEY

echo ""
echo "📝 Step 3: Deploy the worker"
wrangler deploy

echo ""
echo "✅ Deployment complete!"
echo ""
echo "📱 Next steps:"
echo "1. Copy the workers.dev URL from the output above"
echo "2. Replace 'YOUR_USERNAME' in CarBotApiService.java with your actual worker URL"
echo "3. Or configure the URL in the Android app settings"
echo ""
echo "🔧 Alternative: Use direct cloud mode"
echo "In the Android app, go to Settings and enter your Groq API key directly"