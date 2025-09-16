# Quick Deploy Guide - Make CarBot Work Without npm start

## Option 1: Vercel (Recommended - FREE)

1. Install Vercel CLI:
```bash
npm install -g vercel
```

2. Deploy:
```bash
cd /Users/bluehawana/Projects/carbot-kotlin-ai-androidauto
vercel
```

3. Follow prompts and get your URL: `https://your-app.vercel.app`

4. Update Android app:
```java
// In CarBotApiService.java line 14
private static final String BASE_URL = "https://your-app.vercel.app";
```

## Option 2: Railway (Easy - $5/month)

1. Go to https://railway.app
2. Connect GitHub
3. Deploy from repo
4. Add environment variables from .env
5. Get URL and update Android app

## Option 3: Render (FREE with limits)

1. Go to https://render.com
2. Create Web Service
3. Connect repo
4. Add env vars
5. Deploy and update Android app

## After Deployment:

1. Update Android BASE_URL
2. Rebuild APK: `./gradlew assembleRelease`
3. Install on phone
4. CarBot works without computer!