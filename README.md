# CarBot for Android Auto

A prototype voice assistant for Android Auto and Android Automotive OS. The driver starts it with the wake word "Hello My Car" (or the mic button), speaks a question, and hears the answer from a large language model through text-to-speech. The car screen shows only a simple status card, so the assistant is meant to be used by voice.

This repository continues [carbot-js-ai](https://github.com/bluehawana/carbot-js-ai). It started as a copy of that repository (same history up to August 2025) and adds a larger native Android app, a Cloudflare Worker backend and fixes for voice recognition on real devices. Despite the repository name, the Android app is written in Java; a move to Kotlin was planned (`KOTLIN_MIGRATION_OPTIONS.md`) but not done.

## Components

| Part | Location | What it does |
|---|---|---|
| Android app | `android/` (package `com.aicarbot.app`) | Wake word service with Picovoice Porcupine and a speech-recognizer fallback, Android speech-to-text and text-to-speech, a `CarAppService` that shows a status screen in Android Auto, a media browser service, and a settings screen for the AI API key, model and server URL. |
| Cloudflare Worker | `cloudflare/worker.js` | Small backend with `GET /health` and `POST /api/voice`, which forwards the command to an OpenAI-compatible chat API (Groq by default) so the API key stays off the device. |
| Node.js backend | `src/` | The original backend from carbot-js-ai: Express and Socket.IO API, Porcupine wake word, speech-to-text, Edge TTS and a pluggable LLM provider (OpenAI, Anthropic, Grok, Groq, Together, Cohere, Ollama). |

## How it works

```mermaid
flowchart LR
  Mic[Car microphone] --> WW[Wake word] --> STT[Speech to text]
  STT --> AI[LLM via Worker or Node backend]
  AI --> TTS[Text to speech] --> Speaker[Car speakers]
```

## Tech stack

Java, AndroidX Car App Library, AndroidX Media, Picovoice Porcupine, OkHttp, Gson; Cloudflare Workers (Wrangler); Node.js 18, Express, Socket.IO, msedge-tts.

## Run it

Android app:

```bash
cd android
./gradlew assembleDebug
```

Set `PICOVOICE_ACCESS_KEY` as an environment variable or Gradle property before building; it is injected into `BuildConfig` for the Porcupine wake word (it can also be entered in the settings screen). The AI API key, model and server URL are entered in the app's settings screen.

Cloudflare Worker:

```bash
cd cloudflare
wrangler secret put GROQ_API_KEY
wrangler deploy
```

Optional variables: `GROQ_MODEL`, `GROQ_API_URL`. Set your `account_id` in `wrangler.toml`.

Node.js backend:

```bash
npm install
cp .env.example .env   # fill in AI_PROVIDER, GROQ_API_KEY, PICOVOICE_ACCESS_KEY, ...
npm start
```

## Project status

Experimental prototype. The last commit (September 2025) was still working on wake word recognition on real devices.
