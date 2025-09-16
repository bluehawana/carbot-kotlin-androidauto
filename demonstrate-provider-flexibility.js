#!/usr/bin/env node

/**
 * This script demonstrates that Groq is NOT hardcoded
 * The AI provider can be changed dynamically via environment variable
 */

require('dotenv').config();
const AIProvider = require('./src/ai/aiProvider');

console.log('🎯 Demonstrating AI Provider Flexibility\n');

// Show current configuration
console.log('📋 Current Configuration:');
console.log(`   AI_PROVIDER in .env: ${process.env.AI_PROVIDER}`);
console.log(`   GROQ_API_KEY: ${process.env.GROQ_API_KEY ? '✅ Configured' : '❌ Not found'}`);
console.log(`   GEMINI_API_KEY: ${process.env.GEMINI_API_KEY ? '✅ Configured' : '❌ Not found'}\n`);

// Test 1: Use Groq (current .env setting)
console.log('Test 1: Using Groq from .env setting');
const groqProvider = new AIProvider({ provider: process.env.AI_PROVIDER });
console.log(`✅ Provider: ${groqProvider.provider}`);
console.log(`✅ Model: ${groqProvider.model}\n`);

// Test 2: Override to use Gemini
console.log('Test 2: Override to use Gemini');
const geminiProvider = new AIProvider({ provider: 'gemini' });
console.log(`✅ Provider: ${geminiProvider.provider}`);
console.log(`✅ Model: ${geminiProvider.model}\n`);

// Test 3: Change environment variable dynamically
console.log('Test 3: Change AI_PROVIDER dynamically');
process.env.AI_PROVIDER = 'gemini';
const dynamicProvider = new AIProvider();
console.log(`✅ Provider: ${dynamicProvider.provider} (changed from groq to gemini)`);
console.log(`✅ Model: ${dynamicProvider.model}\n`);

// Test 4: Show provider options are respected
console.log('Test 4: Available providers that can be configured:');
const providers = ['groq', 'gemini', 'openai', 'claude', 'together', 'cohere', 'ollama'];
providers.forEach(p => {
  const testProvider = new AIProvider({ provider: p });
  console.log(`   - ${p}: model = ${testProvider.model}`);
});

console.log('\n✨ Key Points:');
console.log('1. Groq is NOT hardcoded - it\'s just the current setting in .env');
console.log('2. You can change AI_PROVIDER to any supported provider');
console.log('3. The provider option in code overrides .env settings');
console.log('4. Each provider uses its appropriate model automatically');

console.log('\n💡 To change the default provider:');
console.log('   1. Edit .env and change AI_PROVIDER=groq to AI_PROVIDER=gemini (or others)');
console.log('   2. Or pass { provider: "gemini" } when creating AIProvider in code');