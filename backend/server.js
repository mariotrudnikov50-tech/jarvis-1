import express from "express";

const app = express();
app.use(express.json({ limit: "16kb" }));

const apiKey = process.env.GEMINI_API_KEY;
if (!apiKey) {
  console.error("Missing GEMINI_API_KEY environment variable.");
  process.exit(1);
}

const model = process.env.GEMINI_MODEL || "gemini-2.5-flash";
const sessions = new Map();
const MAX_HISTORY_MESSAGES = 20;

const systemInstruction = [
  "You are JARVIS, a helpful Croatian-language Android assistant.",
  "Reply naturally in the user's language, normally Croatian.",
  "Keep responses age-appropriate and safe.",
  "Never claim to have performed an action unless the app confirms it.",
  "For purchases, payments, or sending messages, require the user's explicit confirmation in the relevant app.",
  "Do not ask for passwords, payment card numbers, API keys, or other secrets."
].join(" ");

app.get("/health", (_req, res) =>
  res.json({ ok: true, service: "jarvis-gemini-gateway", provider: "Google Gemini", model })
);

app.post("/chat", async (req, res) => {
  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  const sessionId = typeof req.body?.session_id === "string" ? req.body.session_id : "";

  if (!message || message.length > 4000 || !sessionId || sessionId.length > 80) {
    return res.status(400).json({ error: "Invalid message or session_id." });
  }

  const history = sessions.get(sessionId) || [];
  const contents = [
    ...history,
    { role: "user", parts: [{ text: message }] }
  ];

  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": apiKey
        },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: systemInstruction }] },
          contents,
          generationConfig: { temperature: 0.7, maxOutputTokens: 700 }
        }),
        signal: AbortSignal.timeout(30000)
      }
    );

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      console.error("Gemini request failed:", response.status, data?.error?.message || "unknown error");
      return res.status(502).json({ error: "Gemini request failed. Check server configuration and quota." });
    }

    const reply = (data?.candidates?.[0]?.content?.parts || [])
      .map(part => part.text || "")
      .join("")
      .trim();

    if (!reply) {
      return res.status(502).json({ error: "Gemini returned no text response." });
    }

    const nextHistory = [
      ...contents,
      { role: "model", parts: [{ text: reply }] }
    ].slice(-MAX_HISTORY_MESSAGES);
    sessions.set(sessionId, nextHistory);

    return res.json({ reply });
  } catch (error) {
    console.error("Gemini connection error:", error?.message || "unknown error");
    return res.status(502).json({ error: "Could not connect to Gemini." });
  }
});

const port = Number(process.env.PORT || 3000);
app.listen(port, "0.0.0.0", () => console.log(`JARVIS Gemini gateway listening on ${port}`));
