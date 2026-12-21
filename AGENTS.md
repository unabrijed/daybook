# Hardbound

Hardbound is an offline Android balance journal. **Built for blackouts.** A user can read the amount and date they saved when their bank app is down. A saved entry cannot establish a live balance or prove ownership.

## Where to work

Paths below start at the root of `unabrijed/hardbound`. Follow the relevant project skill for the change.

| Task | Entry points | Skill |
| --- | --- | --- |
| Android app, local journal, APKs | `android/connect/`, [Android guide](android/README.md) | [hardbound-android](.agents/skills/hardbound-android/SKILL.md) |
| Public site, search and answer metadata | `landing/src/`, `landing/build.mjs`, [site guide](landing/README.md) | [hardbound-landing](.agents/skills/hardbound-landing/SKILL.md) |
| Browser demo, provider sandbox, App Links | `api/index.py`, `starling_site/`, [service guide](README.md) | [hardbound-sandbox](.agents/skills/hardbound-sandbox/SKILL.md) |
| Identity, copy, icons, store listing | `landing/src/brand/`, `android/fastlane/` | [hardbound-brand](.agents/skills/hardbound-brand/SKILL.md) |

## Product boundaries

- Keep the offline app and Hardbound Demo separate. Only Demo has network access and provider callbacks. Preserve package IDs, signing identities, stored keys and existing callback hosts through branding changes.
- Each manual log keeps the latest 30 recorded UTC days. A second entry on the same day replaces the first. Gaps stay blank.
- The public landing project builds from `landing/`. The repository root serves the separate demo and API. Keep sandbox credentials, callback routes and private journals off the public site.
- Use fictional balances and synthetic credentials in fixtures, previews and screenshots. Keep tokens, callback query strings, personal data, signing keys and environment files out of logs, commits and shared artifacts.

## Verification and release

Run the checks in the affected skills. For cross-project changes, test the handoff as well as each side. Report what ran and distinguish local builds from anything published.

Vercel watches `main` for production deployments. A push there can put changes live. Keep publication within the user's requested scope. The Android pilot uses a local debug signing identity even for release builds.
