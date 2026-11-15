# Supabase setup — step by step

Time needed: **about 10 minutes.**
Cost: **$0.**

You will end up with two values: a **Project URL** and an **anon key**.
Those two values turn the app from "offline only" into "works between phones".

---

## Why this step is required

The app is a client. It has no server of its own. Supabase *is* that server:
accounts, messages and locations are stored there, so two phones can see the
same data.

Until you finish this, the app runs in **offline mode**: everything is saved on
the phone only (the login screen says so).

---

## Step 1 — Create the account and project

1. Open <https://supabase.com> in a browser.
2. Click **Start your project** → sign in with GitHub (easiest) or email.
3. Click **New project**.
   * **Organization**: whatever the default is.
   * **Project name**: `tracker` (anything).
   * **Database password**: click **Generate a password** and save it somewhere.
     You will not need it for this app, but you cannot recover it later.
   * **Region**: pick the closest one to you (e.g. `Southeast Asia (Singapore)`
     if you are in Bangladesh).
   * **Plan**: Free.
4. Click **Create new project** and wait ~2 minutes while it provisions.

---

## Step 2 — Create the tables

1. In the left sidebar click **SQL Editor**.
2. Click **+ New query**.
3. Open the file `supabase/schema.sql` from this repository, select **all** of it,
   and paste it into the editor.
4. Click **Run** (or press Ctrl/Cmd + Enter).
5. You should see **Success. No rows returned.** That is correct.

This created three tables — `profiles`, `locations`, `messages` — plus the
security policies that let signed-in users message each other.

**To verify:** left sidebar → **Table Editor**. You should see the three tables
listed, each empty.

---

## Step 3 — Turn off e-mail confirmation (for testing)

Without this, a new account must click a link in an e-mail before it can sign in.

1. Left sidebar → **Authentication** → **Sign In / Providers** (older UI:
   **Providers**) → **Email**.
2. Turn **Confirm email** **off**.
3. Save.

---

## Step 4 — Copy the two values

> **The page moved.** Older guides say *Project Settings → API*; that page no
> longer exists in projects created recently. It is now
> **Settings → API Keys**.

1. Left sidebar → **Settings** (gear icon) → **API Keys**.
2. Copy these two things:

   * **Project URL** — looks like `https://abcdefghijkl.supabase.co`
     (not the `supabase.com/dashboard/...` address from your browser bar)
   * **Publishable key** — starts with `sb_publishable_...`
     On an older project this row is labelled **anon public** and starts with `eyJ...`

   Shortcut: the **Connect** button at the top of the project page shows both.

3. **Do not copy** the other rows:

   | Row | Verdict |
   |---|---|
   | Project URL | ✅ use it |
   | Publishable key / anon public (`sb_publishable_…` or `eyJ…`) | ✅ use it |
   | Secret key / service_role (`sb_secret_…`) | ❌ never — bypasses every security policy |
   | JWT secret | ❌ never — lets anyone forge a login |

   Supabase is retiring the legacy `eyJ…` keys in late 2026, so prefer the
   `sb_publishable_…` value if both are shown. Both work in this app.

---

## Step 5 — Give the keys to the build

Which method you use depends on how you get the APK.

### A. You install the APK built by GitHub Actions (normal case)

This is the important one, because the APK is built on GitHub, not on your
computer. `local.properties` on your machine would not be seen by CI.

1. Go to the repo on GitHub → **Settings** → **Secrets and variables** →
   **Actions**.
2. Click **New repository secret**:
   * Name: `SUPABASE_URL` → Value: your Project URL → **Add secret**
3. Click **New repository secret** again:
   * Name: `SUPABASE_ANON_KEY` → Value: your anon key → **Add secret**
4. Trigger a rebuild: any push, or **Actions** → **Android CI** →
   **Run workflow**.
5. When it finishes, install the new APK from **Releases** → `debug-latest`.

### B. You build on your own computer (Android Studio)

Create `local.properties` in the project root (it already exists if you have
opened the project locally) and add:

```properties
SUPABASE_URL=https://abcdefghijkl.supabase.co
SUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiIsInR5cCI6...
```

Then run the app from Android Studio. `local.properties` is git-ignored, so the
key never reaches GitHub.

---

## Step 6 — Check that it worked

1. Open the app. On the **login screen** the small text under the card should
   now read:

   > **Cloud mode: messages and locations sync between phones**

   If it still says *Offline mode*, the keys did not reach the build — recheck
   the secret names (they are case-sensitive) and that the workflow finished
   after you added them.

2. Tap **Create Account** and register (for example `admin@test.com`, tick
   *Admin*).
3. Install the app on a **second phone**, register a different account
   (e.g. `worker@test.com`, tick *Employee*).
4. On the employee phone: **Messages** → **New message** → the admin account
   should be in the list. Send a message.
5. On the admin phone: open **Messages** — the message arrives within ~4 seconds
   (the chat screen polls).
6. On the employee phone: turn **Track in the background** on, allow location.
   On the admin phone the admin panel refreshes every ~5 seconds and shows the
   employee's position.

If all six work, you have a working cross-device tracking + messaging app.

---

## Troubleshooting

| What you see | Cause | Fix |
|---|---|---|
| Login screen says *Offline mode* | keys not in the build | recheck the two secret **names**, rebuild |
| `Server error 404` / "table missing" | `schema.sql` was not run | Step 2 again in SQL Editor |
| `Not allowed (check the Supabase table policies)` | RLS policies missing, or you used the wrong key | re-run `schema.sql`; use the **anon** key |
| Sign-up fails with "email confirmation required" | Step 3 skipped | turn **Confirm email** off |
| `No connection: ...` | phone offline, or wrong Project URL | check the URL has no trailing slash |
| Works on WiFi but not mobile data | unrelated to Supabase usually | test with WiFi first |

---

## About the free tier

* **$0**, no credit card, no time limit.
* 500 MB database — years of use for this app (a message is ~200 bytes and a
  location row **overwrites** rather than grows).
* 50,000 monthly active users.
* **Catch:** a free project is **paused after 7 days with no activity**. Data is
  not lost; resume it from the dashboard. If you demo the app, open the
  dashboard first and check it is not paused.
* No automatic backups on the free tier — export anything you care about.
