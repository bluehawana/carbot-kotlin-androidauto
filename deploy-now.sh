#!/bin/bash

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
