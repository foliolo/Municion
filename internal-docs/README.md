# internal-docs

Project documentation that is **not** part of the public website.

`docs/` is the GitHub Pages source (`master` branch, `/docs` path → https://foliolo.github.io/Municion/).
Anything placed there is served as a public web page. It must contain only `index.md` and
`privacy_policy.md` — plus `docs/sdd/` and `docs/decisions/`, which sdd-flow hardcodes and
`docs/_config.yml` excludes from the Jekyll build.

Everything else — design notes, migration reports, ops runbooks, release paperwork — lives here.

## Contents

| File | What it is | Tracked |
|---|---|---|
| `SYNC_REDESIGN.md` | Design of the Room ↔ Firebase sync subsystem | yes |
| `MIGRATION_REPORT.md` | Living report of the KMP migration, phase by phase | yes |
| `firebase_rules_deploy.md` | Runbook for deploying the RTDB security rules | yes |
| `firebase_rules_rollback.json` | Previous rules, kept for emergency rollback | yes |
| `affected_users.txt` | Sync-audit output: production emails + Firebase UIDs | **no — gitignored (PII)** |
| `appstore/` | App Store submission working docs | **no — gitignored (demo credentials)** |

## Why two entries are gitignored

This repository is **public**. `affected_users.txt` holds personal data of real users, and
`appstore/app_review_information.md` holds the working credentials of the account App Review signs
in with — publishing either would be a problem, so both stay local. Back them up outside git if
you need them elsewhere.
