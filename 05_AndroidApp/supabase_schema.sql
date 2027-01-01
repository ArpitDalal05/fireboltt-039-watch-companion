-- Supabase Backup Schema for WatchCompanion (FireBoltt 039)
-- Default primary storage is on-device Room DB; this schema is used for automatic online backup.

create table if not exists public.step_readings (
  session_id text primary key,
  device_address text not null,
  steps integer not null,
  distance_meters integer not null,
  calories_kcal integer not null,
  packet_count integer not null default 1,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.workout_logs (
  local_key text primary key,
  mode text not null,
  duration_seconds bigint not null,
  distance_meters integer not null,
  calories_kcal integer not null,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.heart_rate_readings (
  session_id text primary key,
  device_address text not null,
  bpm integer not null,
  sensor_contact_detected boolean,
  packet_count integer not null default 1,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.spo2_readings (
  session_id text primary key,
  device_address text not null,
  percent integer not null,
  packet_count integer not null default 1,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.blood_pressure_readings (
  session_id text primary key,
  device_address text not null,
  systolic_mm_hg integer not null,
  diastolic_mm_hg integer not null,
  packet_count integer not null default 1,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.battery_readings (
  local_key text primary key,
  device_address text not null,
  percent integer not null,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

-- Enable RLS (configure policies for your personal auth user or anon backup key as desired)
alter table public.step_readings enable row level security;
alter table public.workout_logs enable row level security;
alter table public.heart_rate_readings enable row level security;
alter table public.spo2_readings enable row level security;
alter table public.blood_pressure_readings enable row level security;
alter table public.battery_readings enable row level security;

create table if not exists public.nutrition_logs (
  local_key text primary key,
  meal_name text not null,
  meal_type text not null default 'Meal',
  calories_kcal integer not null default 0,
  protein_g double precision not null default 0,
  carbs_g double precision not null default 0,
  fat_g double precision not null default 0,
  fiber_g double precision not null default 0,
  serving_size text not null default '1 serving',
  notes text not null default '',
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.sleep_readings (
  session_id text primary key,
  device_address text not null,
  sober_minutes integer not null default 0,
  light_minutes integer not null default 0,
  deep_minutes integer not null default 0,
  rem_minutes integer not null default 0,
  total_minutes integer not null default 0,
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

create table if not exists public.weight_readings (
  local_key text primary key,
  weight_kg double precision not null,
  notes text not null default '',
  timestamp_ms bigint not null,
  synced_at timestamptz not null default now()
);

alter table public.nutrition_logs enable row level security;
alter table public.sleep_readings enable row level security;
alter table public.weight_readings enable row level security;
