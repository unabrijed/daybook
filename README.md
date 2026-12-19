# DayBook

DayBook is an Android balance journal. This repository contains the [Android pilot](android/README.md), its interactive browser preview and the sandbox service. The preview uses fictional balances. The phone keeps its own encrypted log.

[Open the interactive preview](https://daybook-lake-zeta.vercel.app/) · [Check the deployed revision](https://daybook-lake-zeta.vercel.app/health)

## Deployment

Vercel watches this repository. Pushing to `main` triggers a production deployment. Compare the first 12 characters of the Git commit with `revision` at `/health`. The Vercel GitHub check reports deployment status. Only files under `public/` are static assets. The Python function in `api/index.py` serves the preview and API.

## Local development

Use Python 3.11 or newer. The shared state test uses an isolated local socket when redis-server is installed.

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt
python -m unittest discover
python -c 'from wsgiref.simple_server import make_server; from api.index import app; make_server("127.0.0.1",8000,app).serve_forever()'
```

Open http://127.0.0.1:8000 to explore the fictional sample history. Use the local development server only for previewing synthetic data. It can log request URLs.

## What leaves the phone

The profile, manual bank details and balance history stay on the phone. The Android pilot can run a manual log or the offline demo without a backend.

* **Starling and TrueLayer** use the Python gateway to exchange authorization codes and refresh tokens. The phone fetches balances from the provider. The gateway uses Redis to match the browser callback with the phone across server instances. For each attempt it stores a random state identifier, a challenge and, after the callback, a sensitive one-time authorization code or a denial marker. The gateway removes the record when claimed and sets a five-minute expiry at the start. It does not write bank profiles, access tokens, refresh tokens or balances to Redis.
* **Plaid Sandbox** sends simulated balances through the gateway. The phone stores an encrypted connection handle. This flow does not use Redis.
* **SimpleFIN and bunq** communicate directly with the Android app.

The five-minute expiry applies to the application record. Review hosting logs and provider retention separately, especially for callback URLs containing codes. These test flows do not certify account ownership or a real balance.

The optional TypeScript client in `lib/redis.ts` is separate from the Python gateway. No route currently imports it. Its REST credentials are unnecessary for the Python service or Android app.

## Sandbox configuration

The dashboard works without credentials. Use Vercel's environment settings for sandbox credentials and redeploy after changing them. Keep provider settings out of preview deployments and the Git history.

| Provider | Variables | Redirect path |
| --- | --- | --- |
| Plaid | `PLAID_API_ID`, `PLAID_API_SECRET` or `PLAID_CLIENT_ID`, `PLAID_SANDBOX_SECRET` | Simulator, no browser redirect |
| TrueLayer Data v1 | `TRUELAYER_CLIENT_ID`, `TRUELAYER_CLIENT_SECRET`, `REDIS_URL` | `/truelayer/callback` |
| Starling | `STARLING_CLIENT_ID`, `STARLING_CLIENT_SECRET`, `REDIS_URL` | `/callback` |

For local Plaid tests, put one complete pair of sandbox credentials in `.env` at the repository root and restart the server. Exported Plaid settings take precedence over the file. The original `PLAID_CLIENT_ID` pair wins if both pairs are complete. Vercel uses its own environment settings.

Register redirect paths on the HTTPS production domain. The gateway reads `VERCEL_PROJECT_PRODUCTION_URL` or an explicit `DAYBOOK_HOST` hostname. Browser flows require a TLS Redis URL beginning with `rediss://` so separate function instances can share one-time approval state for up to five minutes. The health flags describe configuration only.

Use fictional accounts only. The Plaid simulator relays synthetic balances. In-memory usage limits are per function instance. Restrict sandbox access and configure deployment-wide limits before expanding testing. This repository does not include Android builds, private keys or personal account data.
