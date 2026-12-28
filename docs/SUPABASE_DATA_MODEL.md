# Supabase Data Model

This document defines the first Supabase schema for Purdue Pete's Plate.

## Storage decisions

### Store in Supabase

- User profile and macro targets
- Current-day menu cache shared by all users
- Current-day meal logs and item-level meal snapshots
- One permanent daily summary per user per day

### Do not store in Supabase

- Raw Tower Dining JSON
- Every nutrient returned by the menu API
- Historical menus
- The phone's local sync queue
- Supabase service-role keys or user passwords

The phone keeps only the active menu period, current-day meal logs, and a
persistent local sync queue.

The server scraper writes shared menu cache rows once per active period.
Clients read that shared menu; they do not run their own Tower Dining scrape.

## Entity relationship diagram

```mermaid
erDiagram
    AUTH_USERS ||--|| PROFILES : owns
    PROFILES ||--o{ MEAL_LOGS : logs
    MEAL_LOGS ||--|{ MEAL_LOG_ITEMS : contains
    PROFILES ||--o{ DAILY_SUMMARIES : has
    MENU_PERIODS ||--o{ MENU_ITEMS : contains
    MENU_ITEMS o|--o{ MEAL_LOG_ITEMS : optional_source

    AUTH_USERS {
        uuid id PK
    }

    PROFILES {
        uuid id PK
        numeric weight_lbs
        numeric height_in
        int age
        text gender
        numeric activity_factor
        text goal
        numeric calorie_adjustment
        int meals_per_day
        text[] meal_slots
        numeric target_calories
        numeric target_protein_g
        numeric target_carbs_g
        numeric target_fat_g
        text target_source
        timestamptz updated_at
    }

    MENU_PERIODS {
        uuid id PK
        text location_id
        date menu_date
        text period_type
        text status
        text source_period_id
        timestamptz fetched_at
        timestamptz expires_at
    }

    MENU_ITEMS {
        uuid id PK
        uuid menu_period_id FK
        text source_item_id
        text name
        text portion
        numeric calories
        numeric protein_g
        numeric carbs_g
        numeric fat_g
        int sort_order
    }

    MEAL_LOGS {
        uuid id PK
        uuid user_id FK
        date log_date
        text meal_type
        timestamptz logged_at
        text source
        timestamptz created_at
    }

    MEAL_LOG_ITEMS {
        uuid id PK
        uuid meal_log_id FK
        uuid menu_item_id FK
        text source_item_id
        text name
        text portion
        numeric servings
        numeric calories
        numeric protein_g
        numeric carbs_g
        numeric fat_g
    }

    DAILY_SUMMARIES {
        uuid id PK
        uuid user_id FK
        date summary_date
        text goal
        numeric target_calories
        numeric target_protein_g
        numeric target_carbs_g
        numeric target_fat_g
        numeric logged_calories
        numeric logged_protein_g
        numeric logged_carbs_g
        numeric logged_fat_g
        int meals_logged
        timestamptz created_at
    }
```

## Table responsibilities

### `profiles`

Persistent user preferences and targets.

- `target_source` is `calculated` or `manual`.
- `activity_factor` and `calorie_adjustment` support future onboarding edits.
- `meal_slots` stores the user's planned meal order, such as
  `["breakfast", "lunch", "dinner"]`.
- Profile edits update targets without deleting historical summaries.

### `menu_periods`

One row for each location, date, and period.

- `status` is `open` or `closed`.
- `source_period_id` is the real Tower Dining period ID.
- A closed date gets a closed-status row without menu items.
- Old rows are deleted by a server-side cleanup job.

### `menu_items`

Only the four macros needed by the app are stored:

- Calories
- Protein
- Carbs
- Fat

The raw menu payload and all other nutrients are discarded.

### `meal_logs`

One row per logged meal event.

- `id` is generated on the phone so retries are idempotent.
- `source` identifies whether the log came from the app or widget.
- Item-level rows are kept only for the current day.

### `meal_log_items`

One row per menu item and serving count in a logged meal.

- `menu_item_id` is optional because the shared menu item may be deleted.
- Name, portion, serving count, and macro snapshot columns preserve the exact
  logged meal even when the menu cache is removed.
- The menu item relationship is a source reference, not the source of truth.

### `daily_summaries`

One permanent row per user per date.

- Stores daily targets and logged macro totals.
- Stores the number of meals logged.
- Replaces item-level meal history after day rollover.

## Local-first sync flow

```mermaid
flowchart LR
    A[User logs meal] --> B[Write durable local Room row]
    B --> C[Recalculate remaining macros]
    B --> D[Attempt Supabase upsert]
    D -->|Success| E[Mark local row synced]
    D -->|Offline or failure| F[Keep pending_sync in local queue]
    F --> G[WorkManager retries]
    G --> D
```

The local sync queue is intentionally not a Supabase table. It lives in the phone
database so it survives app restarts and Android power-saving.

## Menu lifecycle

```mermaid
flowchart LR
    A[Server scraper checks Purdue date/time] --> B[Discover period ID]
    B --> C{Period published?}
    C -->|No| D[Upsert closed menu_period]
    C -->|Yes| E[Upsert open menu_period]
    E --> F[Replace menu_items for that period]
    F --> G[Delete older menu_period rows]
    D --> G
    G --> H[Phone caches only the active period]
    H --> I[Delete cached period at transition]
```

The scraper writes shared menu cache rows. The app reads only the active period
and removes the old period from its local cache.

## Day rollover lifecycle

```mermaid
flowchart LR
    A[Current day ends] --> B[Calculate daily summary]
    B --> C[Upload daily_summary]
    C --> D{Upload confirmed?}
    D -->|No| E[Keep item logs and retry]
    D -->|Yes| F[Delete current-day meal_log_items]
    F --> G[Delete current-day meal_logs]
    G --> H[Keep daily_summary]
```

Item-level logs are deleted only after the daily summary upload is confirmed.
This preserves the exact meal data until the summary is safely stored.

## Security and uniqueness

- Enable Row Level Security on every user-owned table.
- `profiles`, `meal_logs`, `meal_log_items`, and `daily_summaries` require
  `auth.uid() = user_id`.
- Menu tables are publicly readable and server-writable only.
- The app never receives the Supabase service-role key.
- `meal_logs.id` and `meal_log_items.id` are client-generated UUIDs.
- `daily_summaries` has a unique `(user_id, summary_date)` constraint.
- `menu_periods` has a unique `(location_id, menu_date, period_type)`
  constraint.
- `menu_items` has a unique `(menu_period_id, source_item_id)` constraint.
