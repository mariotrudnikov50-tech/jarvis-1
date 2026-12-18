# JARVIS AI Gateway

Small private HTTPS backend for the Android app. The OpenAI API key is read only from the server environment and must never be committed to GitHub or placed in the APK.

## Required environment variables

- `OPENAI_API_KEY` — set privately in the hosting provider's secret/environment settings.
- `OPENAI_MODEL` — optional; defaults to `gpt-4.1-mini`.
- `PORT` — optional; supplied by most hosting providers.

## API

- `GET /health`
- `POST /chat` with JSON `{"session_id":"device-session-id","message":"Bok JARVIS" }`
- Response: `{"reply":"Bok! Kako mogu pomoći?"}`

Conversation continuity is held in server memory for the lifetime of the process. Restarting the server clears active sessions. Use HTTPS in production. Add authentication, request limits, persistent storage, and a privacy notice before making this public.

## Run locally

```sh
npm install
OPENAI_API_KEY=your_key npm start
```

Do not commit real credentials. An adult account holder must review and authorize any paid API use and hosting charges.
