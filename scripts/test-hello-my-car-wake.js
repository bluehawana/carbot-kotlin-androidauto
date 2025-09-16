#!/usr/bin/env node
/*
 Offline Porcupine test: processes a 16kHz mono PCM WAV of "Hello my car"
 and reports whether the wake word was detected.
*/

const fs = require('fs');
const path = require('path');
const { Porcupine } = require('@picovoice/porcupine-node');

function readWavPcm16Mono(filePath) {
  const buf = fs.readFileSync(filePath);
  // Very basic WAV parser for PCM16 mono, header typically 44 bytes
  if (buf.toString('ascii', 0, 4) !== 'RIFF' || buf.toString('ascii', 8, 12) !== 'WAVE') {
    throw new Error('Not a WAV file');
  }
  // Find 'fmt ' chunk and 'data' chunk
  let offset = 12;
  let sampleRate = 0;
  let numChannels = 0;
  let bitsPerSample = 0;
  let dataOffset = -1;
  let dataSize = 0;
  while (offset + 8 <= buf.length) {
    const chunkId = buf.toString('ascii', offset, offset + 4);
    const chunkSize = buf.readUInt32LE(offset + 4);
    const chunkDataStart = offset + 8;
    if (chunkId === 'fmt ') {
      const audioFormat = buf.readUInt16LE(chunkDataStart + 0);
      numChannels = buf.readUInt16LE(chunkDataStart + 2);
      sampleRate = buf.readUInt32LE(chunkDataStart + 4);
      bitsPerSample = buf.readUInt16LE(chunkDataStart + 14);
      if (audioFormat !== 1) throw new Error('Only PCM format supported');
    } else if (chunkId === 'data') {
      dataOffset = chunkDataStart;
      dataSize = chunkSize;
      break;
    }
    offset = chunkDataStart + chunkSize;
  }
  if (dataOffset < 0) throw new Error('WAV data chunk not found');
  if (numChannels !== 1) throw new Error('WAV must be mono');
  if (bitsPerSample !== 16) throw new Error('WAV must be 16-bit');
  if (sampleRate !== 16000) throw new Error('WAV must be 16kHz sample rate');
  return buf.slice(dataOffset, dataOffset + dataSize);
}

async function main() {
  const accessKey = process.env.PICOVOICE_ACCESS_KEY;
  if (!accessKey) {
    console.error('PICOVOICE_ACCESS_KEY not set.');
    process.exit(2);
  }
  const modelPath = path.join(__dirname, '..', 'models', 'Hello-My-Car_en_mac_v3_0_0.ppn');
  if (!fs.existsSync(modelPath)) {
    console.error('Wake word model not found at', modelPath);
    process.exit(2);
  }

  const wavPath = process.argv[2] || path.join(__dirname, 'temp', 'hello_my_car_16k.wav');
  if (!fs.existsSync(wavPath)) {
    console.error('WAV file not found. Provide a 16kHz mono PCM16 WAV as arg or run scripts/generate-hello-wav.sh');
    process.exit(2);
  }

  const keywordPaths = [modelPath];
  const sensitivities = [parseFloat(process.env.WAKE_WORD_SENSITIVITY) || 0.5];
  const porcupine = new Porcupine(accessKey, keywordPaths, sensitivities);
  const frameLen = porcupine.frameLength;

  const pcm = readWavPcm16Mono(wavPath);
  let detected = false;
  for (let i = 0; i + frameLen * 2 <= pcm.length; i += frameLen * 2) {
    const frame = new Int16Array(frameLen);
    for (let j = 0; j < frameLen; j++) {
      frame[j] = pcm.readInt16LE(i + j * 2);
    }
    const idx = porcupine.process(frame);
    if (idx >= 0) {
      detected = true;
      break;
    }
  }
  porcupine.release();

  if (detected) {
    console.log('SUCCESS: Wake word "Hello My Car" detected in WAV.');
    process.exit(0);
  } else {
    console.log('FAIL: Wake word not detected in WAV.');
    process.exit(1);
  }
}

main().catch((e) => { console.error(e); process.exit(1); });

