# Supabase setup

This folder contains the initial Supabase project configuration and database
migration for Purdue Pete's Plate.

## Before connecting

1. Install the Supabase CLI.
2. Run `supabase login`.
3. Link this repository to the new project:

   ```powershell
   supabase link --project-ref <your-project-ref>
   ```

4. Push the initial migration:

   ```powershell
   supabase db push --remote
   ```

5. Confirm the tables and policies in the Supabase dashboard.

The scheduled workflow runs hourly and lets the scraper select the active
Purdue-time meal period. GitHub Actions itself does not need separate DST
cron entries.

## Environment variables

Copy `supabase/.env.example` to `supabase/.env` and fill in the project values.
The server scraper also accepts `supabase/.gitignore/.env`, which is where the
Supabase CLI may place a local ignored environment file.

- `SUPABASE_URL` is the project URL.
- `SUPABASE_PUBLISHABLE_KEY` is safe for the Android app and other client
  apps.
- `SUPABASE_SECRET_KEY` is server-only and must never be bundled into the
  Android app.

The root `.gitignore` excludes `.env` files while allowing `.env.example`.

## What the migration creates

- `profiles`
- `menu_periods`
- `menu_items`
- `meal_logs`
- `meal_log_items`
- `daily_summaries`
- Row Level Security policies
- A profile creation trigger for new Auth users
- A service-role-only old-menu cleanup function

## Connection rules

- Android uses Auth plus the publishable key.
- The server scraper uses the secret key.
- Menu tables are publicly readable.
- User-owned tables are restricted by `auth.uid()`.
- Every upload uses a client-generated UUID for idempotency.

The initial migration is intentionally schema-only. It does not connect the
Python terminal app or Android app to Supabase yet.

The server scraper can now write shared menu data with
`fetch_menu(..., write_to_supabase=True)`. This is opt-in so normal terminal
testing remains local-only.

Client apps can read the shared menu through `menu_reader.read_shared_menu`.
It uses only `SUPABASE_PUBLISHABLE_KEY`; the server secret key is never loaded.

## Shared menu architecture

The menu should be scraped once per active period, not once per user.

1. A server-side scheduler checks the Purdue date and time.
2. The scraper discovers the active period ID.
3. The scraper upserts one shared `menu_periods` row.
4. The scraper replaces that period's `menu_items` rows.
5. Every client reads the same cached menu from Supabase.

The server scraper uses the secret key because it writes shared menu tables.
The Android app uses the publishable key and reads menu tables through RLS.
