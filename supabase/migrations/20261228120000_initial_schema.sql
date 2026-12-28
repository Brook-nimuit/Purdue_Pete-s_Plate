-- Purdue Pete's Plate initial Supabase schema.

create extension if not exists pgcrypto;

create table public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    weight_lbs numeric,
    height_in numeric,
    age integer check (age is null or age > 0),
    gender text,
    activity_factor numeric not null default 1.375
        check (activity_factor > 0),
    goal text not null default 'maintain'
        check (goal in ('cut', 'bulk', 'maintain')),
    calorie_adjustment numeric not null default 0,
    meals_per_day integer not null default 3
        check (meals_per_day between 1 and 10),
    meal_slots text[] not null default array[
        'breakfast',
        'lunch',
        'dinner'
    ]::text[],
    target_calories numeric check (
        target_calories is null or target_calories >= 0
    ),
    target_protein_g numeric check (
        target_protein_g is null or target_protein_g >= 0
    ),
    target_carbs_g numeric check (
        target_carbs_g is null or target_carbs_g >= 0
    ),
    target_fat_g numeric check (
        target_fat_g is null or target_fat_g >= 0
    ),
    target_source text not null default 'calculated'
        check (target_source in ('calculated', 'manual')),
    updated_at timestamptz not null default now()
);

create table public.menu_periods (
    id uuid primary key default gen_random_uuid(),
    location_id text not null,
    menu_date date not null,
    period_type text not null
        check (period_type in ('breakfast', 'lunch', 'dinner')),
    status text not null
        check (status in ('open', 'closed')),
    source_period_id text,
    fetched_at timestamptz not null default now(),
    expires_at timestamptz,
    constraint menu_periods_period_identity unique (
        location_id,
        menu_date,
        period_type
    ),
    constraint menu_periods_status_period check (
        (status = 'closed' and source_period_id is null)
        or (status = 'open' and source_period_id is not null)
    )
);

create table public.menu_items (
    id uuid primary key default gen_random_uuid(),
    menu_period_id uuid not null references public.menu_periods(id)
        on delete cascade,
    source_item_id text not null,
    name text not null,
    portion text,
    calories numeric not null default 0 check (calories >= 0),
    protein_g numeric not null default 0 check (protein_g >= 0),
    carbs_g numeric not null default 0 check (carbs_g >= 0),
    fat_g numeric not null default 0 check (fat_g >= 0),
    sort_order integer not null default 0,
    constraint menu_items_source_identity unique (
        menu_period_id,
        source_item_id
    )
);

create table public.meal_logs (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    log_date date not null,
    meal_type text not null
        check (meal_type in ('breakfast', 'lunch', 'dinner')),
    logged_at timestamptz not null default now(),
    source text not null default 'app'
        check (source in ('app', 'widget', 'import')),
    created_at timestamptz not null default now()
);

create table public.meal_log_items (
    id uuid primary key default gen_random_uuid(),
    meal_log_id uuid not null references public.meal_logs(id)
        on delete cascade,
    menu_item_id uuid references public.menu_items(id)
        on delete set null,
    source_item_id text not null,
    name text not null,
    portion text,
    servings numeric not null default 1 check (servings > 0),
    calories numeric not null default 0 check (calories >= 0),
    protein_g numeric not null default 0 check (protein_g >= 0),
    carbs_g numeric not null default 0 check (carbs_g >= 0),
    fat_g numeric not null default 0 check (fat_g >= 0)
);

create table public.daily_summaries (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    summary_date date not null,
    goal text not null
        check (goal in ('cut', 'bulk', 'maintain')),
    target_calories numeric not null check (target_calories >= 0),
    target_protein_g numeric not null check (target_protein_g >= 0),
    target_carbs_g numeric not null check (target_carbs_g >= 0),
    target_fat_g numeric not null check (target_fat_g >= 0),
    logged_calories numeric not null check (logged_calories >= 0),
    logged_protein_g numeric not null check (logged_protein_g >= 0),
    logged_carbs_g numeric not null check (logged_carbs_g >= 0),
    logged_fat_g numeric not null check (logged_fat_g >= 0),
    meals_logged integer not null default 0 check (meals_logged >= 0),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint daily_summaries_user_date unique (user_id, summary_date)
);

