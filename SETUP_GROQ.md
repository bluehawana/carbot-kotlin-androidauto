# 🚀 Setup Groq as Main LLM

## Step 1: Get Free Groq API Key

1. Go to https://console.groq.com/
2. Sign up for free account
3. Create new API key
4. Copy the key

## Step 2: Configure Environment

```bash
# Update .env file
AI_PROVIDER=groq
GROQ_API_KEY=your-actual-groq-api-key-here
```

## Step 3: Fix the Hardcoded Fallback

The issue is in `/src/ai/aiProvider.js` - it forces Groq as fallback.

**Current problematic code:**
```javascript
async tryFallback(messages, options) {
  // Only use Groq, no other fallback providers
  if (this.provider !== 'groq') {
    console.log('🔄 Switching to Groq as the only allowed provider...');
    this.switchProvider('groq');
    // ...
  }
}
```

**Fix: Make it configurable**
```javascript
// In aiProvider.js
async tryFallback(messages, options) {
  const fallbackProvider = process.env.FALLBACK_PROVIDER || process.env.AI_PROVIDER;
  if (this.provider !== fallbackProvider) {
    console.log(`🔄 Switching to ${fallbackProvider} as fallback...`);
    this.switchProvider(fallbackProvider);
    // ...
  }
}
```

## Step 4: Quick Setup Script

```bash
#!/bin/bash
# setup-groq.sh

echo "🚀 Setting up Groq as main LLM"
echo ""

# Check if .env exists
if [ ! -f .env ]; then
    cp .env.example .env
fi

# Get Groq API key
read -p "Enter your Groq API key: " groq_key

# Update .env
sed -i '' "s/AI_PROVIDER=.*/AI_PROVIDER=groq/" .env
sed -i '' "s/GROQ_API_KEY=.*/GROQ_API_KEY=$groq_key/" .env

echo "✅ Groq configured as main LLM"
echo ""
echo "Testing Groq..."

# Test script
node -e "
require('dotenv').config();
console.log('AI Provider:', process.env.AI_PROVIDER);
console.log('Groq Key:', process.env.GROQ_API_KEY ? '✅ Set' : '❌ Missing');

const AIProvider = require('./src/ai/aiProvider');
const ai = new AIProvider();
console.log('Using:', ai.provider, 'model:', ai.model);
"
```

## Step 5: Test Groq

```javascript
// test-groq.js
require('dotenv').config();
const AIProvider = require('./src/ai/aiProvider');

async function testGroq() {
  const ai = new AIProvider({ provider: 'groq' });
  
  console.log('🧪 Testing Groq LLM...');
  console.log('Provider:', ai.provider);
  console.log('Model:', ai.model);
  
  try {
    const response = await ai.generateResponse([
      { role: 'user', content: 'Say hello from Groq in 5 words' }
    ]);
    
    console.log('✅ Groq Response:', response.content);
  } catch (error) {
    console.error('❌ Error:', error.message);
  }
}

testGroq();
```

## Why Groq?

- **Speed**: Groq is 10x faster than most LLMs
- **Free Tier**: Generous free usage
- **Models**: Llama 3, Mixtral, and more
- **Low Latency**: Perfect for voice assistants

## Complete Solution - No Backend Required!

If you want to eliminate the backend entirely:

```java
// GroqService.java - Direct API calls from Android
public class GroqService {
    private static final String GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private final String apiKey;
    
    public GroqService(String apiKey) {
        this.apiKey = apiKey;
    }
    
    public void getResponse(String prompt, Callback callback) {
        JSONObject body = new JSONObject();
        body.put("model", "llama3-8b-8192");
        body.put("messages", new JSONArray()
            .put(new JSONObject()
                .put("role", "user")
                .put("content", prompt)));
        
        Request request = new Request.Builder()
            .url(GROQ_API_URL)
            .header("Authorization", "Bearer " + apiKey)
            .post(RequestBody.create(body.toString(), JSON))
            .build();
            
        // Make request...
    }
}
```

But remember: **API key in app = security risk!**