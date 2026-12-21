---
name: hardbound-landing
description: Build or change Hardbound’s public landing page, interactive phone preview, SEO, FAQ answers, social metadata, or separate site deployment configuration.
---

# Hardbound landing page

Work in `landing/` with Node.js 18 or later. This static project has no package dependencies. See the [landing guide](../../../landing/README.md) for hosting settings.

## Choose the source

- Edit `src/index.html`, `src/style.css` and `src/preview.js` for the layout and interactive example. The chart uses fictional GBP amounts in pence. Keep the sample consistent with the browser demo when changing shared examples.
- Edit `questions.mjs` for visible answers, FAQ structured data and `llms.txt`. Keep existing question IDs stable for inbound links. Put the direct answer first and distinguish saved entries from current bank data.
- Update `build.mjs` for canonical URLs, JSON-LD, robots, sitemap and the list of published assets. Check `src/site.webmanifest` separately. Make changes in source because builds regenerate `dist/`.
- Use distinct landing and demo hosts. `SITE_ORIGIN` overrides the landing project's production hostname. `DEMO_ORIGIN` controls outbound demo links. Keep local and Vercel preview builds out of search. Avoid guessing a custom domain.

## Verify

```sh
node --test build.test.mjs
node build.mjs
python3 -m http.server 4173 --bind 127.0.0.1 --directory dist
```

To exercise a locally running sandbox, build with `DEMO_ORIGIN=http://127.0.0.1:8000 node build.mjs` before serving. Open [the local preview](http://127.0.0.1:4173/) at narrow phone and desktop widths. Check menu and pilot dialog keyboard behavior, balance visibility, chart ranges, direct FAQ links and the demo destination as relevant.

For metadata changes, check the generated HTML, manifest, social image, sitemap and plain text answers against the visible page. The build tests use temporary production and preview configurations without publishing anything.
