import express from "express";

const app = express();
app.use(express.json({ limit: "16kb" }));

const apiKey = process.env.GEMINI_API_KEY;
if (!apiKey) {
  console.error("Missing GEMINI_API_KEY environment variable.");
  process.exit(1);
}

const model = process.env.GEMINI_MODEL || "gemini-3.5-flash-lite";
const sessions = new Map();
const MAX_HISTORY_MESSAGES = 20;

const systemInstruction = [
  "You are JARVIS, a helpful Croatian-language Android assistant.",
  "Reply naturally in Croatian unless the user uses another language.",
  "You may call only the explicitly declared device functions when a request clearly asks for that action.",
  "Never claim an action succeeded; the Android app will report whether it succeeded.",
  "Never initiate purchases, payments, orders, message sending, account changes, or deletion.",
  "Opening an app or its settings is allowed. The user must confirm consequential actions themselves.",
  "If the request is unclear, ask a short clarifying question instead of calling a function.",
  "Keep responses age-appropriate and safe. Never ask for passwords, API keys, or payment details."
].join(" ");

const tools = [{
  functionDeclarations: [
    {
      name: "open_app",
      description: "Open one of the user's installed supported apps. Use only when explicitly requested.",
      parameters: {
        type: "OBJECT",
        properties: { app: { type: "STRING", description: "One of: Wolt, Glovo, Revolut, Google Maps, WhatsApp, YouTube, Bolt Food, Spotify" } },
        required: ["app"]
      }
    },
    {
      name: "go_home",
      description: "Go to the Android home screen when explicitly requested.",
      parameters: { type: "OBJECT", properties: {} }
    },
    {
      name: "go_back",
      description: "Perform Android Back when explicitly requested.",
      parameters: { type: "OBJECT", properties: {} }
    },
    {
      name: "scroll_screen",
      description: "Scroll the current screen up or down when explicitly requested.",
      parameters: {
        type: "OBJECT",
        properties: { direction: { type: "STRING", enum: ["up", "down"] } },
        required: ["direction"]
      }
    },
    {
      name: "adjust_volume",
      description: "Raise or lower the device media volume when explicitly requested.",
      parameters: {
        type: "OBJECT",
        properties: { direction: { type: "STRING", enum: ["up", "down"] } },
        required: ["direction"]
      }
    },
    {
      name: "open_settings",
      description: "Open Android Wi-Fi or Bluetooth settings when explicitly requested.",
      parameters: {
        type: "OBJECT",
        properties: { panel: { type: "STRING", enum: ["wifi", "bluetooth"] } },
        required: ["panel"]
      }
    }
  ]
}];

app.get("/health", (_req, res) =>
  res.json({ ok: true, service: "jarvis-gemini-agent", provider: "Google Gemini", model })
);

app.post("/chat", async (req, res) => {
  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  const sessionId = typeof req.body?.session_id === "string" ? req.body.session_id : "";

  if (!message || message.length > 4000 || !sessionId || sessionId.length > 80) {
    return res.status(400).json({ error: "Invalid message or session_id." });
  }

  const history = sessions.get(sessionId) || [];
  const contents = [...history, { role: "user", parts: [{ text: message }] }];

  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: systemInstruction }] },
          contents,
          tools,
          toolConfig: { functionCallingConfig: { mode: "AUTO" } },
          generationConfig: { temperature: 0.4, maxOutputTokens: 700 }
        }),
        signal: AbortSignal.timeout(30000)
      }
    );

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      console.error("Gemini request failed:", response.status, data?.error?.message || "unknown error");
      return res.status(502).json({ error: "Gemini request failed. Check server configuration and quota." });
    }

    const candidate = data?.candidates?.[0]?.content;
    const parts = candidate?.parts || [];
    const callPart = parts.find(part => part.functionCall?.name);
    const reply = parts.map(part => part.text || "").join("").trim();

    if (callPart) {
      const allowed = new Set(["open_app", "go_home", "go_back", "scroll_screen", "adjust_volume", "open_settings"]);
      const name = callPart.functionCall.name;
      if (!allowed.has(name)) {
        return res.status(502).json({ error: "The agent requested an unsupported action." });
      }
      const action = { name, args: callPart.functionCall.args || {} };
      const safeReply = reply || "U redu, pokušavam izvršiti naredbu.";
      const nextHistory = [...contents, { role: "model", parts: [{ text: safeReply }] }].slice(-MAX_HISTORY_MESSAGES);
      sessions.set(sessionId, nextHistory);
      return res.json({ reply: safeReply, action });
    }

    if (!reply) return res.status(502).json({ error: "Gemini returned no text response." });

    const nextHistory = [...contents, { role: "model", parts: [{ text: reply }] }].slice(-MAX_HISTORY_MESSAGES);
    sessions.set(sessionId, nextHistory);
    return res.json({ reply, action: null });
  } catch (error) {
    console.error("Gemini connection error:", error?.message || "unknown error");
    return res.status(502).json({ error: "Could not connect to Gemini." });
  }
});

const port = Number(process.env.PORT || 3000);
app.listen(port, "0.0.0.0", () => console.log(`JARVIS Gemini agent listening on ${port}`));
