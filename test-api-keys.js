#!/usr/bin/env node

/**
 * Test script to verify API keys are working
 */

const https = require('https');
const fs = require('fs');
const path = require('path');
require('dotenv').config();

console.log('🔑 Testing API Keys...\n');

// Colors for output
const colors = {
  green: '\x1b[32m',
  red: '\x1b[31m',
  yellow: '\x1b[33m',
  reset: '\x1b[0m'
};

// Test Gemini API
async function testGeminiAPI() {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey || apiKey === 'your-gemini-api-key') {
    return { service: 'Gemini', status: 'not configured', message: 'No API key found' };
  }

  try {
    const response = await new Promise((resolve, reject) => {
      const data = JSON.stringify({
        contents: [{
          parts: [{
            text: "Say hello"
          }]
        }]
      });

      const options = {
        hostname: 'generativelanguage.googleapis.com',
        path: `/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`,
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Content-Length': data.length
        }
      };

      const req = https.request(options, (res) => {
        let body = '';
        res.on('data', (chunk) => body += chunk);
        res.on('end', () => {
          if (res.statusCode === 200) {
            resolve({ status: 'working', response: JSON.parse(body) });
          } else {
            reject(new Error(`HTTP ${res.statusCode}: ${body}`));
          }
        });
      });

      req.on('error', reject);
      req.write(data);
      req.end();
    });

    return { 
      service: 'Gemini', 
      status: 'working', 
      message: 'API key is valid',
      apiKey: apiKey.substring(0, 10) + '...'
    };
  } catch (error) {
    return { 
      service: 'Gemini', 
      status: 'failed', 
      message: error.message,
      apiKey: apiKey.substring(0, 10) + '...'
    };
  }
}