create or replace function public.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

create trigger profiles_set_updated_at
before update on public.profiles
for each row execute function public.set_updated_at();

create trigger daily_summaries_set_updated_at
before update on public.daily_summaries
for each row execute function public.set_updated_at();

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (id)
    values (new.id)
    on conflict (id) do nothing;
    return new;
end;
$$;

create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

create or replace function public.cleanup_old_menu_periods(
    cutoff_date date
)
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
    deleted_count integer;
begin
    delete from public.menu_periods
    where menu_date < cutoff_date;

    get diagnostics deleted_count = row_count;
    return deleted_count;
end;
$$;

revoke all on function public.cleanup_old_menu_periods(date)
from public, anon, authenticated;
grant execute on function public.cleanup_old_menu_periods(date)
to service_role;

alter table public.profiles enable row level security;
alter table public.menu_periods enable row level security;
alter table public.menu_items enable row level security;
alter table public.meal_logs enable row level security;
alter table public.meal_log_items enable row level security;
alter table public.daily_summaries enable row level security;

create policy "profiles select own"
on public.profiles for select to authenticated
using (auth.uid() = id);

create policy "profiles insert own"
on public.profiles for insert to authenticated
with check (auth.uid() = id);

create policy "profiles update own"
on public.profiles for update to authenticated
using (auth.uid() = id)
with check (auth.uid() = id);

create policy "meal logs select own"
on public.meal_logs for select to authenticated
using (auth.uid() = user_id);

create policy "meal logs insert own"
on public.meal_logs for insert to authenticated
with check (auth.uid() = user_id);

create policy "meal logs update own"
on public.meal_logs for update to authenticated
using (auth.uid() = user_id)
with check (auth.uid() = user_id);

create policy "meal logs delete own"
on public.meal_logs for delete to authenticated
using (auth.uid() = user_id);

create policy "meal log items select own"
on public.meal_log_items for select to authenticated
using (
    exists (
        select 1
        from public.meal_logs
        where meal_logs.id = meal_log_items.meal_log_id
          and meal_logs.user_id = auth.uid()
    )
);

create policy "meal log items insert own"
on public.meal_log_items for insert to authenticated
with check (
    exists (
        select 1
        from public.meal_logs
        where meal_logs.id = meal_log_items.meal_log_id
          and meal_logs.user_id = auth.uid()
    )
);

create policy "meal log items update own"
on public.meal_log_items for update to authenticated
using (
    exists (
        select 1
        from public.meal_logs
        where meal_logs.id = meal_log_items.meal_log_id
          and meal_logs.user_id = auth.uid()
    )
)
with check (
    exists (
        select 1
        from public.meal_logs
        where meal_logs.id = meal_log_items.meal_log_id
          and meal_logs.user_id = auth.uid()
    )
);

create policy "meal log items delete own"
on public.meal_log_items for delete to authenticated
using (
    exists (
        select 1
        from public.meal_logs
        where meal_logs.id = meal_log_items.meal_log_id
          and meal_logs.user_id = auth.uid()
    )
);

create policy "daily summaries select own"
on public.daily_summaries for select to authenticated
using (auth.uid() = user_id);

create policy "daily summaries insert own"
on public.daily_summaries for insert to authenticated
with check (auth.uid() = user_id);

create policy "daily summaries update own"
on public.daily_summaries for update to authenticated
using (auth.uid() = user_id)
with check (auth.uid() = user_id);

create policy "daily summaries delete own"
on public.daily_summaries for delete to authenticated
using (auth.uid() = user_id);

create policy "menu periods public read"
on public.menu_periods for select to anon, authenticated
using (true);

create policy "menu items public read"
on public.menu_items for select to anon, authenticated
using (true);

grant select on public.menu_periods to anon, authenticated;
grant select on public.menu_items to anon, authenticated;
grant select, insert, update, delete on public.menu_periods to service_role;
grant select, insert, update, delete on public.menu_items to service_role;

grant select, insert, update on public.profiles to authenticated;
grant select, insert, update, delete on public.meal_logs to authenticated;
grant select, insert, update, delete on public.meal_log_items to authenticated;
grant select, insert, update, delete on public.daily_summaries to authenticated;
