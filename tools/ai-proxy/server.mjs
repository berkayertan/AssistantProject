// Local development proxy for AI Career Assistant.
//
// The Android app never holds an API key. In "proxy" mode it POSTs prompts here, and
// this server adds the credentials, calls the Claude API and returns the model's text.
// It is meant for local development; a production proxy should also authenticate
// users (e.g. Play Integrity / App Check), enforce per-user quotas and run over HTTPS.
//
//   cd tools/ai-proxy && npm install
//   export ANTHROPIC_API_KEY=...      # or `ant auth login`
//   npm start                         # listens on http://127.0.0.1:8787
//
// Contract (see core/network/.../AiProxyApi.kt):
//   POST /v1/auth/register {"install_id"}                              ->  {"token", "expires_at"}
//   POST /v1/ai/complete  {"task", "system", "prompt", "max_tokens"}  ->  {"content", "model"}
//        with "Authorization: Bearer <token>"
//   GET  /health                                                      ->  {"ok": true}
//
// Authentication: every app install registers once and gets a signed, expiring token.
// Quotas and rate limits apply per install, and an install can be revoked. Registration
// is where a production deployment should verify the device (e.g. a Play Integrity token
// sent as "integrity_token"); this development server only rate-limits it.

import crypto from "node:crypto";
import http from "node:http";
import Anthropic from "@anthropic-ai/sdk";

const HOST = process.env.HOST ?? "127.0.0.1";
const PORT = Number(process.env.PORT ?? 8787);
const MODEL = process.env.AI_MODEL ?? "claude-opus-5-5";
// Thinking is always on for this model; effort sets how deep it goes. Medium is plenty
// for structured reviews and keeps answers well inside the app's 60 s read timeout.
const EFFORT = process.env.AI_EFFORT ?? "medium";
// Room for thinking plus the JSON answer; the app's own max_tokens is only a hint.
const MAX_TOKENS = 16000;

// Signing key for install tokens. Set it so tokens survive restarts; otherwise a random key
// is used and apps simply register again after a restart.
const TOKEN_SECRET = process.env.PROXY_TOKEN_SECRET || crypto.randomBytes(32).toString("hex");
const TOKEN_TTL_DAYS = Number(process.env.TOKEN_TTL_DAYS ?? 30);
const REQUIRE_AUTH = process.env.REQUIRE_AUTH !== "false";
const DAILY_QUOTA = Number(process.env.DAILY_QUOTA_PER_INSTALL ?? 200);
const REGISTRATIONS_PER_HOUR = Number(process.env.REGISTRATIONS_PER_HOUR ?? 10);
const REVOKED = new Set((process.env.REVOKED_INSTALLS ?? "").split(",").map((s) => s.trim()).filter(Boolean));
const INSTALL_ID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const TASKS = new Set(["cv_review", "job_match", "interview_question", "interview_evaluation", "cover_letter"]);
const MAX_BODY_BYTES = 256 * 1024;
const RATE_LIMIT_PER_MINUTE = Number(process.env.RATE_LIMIT_PER_MINUTE ?? 20);

// Credentials come from the environment (ANTHROPIC_API_KEY or an `ant auth login`
// profile). The app retries too, so keep SDK retries low to avoid stacking them.
const client = new Anthropic({ maxRetries: 1, timeout: 55_000 });

/** Counts per key in fixed windows: requests per minute, registrations per hour, quota per day. */
const counters = new Map();

function overLimit(key, windowMs, limit) {
  const window = Math.floor(Date.now() / windowMs);
  const entry = counters.get(key);
  if (!entry || entry.window !== window) {
    counters.set(key, { window, count: 1 });
    return false;
  }
  entry.count += 1;
  return entry.count > limit;
}

// ---- Install tokens: base64url(JSON payload) + "." + base64url(HMAC-SHA256) -------------

const b64 = (buffer) => Buffer.from(buffer).toString("base64url");
const sign = (data) => crypto.createHmac("sha256", TOKEN_SECRET).update(data).digest();

function issueToken(installId) {
  const expiresAt = Date.now() + TOKEN_TTL_DAYS * 24 * 60 * 60 * 1000;
  const payload = b64(JSON.stringify({ sub: installId, exp: expiresAt }));
  return { token: `${payload}.${b64(sign(payload))}`, expires_at: new Date(expiresAt).toISOString() };
}

/** The install id of a valid, unexpired, unrevoked token, else null. */
function verifyToken(header) {
  const token = header?.startsWith("Bearer ") ? header.slice(7) : null;
  if (!token) return null;
  const [payload, signature] = token.split(".");
  if (!payload || !signature) return null;
  const expected = sign(payload);
  const actual = Buffer.from(signature, "base64url");
  if (actual.length !== expected.length || !crypto.timingSafeEqual(actual, expected)) return null;
  try {
    const { sub, exp } = JSON.parse(Buffer.from(payload, "base64url").toString("utf8"));
    if (typeof sub !== "string" || typeof exp !== "number" || exp < Date.now() || REVOKED.has(sub)) return null;
    return sub;
  } catch {
    return null;
  }
}

function send(res, status, body, headers = {}) {
  res.writeHead(status, { "Content-Type": "application/json", ...headers });
  res.end(JSON.stringify(body));
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on("data", (chunk) => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        reject(Object.assign(new Error("Request too large"), { status: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString("utf8")));
      } catch {
        reject(Object.assign(new Error("Body is not valid JSON"), { status: 400 }));
      }
    });
    req.on("error", reject);
  });
}

