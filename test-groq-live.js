#!/usr/bin/env node

/**
 * Live test of Groq API integration
 */

require('dotenv').config();
const https = require('https');

console.log('🚀 Testing Groq API Integration\n');

// Configuration from .env
console.log('Configuration:');
console.log(`AI_PROVIDER: ${process.env.AI_PROVIDER}`);
console.log(`GROQ_API_KEY: ${process.env.GROQ_API_KEY.substring(0, 20)}...`);
console.log(`Model: llama-3.1-8b-instant\n`);

// Make actual API call
const data = JSON.stringify({
  messages: [{
    role: "system",
    content: "You are CarBot, an AI assistant for vehicles. Be helpful and concise."
  }, {
    role: "user",
    content: "Hello! Can you tell me what you can help with in a car?"
  }],
  model: "llama-3.1-8b-instant",
  temperature: 0.7,
  max_tokens: 150
});

const options = {
  hostname: 'api.groq.com',
  path: '/openai/v1/chat/completions',
  method: 'POST',
  headers: {
    'Authorization': `Bearer ${process.env.GROQ_API_KEY}`,
    'Content-Type': 'application/json',
    'Content-Length': data.length
  }
};

console.log('📡 Sending request to Groq API...\n');

const req = https.request(options, (res) => {
  let body = '';
  
  res.on('data', (chunk) => body += chunk);
  
  res.on('end', () => {
    if (res.statusCode === 200) {
      const response = JSON.parse(body);
      console.log('✅ Success! Groq API Response:\n');
      console.log('Assistant:', response.choices[0].message.content);
      console.log('\n📊 Usage:', response.usage);
      console.log('🏷️ Model:', response.model);
    } else {
      console.log('❌ Error:', res.statusCode);
      console.log(body);
    }
  });
});

req.on('error', (e) => {
  console.error('❌ Request failed:', e.message);
});

req.write(data);
req.end();