#!/usr/bin/env node

/**
 * Test backend with Gemini AI provider
 */

require('dotenv').config();
const AIProvider = require('./src/ai/aiProvider');
const http = require('http');

console.log('🧪 Testing Backend with Gemini AI\n');

// Test 1: Direct AI Provider test
console.log('1️⃣ Testing AIProvider with Gemini...');
console.log(`   AI_PROVIDER: ${process.env.AI_PROVIDER}`);
console.log(`   GEMINI_API_KEY: ${process.env.GEMINI_API_KEY?.substring(0, 10)}...`);

async function testAIProvider() {
  try {
    const ai = new AIProvider();
    console.log(`   Provider: ${ai.provider}`);
    console.log(`   Model: ${ai.model}`);
    console.log(`   Base URL: ${ai.baseURL}`);
    
    const response = await ai.generateResponse([
      { role: 'user', content: 'Say "Hello from Gemini!" in exactly 5 words.' }
    ]);
    
    console.log('   ✅ Response:', response.content || response);
  } catch (error) {
    console.error('   ❌ Error:', error.message);
  }
}

// Test 2: Backend API test
async function testBackendAPI() {
  console.log('\n2️⃣ Testing Backend API...');
  
  return new Promise((resolve) => {
    const postData = JSON.stringify({
      command: 'Hello, test the CarBot AI'
    });
    
    const options = {
      hostname: 'localhost',
      port: 3000,
      path: '/api/voice',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': postData.length
      }
    };
    
    const req = http.request(options, (res) => {
      let data = '';
      
      res.on('data', (chunk) => {
        data += chunk;
      });
      
      res.on('end', () => {
        if (res.statusCode === 200) {
          try {
            const response = JSON.parse(data);
            console.log('   ✅ Backend Response:', response.response || response.message);
          } catch (e) {
            console.log('   ✅ Backend Response:', data);
          }
        } else {
          console.log('   ❌ Backend Error:', res.statusCode, data);
        }
        resolve();
      });
    });
    
    req.on('error', (error) => {
      console.error('   ❌ Connection Error:', error.message);
      console.log('   💡 Start the backend with: npm start');
      resolve();
    });
    
    req.write(postData);
    req.end();
  });
}

// Test 3: Check backend health
async function testBackendHealth() {
  console.log('\n3️⃣ Checking Backend Health...');
  
  return new Promise((resolve) => {
    http.get('http://localhost:3000/api/health', (res) => {
      let data = '';
      
      res.on('data', (chunk) => {
        data += chunk;
      });
      
      res.on('end', () => {
        if (res.statusCode === 200) {
          console.log('   ✅ Backend is healthy');
          try {
            const health = JSON.parse(data);
            console.log('   Status:', health);
          } catch (e) {
            console.log('   Response:', data);
          }
        } else {
          console.log('   ❌ Backend unhealthy:', res.statusCode);
        }
        resolve();
      });
    }).on('error', (error) => {
      console.log('   ❌ Backend not running');
      console.log('   💡 Start with: npm start');
      resolve();
    });
  });
}

// Run all tests
async function runTests() {
  await testAIProvider();
  await testBackendHealth();
  await testBackendAPI();
  
  console.log('\n📋 Summary:');
  console.log('• Gemini API Key: ' + (process.env.GEMINI_API_KEY ? '✅ Configured' : '❌ Missing'));
  console.log('• AI Provider: ' + process.env.AI_PROVIDER);
  console.log('• Backend URL: http://localhost:3000');
  console.log('\n💡 To start backend: npm start');
}

runTests().catch(console.error);