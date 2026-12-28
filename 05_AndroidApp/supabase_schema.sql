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
