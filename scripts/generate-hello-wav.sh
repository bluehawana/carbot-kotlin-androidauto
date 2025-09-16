#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="temp"
AIFF_FILE="$OUT_DIR/hello_my_car.aiff"
WAV_FILE="$OUT_DIR/hello_my_car_16k.wav"

mkdir -p "$OUT_DIR"

echo "Synthesizing 'Hello my car' via system TTS..."
say -v Samantha -o "$AIFF_FILE" --data-format=LEI16@44100 "Hello my car" >/dev/null 2>&1 || {
  echo "macOS 'say' command not available. Please record a sample manually." >&2
  exit 1
}

echo "Converting to 16kHz mono WAV (PCM 16-bit)..."
afconvert -f WAVE -d LEI16@16000 -c 1 "$AIFF_FILE" "$WAV_FILE"

echo "Created: $WAV_FILE"

