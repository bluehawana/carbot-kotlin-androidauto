#!/usr/bin/env bash
set -euo pipefail

# Deploys cloudflare/worker.js via wrangler using API token (non-interactive)
# Requires env vars: CLOUDFLARE_ACCOUNT_ID, CLOUDFLARE_API_TOKEN, GROQ_API_KEY

here=$(cd "$(dirname "$0")" && pwd)
repo_root=$(cd "$here/.." && pwd)
cd "$repo_root"

if ! command -v wrangler >/dev/null 2>&1; then
  echo "wrangler not found. Installing local CLI..." >&2
  npm -g install wrangler@^3 || npx -y wrangler@^3 --version >/dev/null
fi

CF_ACC_ID=${CLOUDFLARE_ACCOUNT_ID:-}
CF_API_TOKEN=${CLOUDFLARE_API_TOKEN:-}
GROQ_KEY=${GROQ_API_KEY:-}

if [[ -z "$CF_ACC_ID" || -z "$CF_API_TOKEN" || -z "$GROQ_KEY" ]]; then
  echo "Missing env vars. Please export CLOUDFLARE_ACCOUNT_ID, CLOUDFLARE_API_TOKEN, GROQ_API_KEY." >&2
  exit 1
fi

cfg="cloudflare/wrangler.toml"
if [[ ! -f "$cfg" ]]; then
  echo "Config $cfg not found" >&2
  exit 1
fi

echo "Configuring account_id in $cfg ..."
tmpcfg=$(mktemp)
awk -v id="$CF_ACC_ID" 'BEGIN{set=0} {if($0 ~ /^account_id\s*=.*/){print "account_id = \"" id "\""; set=1} else print $0} END{if(set==0) print "account_id = \"" id "\""}' "$cfg" > "$tmpcfg"
mv "$tmpcfg" "$cfg"

echo "Setting GROQ_API_KEY secret (non-interactive)..."
WRANGLER="wrangler --config $cfg --api-token $CF_API_TOKEN"
echo -n "$GROQ_KEY" | $WRANGLER secret put GROQ_API_KEY --raw >/dev/null

echo "Deploying worker..."
pushd cloudflare >/dev/null
$WRANGLER deploy
popd >/dev/null

echo "Done. Use wrangler tail or wrangler versions list to inspect."

