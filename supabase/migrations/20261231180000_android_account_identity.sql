alter table public.profiles
    add column if not exists last_name text,
    add column if not exists dob_iso date,
    add column if not exists onboarding_complete boolean not null default false;
