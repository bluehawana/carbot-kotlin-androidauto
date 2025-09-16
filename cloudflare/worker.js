export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const { pathname } = url;

    // Basic CORS for app use
    const corsHeaders = {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET,POST,OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type,Authorization'
    };
    if (request.method === 'OPTIONS') {
      return new Response(null, { headers: corsHeaders });
    }

    try {
      if (pathname === '/health') {
        return json({ status: 'healthy', ts: Date.now() }, corsHeaders);
      }

      if (pathname === '/api/wake-word' && request.method === 'POST') {
        // Wake word proxy endpoint (no-op, for UI parity)
        return json({ success: true, message: 'Wake word triggered' }, corsHeaders);
      }

      if ((pathname === '/api/voice' || pathname === '/api/voice-command') && request.method === 'POST') {
        const body = await request.json();
        const command = body?.command || '';
        if (!command) {
          return json({ success: false, error: 'Command text is required' }, corsHeaders, 400);
        }

        const provider = env.GROQ_API_URL || 'https://api.groq.com/openai/v1/chat/completions';
        const model = env.GROQ_MODEL || 'llama-3.1-70b-versatile';
        const apiKey = env.GROQ_API_KEY;
        if (!apiKey) {
          return json({ success: false, error: 'Server not configured (missing GROQ_API_KEY)' }, corsHeaders, 500);
        }

        const payload = {
          model,
          temperature: 0.6,
          max_tokens: 256,
          messages: [
            { role: 'system', content: 'You are CarBot, a concise, safety-focused in-car assistant. Keep replies short.' },
            { role: 'user', content: command }
          ]
        };

        const resp = await fetch(provider, {
          method: 'POST',
          headers: {
            'Authorization': `Bearer ${apiKey}`,
            'Content-Type': 'application/json'
          },
          body: JSON.stringify(payload)
        });

        if (!resp.ok) {
          return json({ success: false, error: `Upstream error ${resp.status}` }, corsHeaders, 500);
        }

        const data = await resp.json();
        const text = data?.choices?.[0]?.message?.content || 'I am ready to help.';
        return json({ success: true, command, response: text, timestamp: new Date().toISOString() }, corsHeaders);
      }

      return json({ success: false, error: 'Not found' }, corsHeaders, 404);
    } catch (err) {
      return json({ success: false, error: err?.message || 'Server error' }, corsHeaders, 500);
    }
  }
};

function json(obj, headers = {}, status = 200) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: { 'Content-Type': 'application/json', ...headers }
  });
}

