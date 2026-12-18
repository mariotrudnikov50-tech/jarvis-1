# JARVIS Gemini Agent Gateway

Private HTTPS backend used by the JARVIS Android app. The Gemini API key is read only from the server environment and must never be committed to GitHub or placed in the APK.

## Environment variables

- `GEMINI_API_KEY` — required; configure privately in the hosting provider's environment settings.
- `GEMINI_MODEL` — optional; defaults to `gemini-2.5-flash`.
- `PORT` — optional; supplied by most hosting providers.

## API

- `GET /health` — health check.
- `POST /chat` with JSON `{"session_id":"device-session-id","message":"Jarvis, otvori Google Maps" }`
- Text response: `{"reply":"...","action":null}`
- Action response: `{"reply":"...","action":{"name":"open_app","args":{"app":"Google Maps"}}}`

The model can request only these allowlisted Android actions: open a supported app, go home, go back, scroll up/down, adjust volume, and open Wi-Fi/Bluetooth settings. The Android app validates the action again before execution. Purchases, payments, orders, sending messages, account changes, and deletion are not exposed as agent tools; the user must complete consequential actions themselves.

Conversation history is held in server memory for the lifetime of the process. Restarting the server clears active sessions. Use HTTPS in production. Before public deployment, add authentication, request limits, persistent storage if needed, and a privacy notice.

## Run locally

```sh
npm install
GEMINI_API_KEY=your_key npm start
```

Never commit real credentials. An adult account holder should review and authorize any paid API use and hosting charges.
