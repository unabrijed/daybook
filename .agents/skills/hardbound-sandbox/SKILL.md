---
name: hardbound-sandbox
description: Work on Hardbound’s fictional browser dashboard, Python WSGI service, provider sandbox integrations, Android callback handoff or demo privacy pages.
---

# Hardbound sandbox

Run from the repository root with Python 3.11 or later. The [service guide](../../../README.md) covers setup and provider configuration. The browser preview works without credentials.

## Trace the change

- `api/index.py` exposes the WSGI app in `starling_site/site_app.py`. The latter renders `index.html` and computes script hashes for the content security policy. Check `preview.js` for dashboard interactions and `return.js` for callback handoff. Preserve the no-store and noindex response headers.
- `starling_gateway.py` handles Starling and TrueLayer. `plaid_demo.py` handles Plaid Sandbox. Use mocked provider responses and synthetic fixtures for local checks. Keep the dashboard usable when provider settings are absent.
- For callback changes, trace the contract through Android's `Pending.kt`, the demo manifest and `starling_site/assetlinks.json`. Match the Android sandbox host with the service host and registered redirects. Starling uses `/callback` and TrueLayer uses `/truelayer/callback`.
- Preserve the five-minute pending request, state and PKCE checks, explicit completion after unlock, and cancellation on denial. Keep tickets and verifiers out of browser URLs. Avoid logging callback URLs or including their values in returned HTML.

## Verify locally

Use the project virtual environment. If it is missing, follow [local development](../../../README.md#local-development).

```sh
.venv/bin/python -m unittest discover
.venv/bin/python -c 'from wsgiref.simple_server import make_server; from api.index import app; make_server("127.0.0.1",8000,app).serve_forever()'
```

For UI changes, switch sample accounts, open the full history, and check the guide, privacy and terms at [localhost](http://127.0.0.1:8000/). For gateway changes, cover missing configuration, malformed requests, denials and successful mocked exchanges in the relevant `test_*.py` files. Use the in-process test client for callback cases because the local HTTP server logs request paths.
