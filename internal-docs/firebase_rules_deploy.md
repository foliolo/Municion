# Firebase RTDB Rules — Deploy Guide

The new rules live in `database.rules.json`, deployed via Firebase CLI.

**Status (2026-12-09):** the phase-1 rules in `database.rules.json` are deployed to production (with the 4.1.0
release). `deleted` also accepts `0`/`1` because the 4.x iOS app writes it as a number (#76); require a
boolean again once that is fixed and the data is normalised. Verify a deploy by reading `.settings/rules.json`
back and comparing it with the file.

## Pre-flight check

```bash
# Show currently-deployed rules (you will need write access to the project).
firebase database:get "/.settings/rules.json" --project municion-95caa
```

## Validate locally

```bash
firebase deploy --only database --dry-run --project municion-95caa
```

## Deploy

```bash
firebase deploy --only database --project municion-95caa
```

Apply only after the v3.3.0 client is rolled out to the majority of users.
The rules in this repo are intentionally **phase-1** — they enforce per-user
isolation and the most dangerous field constraints (cupo > 0, unidades > 0,
deleted must be boolean) without breaking legacy v3.2.x writers.

## Phase 2 (future) — tighten after adoption

Once telemetry shows >95% of writes are on v3.3.0+, replace each `"$key"`
with `"$syncId": { ".validate": "$syncId.length >= 16", ... }` and require
the payload `syncId` to equal the key (instead of allowing null). See
`internal-docs/SYNC_REDESIGN.md` §4.7 for the target shape.

## Emergency rollback

The pre-v3.3 production rules (snapshot 2026-05-13) are saved in
`internal-docs/firebase_rules_rollback.json`. To roll back:

```bash
# 1. Backup the currently-deployed rules first (in case you need to
#    re-apply them later).
firebase database:get "/.settings/rules" --project municion-95caa \
    > /tmp/rules_before_rollback.json

# 2. Apply the rollback. Easiest path: temporarily replace the active
#    rules file the firebase CLI deploys.
cp database.rules.json database.rules.json.bak
cp internal-docs/firebase_rules_rollback.json database.rules.json
firebase deploy --only database --project municion-95caa

# 3. Restore the working tree (the rollback rules are in Firebase now,
#    the v3.3 rules are back in your working tree).
mv database.rules.json.bak database.rules.json
```

⚠️ The rollback rules have a known privacy weakness — `users/.read: true`
exposes every user's tree to any authenticated user. Use them only as a
short-lived recovery; re-deploy `database.rules.json` (phase-1) as soon
as the cause of the rollback is understood.

## Feedback rules and mail function (sugerencias-y-valoracion, ADR 0005)

The rules scope user writes to `users/$uid/db` (plus the 3.x flag `settings/ads_removed`), add create-only
`users/$uid/feedback` and the throttle stamps under `feedbackMeta`. The function `mailFeedback` (2nd gen,
`us-central1`, Node 24) mails each new message to admin@apptolast.com. Order matters: the app must not ship
before the rules and the function, or its messages are neither validated nor mailed.

1. **Back up the deployed rules** (keep the file outside the repo):
   ```bash
   firebase database:get "/.settings/rules" --project municion-95caa > ~/municion-rules-$(date +%Y%m%d).json
   ```
2. **Secrets** (Google Workspace account and an app password; the account needs 2-step verification):
   ```bash
   firebase functions:secrets:set SMTP_USER --project municion-95caa
   firebase functions:secrets:set SMTP_PASSWORD --project municion-95caa
   ```
3. **Rules**, then read them back and compare with `database.rules.json`:
   ```bash
   firebase deploy --only database --project municion-95caa
   firebase database:get "/.settings/rules.json" --project municion-95caa
   ```
4. **Function** (Cloud Functions needs the Blaze plan; `predeploy` builds `functions/`):
   ```bash
   firebase deploy --only functions --project municion-95caa
   ```
5. **Smoke test** with a test account from a build of this branch: send one message, check the mail arrives
   with the right `Reply-To`, and read the logs: `firebase functions:log --only mailFeedback --project municion-95caa`.
6. **Publish the app** (Android and iOS) only after steps 3–5.
7. **Apple private relay**: Apple Developer → Certificates, Identifiers & Profiles → Services → Sign in with Apple
   for Email Communication: register `admin@apptolast.com` (or the domain), or replies to "Hide My Email" users bounce.
8. **Store privacy labels**: App Store Connect (App Privacy) and Play Console (Data safety) gain the support message
   (user content, linked to the account, app functionality, not used for tracking) and the diagnostic data sent with
   it when the box is ticked (app version, OS version, device model).

Rollback: delete the function (`firebase functions:delete mailFeedback --project municion-95caa`) and/or re-deploy
the backup from step 1 with the steps of "Emergency rollback". The old rules grant the whole `users/$uid`, so the
app keeps working and its feedback writes are stored without validation; without the function nothing is mailed.
