<picture>
  <source media="(prefers-color-scheme: dark)" srcset="landing/src/brand/hardbound-reverse.png">
  <img src="landing/src/brand/hardbound.png" alt="Hardbound" width="236">
</picture>

**Built for blackouts.** Save your bank balance by hand and read the last entry on your Android phone when your bank’s app is down.

This repository contains the [Android pilot](android/README.md), its interactive browser preview and the sandbox service. The preview uses fictional balances. The phone keeps its own encrypted log. The Android `prod` flavor is offline and uses its own storage. The gateway and automatic test connections apply only to `demo`.

[Open the interactive preview](https://daybook-lake-zeta.vercel.app/) · [Check the deployed revision](https://daybook-lake-zeta.vercel.app/health)

## Public website

The [Hardbound landing page](landing/README.md) is an independent static project. The repository root deploys the test service. Keep provider settings and callbacks on that service.

## Deployment

Vercel watches this repository. Pushing to `main` triggers a production deployment. Compare the first 12 characters of the Git commit with `revision` at `/health`. The Vercel GitHub check reports deployment status. Only files under `public/` are static assets. The Python function in `api/index.py` serves the preview and API.

## Local development

Use Python 3.11 or newer. The sandbox gateway runs without a database.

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

* **Starling and TrueLayer** return to the phone via HTTPS App Links. The phone holds the pending request in memory for five minutes. Hardbound’s gateway validates the request, exchanges the code and refreshes tokens. It saves no pending approvals or tokens. The phone fetches balances directly from the provider.
* **Plaid Sandbox** sends simulated balances through the gateway. The phone stores an encrypted connection handle.
* **SimpleFIN and bunq** communicate directly with the Android app.

If an HTTPS callback opens in the browser, the fallback page offers **Open Hardbound**. This request includes the provider’s code or denial and state in its URL. The page removes the query from the current history entry. Browser, hosting and provider logs have separate retention policies. Avoid recording request URLs or bodies. These test flows do not certify account ownership or a real balance.

Demo 0.9 offers optional Starling account matching and detail display. Enable `account-identifier:read` on the Starling sandbox app for this feature. The phone sends only a consent flag to request this extra scope, then queries Starling directly for identifiers. See [Android setup](android/README.md#app-links).

Use Android pilot 0.8 or newer to start a browser approval. Earlier releases can still refresh existing connections. No migration is needed for local records.

## Sandbox configuration

The dashboard works without credentials. Use Vercel's environment settings for sandbox credentials and redeploy after changing them. Keep provider settings out of preview deployments and the Git history.

| Provider | Variables | Redirect path |
| --- | --- | --- |
| Plaid | `PLAID_API_ID`, `PLAID_API_SECRET` or `PLAID_CLIENT_ID`, `PLAID_SANDBOX_SECRET` | Simulator, no browser redirect |
| TrueLayer Data v1 | `TRUELAYER_CLIENT_ID`, `TRUELAYER_CLIENT_SECRET` | `/truelayer/callback` |
| Starling | `STARLING_CLIENT_ID`, `STARLING_CLIENT_SECRET` | `/callback` |

For local Plaid tests, put one complete pair of sandbox credentials in `.env` at the repository root and restart the server. Exported Plaid settings take precedence over the file. The original `PLAID_CLIENT_ID` pair wins if both pairs are complete. Vercel uses its own environment settings.

Register both HTTPS redirects on the hostname compiled into Android. The gateway uses `DAYBOOK_HOST` or `VERCEL_PROJECT_PRODUCTION_URL`. Configure [Android App Links](android/README.md#app-links) for that host. The health flags describe configuration only.

### Stateless approval

The app creates a fresh PKCE verifier. The gateway accepts its S256 challenge at `/start` and returns an authorization URL, random state and an authenticated, expiring ticket bound to that state, challenge, client and redirect. The app keeps the ticket and verifier out of the browser. It checks the callback host, provider path and state before accepting a single response. After unlock, the user taps **Finish connecting**. The app consumes the request and sends the code, ticket, state and verifier in the HTTPS POST body. The gateway checks the ticket and verifier before contacting the provider. The provider must enforce single-use authorization codes. The gateway has no replay database. Both providers receive PKCE parameters. Confirm provider support and rejection of reused codes before any use beyond sandbox testing.

Use fictional accounts only. The Plaid simulator relays synthetic balances. In-memory usage limits are per function instance. Restrict sandbox access and configure deployment-wide limits before expanding testing. This repository does not include Android builds, private keys or personal account data.
