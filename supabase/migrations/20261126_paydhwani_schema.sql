-- ==============================================================================
-- PayDhwani - Universal Payment SoundBox Ecosystem
-- Product Owner: Puneet Rajput
-- Tagline: Every Payment. One Smart Dhwani.
-- Database Migration: Complete Schema with RLS and Realtime
-- ==============================================================================

-- 1. Profiles Table
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    display_name TEXT NOT NULL DEFAULT 'Merchant',
    phone_number TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

-- 2. Registered Devices Table
CREATE TABLE IF NOT EXISTS public.registered_devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    device_id TEXT NOT NULL,
    device_name TEXT NOT NULL,
    device_type TEXT NOT NULL CHECK (device_type IN ('PHONE', 'ANDROID_TV', 'WEB')),
    device_token TEXT NOT NULL,
    app_version TEXT NOT NULL DEFAULT '1.0.0',
    last_seen TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()),
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()),
    CONSTRAINT uq_device_token UNIQUE (device_token, device_id)
);

-- 3. Pairing Sessions Table (Secure one-time QR pairing)
CREATE TABLE IF NOT EXISTS public.pairing_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    pairing_token TEXT NOT NULL UNIQUE,
    pairing_token_hash TEXT NOT NULL,
    target_device_id TEXT NOT NULL,
    target_device_name TEXT NOT NULL DEFAULT 'Android TV',
    target_ip TEXT,
    target_port INT DEFAULT 8088,
    is_used BOOLEAN NOT NULL DEFAULT false,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

-- 4. Payment Events Table (Central Cloud Storage & Realtime Dispatch)
CREATE TABLE IF NOT EXISTS public.payment_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    source_device_id TEXT,
    event_id TEXT NOT NULL UNIQUE,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    currency TEXT NOT NULL DEFAULT 'INR',
    sender_name TEXT,
    transaction_reference TEXT,
    payment_source TEXT NOT NULL,
    evidence_type TEXT NOT NULL,
    verification_status TEXT NOT NULL CHECK (verification_status IN ('VERIFIED', 'UNVERIFIED', 'PENDING', 'DUPLICATE', 'REJECTED')),
    pairing_token TEXT NOT NULL,
    is_demo BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()),
    delivered_at TIMESTAMPTZ
);

-- 5. Device Commands Table (Remote Config & Actions)
CREATE TABLE IF NOT EXISTS public.device_commands (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    target_device_id TEXT NOT NULL,
    command_type TEXT NOT NULL,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'DELIVERED', 'EXECUTED', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

-- 6. User Preferences Table
CREATE TABLE IF NOT EXISTS public.user_preferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE CASCADE,
    pairing_token TEXT NOT NULL UNIQUE,
    voice_enabled BOOLEAN NOT NULL DEFAULT true,
    sound_enabled BOOLEAN NOT NULL DEFAULT true,
    overlay_enabled BOOLEAN NOT NULL DEFAULT true,
    language TEXT NOT NULL DEFAULT 'hi',
    announcement_settings JSONB NOT NULL DEFAULT '{"volume": 1.0, "speed": 1.0, "pitch": 1.0, "position": "TOP_RIGHT"}'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

-- Indexes for high-speed queries
CREATE INDEX IF NOT EXISTS idx_payment_events_pairing_token ON public.payment_events(pairing_token);
CREATE INDEX IF NOT EXISTS idx_payment_events_created_at ON public.payment_events(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pairing_sessions_token ON public.pairing_sessions(pairing_token);
CREATE INDEX IF NOT EXISTS idx_registered_devices_token ON public.registered_devices(device_token);

-- Enable Row Level Security (RLS) on all tables
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.registered_devices ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pairing_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.device_commands ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_preferences ENABLE ROW LEVEL SECURITY;

-- Allow anon/authenticated access via Publishable Key for soundbox device communication
CREATE POLICY "Allow public read/insert on profiles" ON public.profiles FOR ALL USING (true) WITH CHECK (true);
CREATE POLICY "Allow public read/write on registered_devices" ON public.registered_devices FOR ALL USING (true) WITH CHECK (true);
CREATE POLICY "Allow public read/write on pairing_sessions" ON public.pairing_sessions FOR ALL USING (true) WITH CHECK (true);
CREATE POLICY "Allow public read/write on payment_events" ON public.payment_events FOR ALL USING (true) WITH CHECK (true);
CREATE POLICY "Allow public read/write on device_commands" ON public.device_commands FOR ALL USING (true) WITH CHECK (true);
CREATE POLICY "Allow public read/write on user_preferences" ON public.user_preferences FOR ALL USING (true) WITH CHECK (true);

-- Enable Realtime publication for tables
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables 
        WHERE pubname = 'supabase_realtime' AND tablename = 'payment_events'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.payment_events;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables 
        WHERE pubname = 'supabase_realtime' AND tablename = 'pairing_sessions'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.pairing_sessions;
    END IF;
END $$;
