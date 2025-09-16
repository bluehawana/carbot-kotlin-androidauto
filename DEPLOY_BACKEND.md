# Deploy Backend - No More npm start!

## Option 1: Railway (Recommended)

```bash
# Install Railway CLI
npm install -g @railway/cli

# Login
railway login

# Deploy
railway init
railway up

# Your app is now at: https://your-app.up.railway.app
```

## Option 2: Vercel

```bash
# Install Vercel CLI  
npm install -g vercel

# Deploy
vercel

# Your app is now at: https://your-app.vercel.app
```

## Option 3: Render

1. Push to GitHub
2. Go to render.com
3. New > Web Service
4. Connect GitHub repo
5. Deploy!

## Update Android App

Edit CarBotApiService.java:
```java
private static final String BASE_URL = "https://your-app.railway.app";
```

Rebuild APK:
```bash
cd android
./gradlew assembleDebug
```

Now users just install APK - backend runs 24/7 in cloud!
