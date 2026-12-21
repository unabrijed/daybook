# Hardbound landing page

This static site introduces the private Android pilot. The sample chart runs in the browser using fictional balances. The public site has no provider credentials and makes no calls to the demo API.

## Local development

Use Node.js 18 or later. Run these commands from this directory. There are no package dependencies.

```sh
node --test build.test.mjs
node build.mjs
python3 -m http.server 4173 --bind 127.0.0.1 --directory dist
```

Open http://127.0.0.1:4173/. To use a local [sandbox](../README.md#local-development), rebuild with `DEMO_ORIGIN=http://127.0.0.1:8000 node build.mjs`.

## Separate deployments

Use two Vercel projects for the same repository. The existing repository root serves the Python test site and the bank callbacks. Its routes carry noindex headers. The public project uses `landing` as its root and publishes only `dist`. Its build command is `node build.mjs`.

| Setting | Use |
| --- | --- |
| `SITE_ORIGIN` | Public HTTPS origin without a path. Defaults to the landing project’s `VERCEL_PROJECT_PRODUCTION_URL` on Vercel. Set this explicitly after connecting a custom domain. |
| `DEMO_ORIGIN` | Separate test website. Defaults to https://daybook-lake-zeta.vercel.app. |
| `VERCEL_ENV` | Vercel sets this automatically. Local and preview builds discourage indexing. |

Only the public origin goes into canonical links, social previews, schema and the sitemap. Once the public hostname is connected, rebuild, check the actual robots.txt and sitemap.xml on that host, and submit the sitemap in the verified search console property. Domain registration, search submission and publication are separate from the local build.

Keep the Android app IDs, gateway environment keys, signing identities and callback hosts stable across the brand change. If the test site itself changes hosts, follow the [sandbox configuration](../README.md#sandbox-configuration) and [Android App Links](../android/README.md#app-links) setup.

## Content and identity

Edit `questions.mjs` to change the visible FAQ, JSON-LD answers and plain text summary together. Keep the distinction between a manual entry and a live balance explicit. The Android app is a private pilot. There is no public store offer or rating to publish.

The master vector icon is `src/mark.svg`. The [identity sheet](src/brand/identity.png) shows its use on light and dark backgrounds. The [social image](src/brand/social.png) is 1200 × 630. The wordmark uses outlined Inter Bold lettering. The Android adaptive icon uses the same open-book H with extra room for launcher masks. Only web assets on the build list are published.