// Test Groq API
async function testGroqAPI() {
  const apiKey = process.env.GROQ_API_KEY;
  if (!apiKey || apiKey === 'your-groq-api-key') {
    return { service: 'Groq', status: 'not configured', message: 'No API key found' };
  }

  try {
    const response = await new Promise((resolve, reject) => {
      const data = JSON.stringify({
        messages: [{
          role: "user",
          content: "Say hello"
        }],
        model: "llama-3.1-8b-instant"
      });

      const options = {
        hostname: 'api.groq.com',
        path: '/openai/v1/chat/completions',
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${apiKey}`,
          'Content-Type': 'application/json',
          'Content-Length': data.length
        }
      };

      const req = https.request(options, (res) => {
        let body = '';
        res.on('data', (chunk) => body += chunk);
        res.on('end', () => {
          if (res.statusCode === 200) {
            resolve({ status: 'working', response: JSON.parse(body) });
          } else {
            reject(new Error(`HTTP ${res.statusCode}: ${body}`));
          }
        });
      });

      req.on('error', reject);
      req.write(data);
      req.end();
    });

    return { 
      service: 'Groq', 
      status: 'working', 
      message: 'API key is valid',
      apiKey: apiKey.substring(0, 10) + '...'
    };
  } catch (error) {
    return { 
      service: 'Groq', 
      status: 'failed', 
      message: error.message,
      apiKey: apiKey.substring(0, 10) + '...'
    };
  }
}

// Test Picovoice
function testPicovoice() {
  const apiKey = process.env.PICOVOICE_ACCESS_KEY;
  if (!apiKey || apiKey === 'your-picovoice-access-key') {
    return { service: 'Picovoice', status: 'not configured', message: 'No API key found (using simulated wake word)' };
  }

  // Picovoice keys are typically 64 characters
  if (apiKey.length < 50) {
    return { 
      service: 'Picovoice', 
      status: 'invalid', 
      message: 'API key too short',
      apiKey: apiKey.substring(0, 10) + '...'
    };
  }

  return { 
    service: 'Picovoice', 
    status: 'configured', 
    message: 'API key present (validation requires SDK)',
    apiKey: apiKey.substring(0, 10) + '...'
  };
}

// Check Ollama (local AI)
async function testOllama() {
  try {
    const response = await new Promise((resolve, reject) => {
      const options = {
        hostname: 'localhost',
        port: 11434,
        path: '/api/tags',
        method: 'GET'
      };

      const req = https.request(options, (res) => {
        let body = '';
        res.on('data', (chunk) => body += chunk);
        res.on('end', () => {
          if (res.statusCode === 200) {
            resolve({ status: 'working', response: JSON.parse(body) });
          } else {
            reject(new Error(`HTTP ${res.statusCode}`));
          }
        });
      });

      req.on('error', () => reject(new Error('Connection refused')));
      req.setTimeout(2000, () => {
        req.destroy();
        reject(new Error('Timeout'));
      });
      req.end();
    });

    const models = response.response.models || [];
    return { 
      service: 'Ollama', 
      status: 'working', 
      message: `Local AI running with ${models.length} models`,
      models: models.map(m => m.name).slice(0, 3)
    };
  } catch (error) {
    return { 
      service: 'Ollama', 
      status: 'not running', 
      message: 'Install from https://ollama.ai'
    };
  }
}

// Main test function
async function runTests() {
  const tests = [
    testGeminiAPI(),
    testGroqAPI(),
    testPicovoice(),
    testOllama()
  ];

  const results = await Promise.all(tests);
  
  console.log('📊 API Test Results:\n');
  
  results.forEach(result => {
    const icon = result.status === 'working' ? '✅' : 
                 result.status === 'configured' ? '🔧' :
                 result.status === 'not configured' ? '⚠️' : '❌';
    
    const color = result.status === 'working' ? colors.green :
                  result.status === 'configured' ? colors.yellow :
                  result.status === 'not configured' ? colors.yellow : colors.red;
    
    console.log(`${icon} ${result.service}: ${color}${result.status}${colors.reset}`);
    console.log(`   ${result.message}`);
    if (result.apiKey) {
      console.log(`   Key: ${result.apiKey}`);
    }
    if (result.models) {
      console.log(`   Models: ${result.models.join(', ')}`);
    }
    console.log();
  });

  // Show current AI provider
  console.log(`🤖 Current AI Provider: ${colors.yellow}${process.env.AI_PROVIDER || 'not set'}${colors.reset}\n`);

  // Recommendations
  console.log('💡 Recommendations:\n');
  
  if (results.find(r => r.service === 'Groq' && r.status === 'not configured')) {
    console.log('• Get a free Groq API key: https://console.groq.com/');
  }
  
  if (results.find(r => r.service === 'Picovoice' && r.status === 'not configured')) {
    console.log('• Get a free Picovoice key: https://console.picovoice.ai/');
  }
  
  if (results.find(r => r.service === 'Ollama' && r.status === 'not running')) {
    console.log('• Install Ollama for local AI: https://ollama.ai');
  }

  // Check Android app configuration
  console.log('\n📱 Android App Configuration:\n');
  
  const picovoiceConfigPath = path.join(__dirname, 'android/app/src/main/java/com/aicarbot/app/config/PicovoiceConfig.java');
  if (fs.existsSync(picovoiceConfigPath)) {
    const content = fs.readFileSync(picovoiceConfigPath, 'utf8');
    if (content.includes('YOUR_PICOVOICE_ACCESS_KEY_HERE')) {
      console.log('⚠️  PicovoiceConfig.java still has placeholder key');
      console.log('   Update line 23 with your actual Picovoice key');
    } else {
      console.log('✅ PicovoiceConfig.java appears to be configured');
    }
  }

  // Show backend API endpoint
  const apiServicePath = path.join(__dirname, 'android/app/src/main/java/com/aicarbot/app/CarBotApiService.java');
  if (fs.existsSync(apiServicePath)) {
    const content = fs.readFileSync(apiServicePath, 'utf8');
    const match = content.match(/BASE_URL\s*=\s*"([^"]+)"/);
    if (match) {
      console.log(`\n🌐 Backend API: ${match[1]}`);
      
      // Test backend connection
      try {
        const url = new URL(match[1] + '/api/health');
        const healthCheck = await new Promise((resolve, reject) => {
          const protocol = url.protocol === 'https:' ? https : require('http');
          const options = {
            hostname: url.hostname,
            port: url.port || (url.protocol === 'https:' ? 443 : 80),
            path: url.pathname,
            method: 'GET'
          };

          const req = protocol.request(options, (res) => {
            if (res.statusCode === 200) {
              resolve('connected');
            } else {
              reject(new Error(`HTTP ${res.statusCode}`));
            }
          });

          req.on('error', reject);
          req.setTimeout(2000, () => {
            req.destroy();
            reject(new Error('Timeout'));
          });
          req.end();
        });

        console.log('✅ Backend server is running');
      } catch (error) {
        console.log('❌ Backend server not reachable');
        console.log('   Start with: npm start');
      }
    }
  }
}

// Run tests
runTests().catch(console.error);