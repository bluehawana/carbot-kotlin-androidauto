// Simple cloud function (Vercel/Netlify)
// File: api/chat.js

export default async function handler(req, res) {
  const { message } = req.body;
  
  // Your Groq API call here
  const response = await fetch('https://api.groq.com/openai/v1/chat/completions', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + process.env.GROQ_API_KEY,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      model: 'llama3-70b-8192',
      messages: [{ role: 'user', content: message }]
    })
  });
  
  const data = await response.json();
  res.json({ reply: data.choices[0].message.content });
}