function validate(body) {
  if (!body || typeof body !== "object") return "Body must be a JSON object";
  if (!TASKS.has(body.task)) return `Unknown task; expected one of ${[...TASKS].join(", ")}`;
  if (typeof body.system !== "string" || body.system.length === 0) return "system must be a non-empty string";
  if (typeof body.prompt !== "string" || body.prompt.length === 0) return "prompt must be a non-empty string";
  return null;
}

async function complete(body) {
  const response = await client.beta.messages.create({
    model: MODEL,
    max_tokens: MAX_TOKENS,
    output_config: { effort: EFFORT },
    // If a safety classifier declines, the API retries on a suitable model itself.
    betas: ["server-side-fallback-2026-07-01"],
    fallbacks: "default",
    system: body.system,
    messages: [{ role: "user", content: body.prompt }],
  });

  if (response.stop_reason === "refusal") {
    return { status: 422, body: { error: "The model declined this request." } };
  }
  if (response.stop_reason === "max_tokens") {
    return { status: 502, body: { error: "The model's answer was cut off." } };
  }
  const content = response.content
    .filter((block) => block.type === "text")
    .map((block) => block.text)
    .join("");
  if (!content.trim()) return { status: 502, body: { error: "The model returned no text." } };
  return { status: 200, body: { content, model: response.model } };
}

/** Maps Claude API failures to the statuses the app understands. */
function failure(error) {
  if (error instanceof Anthropic.RateLimitError) {
    const retryAfter = error.headers?.get?.("retry-after");
    return { status: 429, body: { error: "Rate limited" }, headers: retryAfter ? { "Retry-After": retryAfter } : {} };
  }
  if (error instanceof Anthropic.BadRequestError) {
    return { status: 400, body: { error: "The AI service rejected the request." } };
  }
  if (error instanceof Anthropic.AuthenticationError || error instanceof Anthropic.PermissionDeniedError) {
    // A proxy configuration problem, not the app's fault: report it as unavailable.
    console.error("Claude API credentials were rejected. Check ANTHROPIC_API_KEY.");
    return { status: 502, body: { error: "AI proxy is misconfigured." } };
  }
  if (error instanceof Anthropic.APIConnectionTimeoutError) {
    return { status: 504, body: { error: "The AI service timed out." } };
  }
  if (error instanceof Anthropic.APIError) {
    // 5xx and 529 (overloaded): temporary, the app retries with backoff.
    return { status: 503, body: { error: "The AI service is unavailable." } };
  }
  return { status: 500, body: { error: "Unexpected proxy error." } };
}

async function register(req, res) {
  if (overLimit(`register:${req.socket.remoteAddress}`, 60 * 60_000, REGISTRATIONS_PER_HOUR)) {
    return send(res, 429, { error: "Too many registrations" }, { "Retry-After": "3600" });
  }
  let body;
  try {
    body = await readJson(req);
  } catch (error) {
    return send(res, error.status ?? 400, { error: error.message });
  }
  if (typeof body?.install_id !== "string" || !INSTALL_ID.test(body.install_id)) {
    return send(res, 400, { error: "install_id must be a UUID" });
  }
  if (REVOKED.has(body.install_id)) return send(res, 403, { error: "This install has been revoked." });
  // Production: verify body.integrity_token with the Play Integrity API here before issuing a token.
  console.log(`register ${body.install_id.slice(0, 8)}…`);
  return send(res, 200, issueToken(body.install_id));
}

const server = http.createServer(async (req, res) => {
  if (req.method === "GET" && req.url === "/health") return send(res, 200, { ok: true, model: MODEL, auth: REQUIRE_AUTH });
  if (req.method === "POST" && req.url === "/v1/auth/register") return register(req, res);
  if (req.method !== "POST" || req.url !== "/v1/ai/complete") return send(res, 404, { error: "Not found" });

  const installId = verifyToken(req.headers.authorization);
  if (REQUIRE_AUTH && !installId) {
    return send(res, 401, { error: "Missing, expired or revoked token" }, { "WWW-Authenticate": "Bearer" });
  }
  const client = installId ?? req.socket.remoteAddress ?? "unknown";
  if (overLimit(`minute:${client}`, 60_000, RATE_LIMIT_PER_MINUTE)) {
    return send(res, 429, { error: "Too many requests" }, { "Retry-After": "60" });
  }
  if (overLimit(`day:${client}`, 24 * 60 * 60_000, DAILY_QUOTA)) {
    return send(res, 429, { error: "Daily quota reached" }, { "Retry-After": "3600" });
  }

  const started = Date.now();
  let task = "?";
  try {
    const body = await readJson(req);
    const problem = validate(body);
    if (problem) return send(res, 400, { error: problem });
    task = body.task;
    const result = await complete(body);
    send(res, result.status, result.body);
    // Never log prompts or answers: they contain CV content.
    console.log(`${task} -> ${result.status} in ${Date.now() - started} ms`);
  } catch (error) {
    const result = error.status === 413 || error.status === 400
      ? { status: error.status, body: { error: error.message }, headers: {} }
      : failure(error);
    send(res, result.status, result.body, result.headers);
    console.log(`${task} -> ${result.status} in ${Date.now() - started} ms`);
  }
});

server.listen(PORT, HOST, () => {
  console.log(`AI proxy on http://${HOST}:${PORT} using ${MODEL} (effort ${EFFORT}), auth ${REQUIRE_AUTH ? "on" : "off"}`);
  if (!process.env.PROXY_TOKEN_SECRET) console.log("PROXY_TOKEN_SECRET is not set: tokens are valid until this server restarts.");
  console.log("The Android emulator reaches it at http://10.0.2.2:" + PORT + "/");
});
