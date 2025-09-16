Cloudflare Worker deployment (no Node server required)

Prereqs
- Cloudflare account + Workers enabled
- wrangler CLI: npm i -g wrangler

Files
- cloudflare/worker.js — proxy for POST /api/voice-command (Groq)
- cloudflare/wrangler.toml — config template

Steps
1) Configure wrangler
   - Open cloudflare/wrangler.toml
   - Set account_id = "YOUR_CLOUDFLARE_ACCOUNT_ID"
     (Shown in your Cloudflare dashboard)

2) Login and deploy
   wrangler login
   cd cloudflare
   wrangler secret put GROQ_API_KEY
   # paste your Groq key when prompted
   wrangler deploy

3) Verify
   - wrangler pages deployment output shows a workers.dev URL like https://carbot-worker.yourname.workers.dev
   - Test:
     curl -s -X POST \
       -H 'Content-Type: application/json' \
       -d '{"command":"what is the weather"}' \
       https://carbot-worker.yourname.workers.dev/api/voice-command

4) Wire the Android app
   - Either:
     • Use direct cloud (App Settings → Groq API Key)
     • Or point the app’s server URL to your Worker domain (avoids shipping API keys in the app)

Notes
- CORS is permissive (*) in worker.js for quick start; restrict to your app origins in production.
- You can set GROQ_MODEL and GROQ_API_URL as non-secret vars in wrangler.toml if you need to override defaults.

