# AI proxy (local development)

The app never contains an AI provider key. In **proxy mode** it sends each prompt to
this small server, which adds the credentials, calls the Claude API and returns the
model's text. In the default **demo mode** the app uses a built-in simulated provider
and needs neither this server nor a key.

## Run it

```bash
cd tools/ai-proxy
npm install
export ANTHROPIC_API_KEY=sk-ant-...   # or sign in once with `ant auth login`
npm start                            # http://127.0.0.1:8787
```

Then build the app in proxy mode:

```bash
./gradlew installDebug -PcareerAssistant.aiMode=proxy
```

The emulator reaches the host as `10.0.2.2`, which is the default
`careerAssistant.aiProxyBaseUrl`. For a physical device, run the proxy with
`HOST=0.0.0.0` and pass `-PcareerAssistant.aiProxyBaseUrl=http://<your-ip>:8787/`.
Debug builds allow plain HTTP only to `10.0.2.2` and `localhost`; release builds
require HTTPS.

## Settings

| Variable | Default | |
|---|---|---|
| `AI_MODEL` | `claude-opus-5-5` | Claude model used for every task |
| `AI_EFFORT` | `medium` | `low` … `max`: reasoning depth versus latency and cost |
| `PORT` / `HOST` | `8787` / `127.0.0.1` | Where the server listens |
| `RATE_LIMIT_PER_MINUTE` | `20` | Per app install |
| `DAILY_QUOTA_PER_INSTALL` | `200` | AI requests per install per day |
| `PROXY_TOKEN_SECRET` | random | Key that signs install tokens; set it so tokens survive restarts |
| `TOKEN_TTL_DAYS` | `30` | How long an install token stays valid |
| `REVOKED_INSTALLS` | empty | Comma-separated install ids to block |
| `REQUIRE_AUTH` | `true` | `false` accepts requests without a token (local experiments only) |
| `REGISTRATIONS_PER_HOUR` | `10` | Per client address |

## What it does and doesn't do

- Accepts only the app's known tasks (`cv_review`, `job_match`, `interview_question`,
  `interview_evaluation`, `cover_letter`) and bodies up to 256 KB.
- Opts into server-side refusal fallbacks (`fallbacks: "default"`), so a request a safety
  classifier declines is retried on a suitable model by the API itself.
- Maps failures to statuses the app retries or explains: 429 with `Retry-After`,
  503 for overload/server errors, 504 for timeouts, 422 when the model declines.
- Logs only the task, status and duration, never prompts or answers (they contain CVs).
- **Authenticates installs.** Each app install registers once (`POST /v1/auth/register`
  with a random install id) and gets a signed token that expires. Every AI request must
  carry it; rate limits and the daily quota apply per install, and installs can be revoked.
  The app registers again on its own when a token expires or the server restarts.
- What it does **not** do: prove that the caller is the genuine app on a real device. In
  production, verify a Play Integrity (or Firebase App Check) token at registration (the
  spot is marked in `server.mjs`), keep `PROXY_TOKEN_SECRET` in a secret store and serve
  over HTTPS.
