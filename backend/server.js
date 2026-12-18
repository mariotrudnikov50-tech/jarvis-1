import express from "express";
import OpenAI from "openai";

const app = express();
app.use(express.json({ limit: "16kb" }));

const apiKey = process.env.OPENAI_API_KEY;
if (!apiKey) {
  console.error("Missing OPENAI_API_KEY environment variable.");
  process.exit(1);
}
const client = new OpenAI({ apiKey });
const model = process.env.OPENAI_MODEL || "gpt-4.1-mini";
const sessions = new Map();

app.get("/health", (_req, res) => res.json({ ok: true, service: "jarvis-ai-gateway" }));

app.post("/chat", async (req, res) => {
  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  const sessionId = typeof req.body?.session_id === "string" ? req.body.session_id : "";
  if (!message || message.length > 4000 || !sessionId || sessionId.length > 80) {
    return res.status(400).json({ error: "Invalid message or session_id." });
  }
  try {
    const previous = sessions.get(sessionId);
    const response = await client.responses.create({
      model,
      instructions: [
        "You are JARVIS, a helpful Croatian-language Android assistant.",
        "Reply naturally in the user's language, normally Croatian.",
        "The user may be 13–17: keep all content age-appropriate and safe.",
        "Never claim to have performed an action unless the app confirms it.",
        "For purchases, payments, or sending messages, require the user's explicit confirmation in the relevant app.",
        "Do not ask for passwords, payment card numbers, API keys, or other secrets."
      ].join(" "),
      input: message,
      ...(previous ? { previous_response_id: previous } : {})
    });
    sessions.set(sessionId, response.id);
    return res.json({ reply: response.output_text || "Nisam dobio tekstualni odgovor." });
  } catch (error) {
    console.error("OpenAI request failed:", error?.message || "unknown error");
    return res.status(502).json({ error: "AI request failed." });
  }
});

const port = Number(process.env.PORT || 3000);
app.listen(port, "0.0.0.0", () => console.log(`JARVIS gateway listening on ${port}`));
