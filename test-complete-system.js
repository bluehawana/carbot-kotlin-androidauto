#!/usr/bin/env node

/**
 * Complete system test with Groq integration
 */

const { spawn } = require('child_process');
const http = require('http');
const fs = require('fs');

console.log('🚀 Complete CarBot System Test with Groq\n');
console.log('========================================\n');

// Step 1: Check configuration
console.log('📋 Step 1: Checking Configuration\n');
require('dotenv').config();

console.log(`AI Provider: ${process.env.AI_PROVIDER}`);
console.log(`Groq API Key: ${process.env.GROQ_API_KEY ? '✅ Configured' : '❌ Missing'}`);
console.log(`Gemini API Key: ${process.env.GEMINI_API_KEY ? '✅ Configured' : '❌ Missing'}\n`);

// Step 2: Start backend server
console.log('🎯 Step 2: Starting Backend Server\n');

const backend = spawn('node', ['src/index.js'], {
  env: { ...process.env },
  detached: false
});

let serverReady = false;

backend.stdout.on('data', (data) => {
  const output = data.toString();
  console.log(`Backend: ${output.trim()}`);
  
  if (output.includes('server running on port 3000')) {
    serverReady = true;
  }
});

backend.stderr.on('data', (data) => {
  console.error(`Backend Error: ${data}`);
});

// Wait for server to be ready
async function waitForServer() {
  console.log('⏳ Waiting for server to be ready...\n');
  
  for (let i = 0; i < 30; i++) {
    try {
      await new Promise((resolve, reject) => {
        http.get('http://localhost:3000/health', (res) => {
          if (res.statusCode === 200) {
            resolve();
          } else {
            reject(new Error(`Status ${res.statusCode}`));
          }
        }).on('error', reject);
      });
      
      console.log('✅ Server is ready!\n');
      return true;
    } catch (e) {
      await new Promise(resolve => setTimeout(resolve, 1000));
    }
  }
  
  console.log('❌ Server failed to start\n');
  return false;
}

// Test functions
async function testHealthCheck() {
  console.log('🏥 Test 1: Health Check');
  
  return new Promise((resolve) => {
    http.get('http://localhost:3000/health', (res) => {
      let data = '';
      res.on('data', chunk => data += chunk);
      res.on('end', () => {
        console.log(`Status: ${res.statusCode}`);
        console.log(`Response: ${data}\n`);
        resolve(res.statusCode === 200);
      });
    }).on('error', (err) => {
      console.log(`Error: ${err.message}\n`);
      resolve(false);
    });
  });
}

async function testVoiceCommand(command) {
  console.log(`🎤 Test 2: Voice Command - "${command}"`);
  
  return new Promise((resolve) => {
    const data = JSON.stringify({
      command: command,
      timestamp: Date.now(),
      source: 'test'
    });
    
    const options = {
      hostname: 'localhost',
      port: 3000,
      path: '/api/voice-command',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': data.length
      }
    };
    
    const req = http.request(options, (res) => {
      let body = '';
      res.on('data', chunk => body += chunk);
      res.on('end', () => {
        console.log(`Status: ${res.statusCode}`);
        try {
          const response = JSON.parse(body);
          console.log(`AI Response: ${response.response || response.message}`);
          console.log(`Provider Used: ${response.provider || 'Check logs'}\n`);
        } catch (e) {
          console.log(`Response: ${body}\n`);
        }
        resolve(res.statusCode === 200);
      });
    });
    
    req.on('error', (err) => {
      console.log(`Error: ${err.message}\n`);
      resolve(false);
    });
    
    req.write(data);
    req.end();
  });
}

async function testWakeWord() {
  console.log('👂 Test 3: Wake Word Detection');
  
  return new Promise((resolve) => {
    const data = JSON.stringify({
      phrase: "Hello my car",
      source: 'test'
    });
    
    const options = {
      hostname: 'localhost',
      port: 3000,
      path: '/api/wake-word',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': data.length
      }
    };
    
    const req = http.request(options, (res) => {
      let body = '';
      res.on('data', chunk => body += chunk);
      res.on('end', () => {
        console.log(`Status: ${res.statusCode}`);
        console.log(`Response: ${body}\n`);
        resolve(res.statusCode === 200);
      });
    });
    
    req.on('error', (err) => {
      console.log(`Error: ${err.message}\n`);
      resolve(false);
    });
    
    req.write(data);
    req.end();
  });
}

// Main test sequence
async function runTests() {
  const ready = await waitForServer();
  if (!ready) {
    backend.kill();
    process.exit(1);
  }
  
  console.log('🧪 Step 3: Running API Tests\n');
  console.log('=' .repeat(50) + '\n');
  
  // Run all tests
  const results = {
    health: await testHealthCheck(),
    voice1: await testVoiceCommand("Hello, what can you help me with?"),
    voice2: await testVoiceCommand("What's the weather like today?"),
    voice3: await testVoiceCommand("Navigate to the nearest gas station"),
    wakeWord: await testWakeWord()
  };
  
  // Summary
  console.log('📊 Test Summary:\n');
  console.log(`Health Check: ${results.health ? '✅ Pass' : '❌ Fail'}`);
  console.log(`Voice Commands: ${results.voice1 && results.voice2 && results.voice3 ? '✅ Pass' : '❌ Fail'}`);
  console.log(`Wake Word: ${results.wakeWord ? '✅ Pass' : '❌ Fail'}`);
  
  console.log('\n🎯 Android Integration:\n');
  console.log('The Android app would make the same API calls:');
  console.log('1. CarBotApiService.sendVoiceCommand() → POST /api/voice-command');
  console.log('2. CarBotApiService.triggerWakeWord() → POST /api/wake-word');
  console.log('3. CarBotApiService.checkHealth() → GET /health\n');
  
  console.log('💡 Next Steps:');
  console.log('1. Deploy this backend to cloud (vercel, railway, etc.)');
  console.log('2. Update Android BASE_URL to cloud URL');
  console.log('3. Rebuild APK');
  console.log('4. Users can use CarBot without npm start!\n');
  
  // Cleanup
  console.log('🛑 Stopping backend server...\n');
  backend.kill();
  process.exit(0);
}

// Handle cleanup on exit
process.on('SIGINT', () => {
  console.log('\n🛑 Interrupted, cleaning up...');
  backend.kill();
  process.exit(0);
});

// Run the tests
setTimeout(runTests, 3000); // Give server time to start