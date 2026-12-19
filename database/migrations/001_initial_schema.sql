-- ============================================================================
-- ZENITH MESSENGER — Migration 001: Complete Idempotent Core Schema
-- Target: Supabase PostgreSQL 15+
-- ============================================================================

create extension if not exists "pgcrypto";

-- Helper: updated_at trigger function
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- 1. Profiles (linked to auth.users)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text unique not null check (char_length(username) between 3 and 32),
  display_name text not null,
  email text,
  phone text,
  bio text default 'متاح على Zenith Messenger',
  avatar_url text,
  role text not null default 'user' check (role in ('user', 'moderator', 'admin', 'owner')),
  is_verified boolean not null default false,
  is_banned boolean not null default false,
  is_online boolean not null default false,
  last_seen_at timestamptz default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. User Settings
create table if not exists public.user_settings (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  language text not null default 'ar' check (language in ('ar', 'en')),
  theme_mode text not null default 'system' check (theme_mode in ('light', 'dark', 'system')),
  accent_color text not null default 'emerald',
  privacy_last_seen text not null default 'everyone' check (privacy_last_seen in ('everyone', 'contacts', 'nobody')),
  privacy_avatar text not null default 'everyone' check (privacy_avatar in ('everyone', 'contacts', 'nobody')),
  privacy_status text not null default 'contacts' check (privacy_status in ('everyone', 'contacts', 'nobody')),
  read_receipts boolean not null default true,
  disappearing_default_seconds integer not null default 0,
  notifications_enabled boolean not null default true,
  notification_tone text not null default 'zenith_chime',
  media_auto_download text not null default 'wifi' check (media_auto_download in ('always', 'wifi', 'never')),
  updated_at timestamptz not null default now()
);

-- 3. User Devices & 4. Sessions
create table if not exists public.user_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  device_name text not null,
  platform text not null default 'android' check (platform in ('android', 'web', 'desktop', 'bot')),
  push_token text,
  app_version text,
  is_active boolean not null default true,
  last_active_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);

create table if not exists public.user_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  device_id uuid references public.user_devices(id) on delete set null,
  ip_address inet,
  user_agent text,
  expires_at timestamptz not null,
  revoked_at timestamptz,
  created_at timestamptz not null default now()
);

-- 5. Contacts & Blocks
create table if not exists public.contacts (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references public.profiles(id) on delete cascade,
  contact_user_id uuid not null references public.profiles(id) on delete cascade,
  nickname text,
  is_favorite boolean not null default false,
  created_at timestamptz not null default now(),
  unique (owner_id, contact_user_id),
  check (owner_id <> contact_user_id)
);

create table if not exists public.blocks (
  id uuid primary key default gen_random_uuid(),
  blocker_id uuid not null references public.profiles(id) on delete cascade,
  blocked_id uuid not null references public.profiles(id) on delete cascade,
  reason text,
  created_at timestamptz not null default now(),
  unique (blocker_id, blocked_id),
  check (blocker_id <> blocked_id)
);

-- 6. Communities
create table if not exists public.communities (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  description text default '',
  avatar_url text,
  creator_id uuid not null references public.profiles(id) on delete restrict,
  invite_code text unique default encode(gen_random_bytes(8), 'hex'),
  is_public boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 7. Conversations
create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  type text not null default 'direct' check (type in ('direct', 'group', 'channel', 'community_announcement')),
  title text,
  description text,
  avatar_url text,
  community_id uuid references public.communities(id) on delete set null,
  created_by uuid references public.profiles(id) on delete set null,
  disappearing_seconds integer not null default 0,
  is_archived boolean not null default false,
  last_message_id uuid,
  last_message_preview text,
  last_message_at timestamptz default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 8. Conversation Members
create table if not exists public.conversation_members (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  role text not null default 'member' check (role in ('member', 'admin', 'owner')),
  is_muted boolean not null default false,
  muted_until timestamptz,
  is_pinned boolean not null default false,
  unread_count integer not null default 0,
  last_read_message_id uuid,
  joined_at timestamptz not null default now(),
  unique (conversation_id, user_id)
);

-- 9. Messages
create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  client_temp_id text unique,
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid references public.profiles(id) on delete set null,
  message_type text not null default 'text' check (
    message_type in (
      'text', 'image', 'video', 'file', 'document', 'audio', 'voice',
      'sticker', 'gif', 'location', 'contact', 'interactive', 'poll', 'system'
    )
  ),
  body text default '',
  metadata jsonb not null default '{}'::jsonb,
  reply_to_id uuid references public.messages(id) on delete set null,
  forwarded_from_id uuid references public.messages(id) on delete set null,
  is_pinned boolean not null default false,
  is_edited boolean not null default false,
  edited_at timestamptz,
  deleted_for_everyone boolean not null default false,
  deleted_for_users uuid[] not null default '{}',
  expires_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 10. Message Receipts & 11. Reactions
create table if not exists public.message_receipts (
  id uuid primary key default gen_random_uuid(),
  message_id uuid not null references public.messages(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'sent' check (status in ('sent', 'delivered', 'read')),
  updated_at timestamptz not null default now(),
  unique (message_id, user_id)
);

create table if not exists public.message_reactions (
  id uuid primary key default gen_random_uuid(),
  message_id uuid not null references public.messages(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  emoji text not null check (char_length(emoji) between 1 and 16),
  created_at timestamptz not null default now(),
  unique (message_id, user_id, emoji)
);

-- 12. Attachments
create table if not exists public.attachments (
  id uuid primary key default gen_random_uuid(),
  message_id uuid references public.messages(id) on delete cascade,
  uploader_id uuid references public.profiles(id) on delete set null,
  bucket_name text not null default 'zenith-media',
  object_path text not null,
  file_name text not null,
  mime_type text not null,
  size_bytes bigint not null check (size_bytes >= 0),
  width integer,
  height integer,
  duration_ms integer,
  thumbnail_path text,
  created_at timestamptz not null default now()
);

-- 13. Groups, Group Members, Group Invites
create table if not exists public.groups (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid unique not null references public.conversations(id) on delete cascade,
  community_id uuid references public.communities(id) on delete set null,
  name text not null,
  description text default '',
  avatar_url text,
  only_admins_can_send boolean not null default false,
  only_admins_can_edit boolean not null default true,
  approve_new_members boolean not null default false,
  created_by uuid references public.profiles(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.group_members (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  role text not null default 'member' check (role in ('member', 'admin', 'owner')),
  joined_at timestamptz not null default now(),
  unique (group_id, user_id)
);

create table if not exists public.group_invites (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  code text unique not null default encode(gen_random_bytes(10), 'hex'),
  created_by uuid references public.profiles(id) on delete set null,
  max_uses integer,
  use_count integer not null default 0,
  expires_at timestamptz,
  is_revoked boolean not null default false,
  created_at timestamptz not null default now()
);

-- 14. Channels & Subscribers
create table if not exists public.channels (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid unique not null references public.conversations(id) on delete cascade,
  handle text unique not null check (char_length(handle) between 3 and 40),
  name text not null,
  description text default '',
  avatar_url text,
  is_public boolean not null default true,
  is_verified boolean not null default false,
  comments_enabled boolean not null default true,
  subscriber_count integer not null default 0,
  view_count bigint not null default 0,
  owner_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.channel_subscribers (
  id uuid primary key default gen_random_uuid(),
  channel_id uuid not null references public.channels(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  is_muted boolean not null default false,
  subscribed_at timestamptz not null default now(),
  unique (channel_id, user_id)
);

-- 15. Statuses & Status Views
create table if not exists public.statuses (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  media_type text not null default 'text' check (media_type in ('text', 'image', 'video')),
  content_text text,
  media_url text,
  background_hex text default '#008069',
  font_style text default 'cairo',
  privacy_mode text not null default 'contacts' check (privacy_mode in ('everyone', 'contacts', 'except', 'only')),
  allowed_user_ids uuid[] not null default '{}',
  blocked_user_ids uuid[] not null default '{}',
  expires_at timestamptz not null default (now() + interval '24 hours'),
  created_at timestamptz not null default now()
);

create table if not exists public.status_views (
  id uuid primary key default gen_random_uuid(),
  status_id uuid not null references public.statuses(id) on delete cascade,
  viewer_id uuid not null references public.profiles(id) on delete cascade,
  reaction_emoji text,
  viewed_at timestamptz not null default now(),
  unique (status_id, viewer_id)
);

-- 16. Calls & Participants (WebRTC Signaling Records)
create table if not exists public.calls (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid references public.conversations(id) on delete set null,
  caller_id uuid not null references public.profiles(id) on delete cascade,
  call_type text not null default 'voice' check (call_type in ('voice', 'video', 'group_voice', 'group_video')),
  status text not null default 'ringing' check (status in ('ringing', 'accepted', 'declined', 'missed', 'ended', 'failed')),
  started_at timestamptz not null default now(),
  answered_at timestamptz,
  ended_at timestamptz,
  duration_seconds integer not null default 0
);

create table if not exists public.call_participants (
  id uuid primary key default gen_random_uuid(),
  call_id uuid not null references public.calls(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'invited' check (status in ('invited', 'joined', 'left', 'declined')),
  joined_at timestamptz,
  left_at timestamptz,
  unique (call_id, user_id)
);

-- 17. Bots, Sessions, Permissions, Plugins, API Keys
create table if not exists public.bots (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  username text unique not null,
  description text default '',
  owner_id uuid references public.profiles(id) on delete set null,
  token_hash text unique not null,
  prefix text not null default '!',
  status text not null default 'stopped' check (status in ('running', 'stopped', 'error', 'isolated')),
  rate_limit_per_min integer not null default 60,
  messages_processed bigint not null default 0,
  last_heartbeat_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.bot_sessions (
  id uuid primary key default gen_random_uuid(),
  bot_id uuid not null references public.bots(id) on delete cascade,
  status text not null default 'connected',
  started_at timestamptz not null default now(),
  ended_at timestamptz,
  error_message text
);

create table if not exists public.bot_permissions (
  id uuid primary key default gen_random_uuid(),
  bot_id uuid not null references public.bots(id) on delete cascade,
  permission text not null,
  granted boolean not null default true,
  unique (bot_id, permission)
);

create table if not exists public.plugins (
  id uuid primary key default gen_random_uuid(),
  slug text unique not null,
  name text not null,
  version text not null default '1.0.0',
  category text not null default 'general',
  description text default '',
  commands text[] not null default '{}',
  is_enabled boolean not null default true,
  permissions text[] not null default '{}',
  error_count integer not null default 0,
  last_error text,
  updated_at timestamptz not null default now()
);

create table if not exists public.api_keys (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  key_prefix text not null,
  key_hash text unique not null,
  owner_id uuid references public.profiles(id) on delete set null,
  scopes text[] not null default array['messages:read', 'messages:write'],
  rate_limit_per_min integer not null default 120,
  is_revoked boolean not null default false,
  last_used_at timestamptz,
  expires_at timestamptz,
  created_at timestamptz not null default now()
);

-- 18. Notifications, Reports, Audit Logs, System Settings
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  type text not null default 'system',
  title text not null,
  body text not null,
  data jsonb not null default '{}'::jsonb,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid references public.profiles(id) on delete set null,
  target_type text not null check (target_type in ('user', 'message', 'group', 'channel', 'status')),
  target_id uuid not null,
  reason text not null,
  details text,
  status text not null default 'open' check (status in ('open', 'reviewing', 'resolved', 'dismissed')),
  resolved_by uuid references public.profiles(id) on delete set null,
  resolved_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid references public.profiles(id) on delete set null,
  actor_role text,
  action text not null,
  resource_type text not null,
  resource_id text,
  metadata jsonb not null default '{}'::jsonb,
  ip_address inet,
  created_at timestamptz not null default now()
);

create table if not exists public.system_settings (
  key text primary key,
  value jsonb not null,
  description text,
  updated_by uuid references public.profiles(id) on delete set null,
  updated_at timestamptz not null default now()
);

-- ============================================================================
-- Performance Indexes
-- ============================================================================
create index if not exists idx_messages_conv_created on public.messages (conversation_id, created_at desc);
create index if not exists idx_messages_sender on public.messages (sender_id);
create index if not exists idx_messages_body_fts on public.messages using gin (to_tsvector('simple', coalesce(body, '')));
create index if not exists idx_conv_members_user on public.conversation_members (user_id, conversation_id);
create index if not exists idx_receipts_msg on public.message_receipts (message_id);
create index if not exists idx_reactions_msg on public.message_reactions (message_id);
create index if not exists idx_statuses_user_expires on public.statuses (user_id, expires_at desc);
create index if not exists idx_calls_caller on public.calls (caller_id, started_at desc);
create index if not exists idx_notifications_user_read on public.notifications (user_id, is_read, created_at desc);
create index if not exists idx_audit_logs_created on public.audit_logs (created_at desc);
create index if not exists idx_channels_handle on public.channels (handle);
create index if not exists idx_profiles_username on public.profiles (username);

-- ============================================================================
-- Triggers
-- ============================================================================
drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at before update on public.profiles
  for each row execute function public.set_updated_at();

drop trigger if exists trg_conversations_updated_at on public.conversations;
create trigger trg_conversations_updated_at before update on public.conversations
  for each row execute function public.set_updated_at();

drop trigger if exists trg_messages_updated_at on public.messages;
create trigger trg_messages_updated_at before update on public.messages
  for each row execute function public.set_updated_at();

drop trigger if exists trg_groups_updated_at on public.groups;
create trigger trg_groups_updated_at before update on public.groups
  for each row execute function public.set_updated_at();

drop trigger if exists trg_channels_updated_at on public.channels;
create trigger trg_channels_updated_at before update on public.channels
  for each row execute function public.set_updated_at();

-- Sync conversation preview when a new message is inserted
create or replace function public.update_conversation_last_message()
returns trigger
language plpgsql
security definer
as $$
begin
  update public.conversations
  set
    last_message_id = new.id,
    last_message_preview = case
      when new.deleted_for_everyone then 'تم حذف هذه الرسالة'
      when new.message_type = 'text' then left(new.body, 140)
      else '[' || new.message_type || ']'
    end,
    last_message_at = new.created_at,
    updated_at = now()
  where id = new.conversation_id;

  update public.conversation_members
  set unread_count = unread_count + 1
  where conversation_id = new.conversation_id
    and user_id <> coalesce(new.sender_id, '00000000-0000-0000-0000-000000000000'::uuid);

  return new;
end;
$$;

drop trigger if exists trg_messages_last_preview on public.messages;
create trigger trg_messages_last_preview after insert on public.messages
  for each row execute function public.update_conversation_last_message();

-- Auto-create profile & settings when user signs up in Supabase Auth
create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
declare
  v_username text;
begin
  v_username := coalesce(
    new.raw_user_meta_data->>'username',
    lower(split_part(coalesce(new.email, 'user'), '@', 1)) || '_' || substr(new.id::text, 1, 6)
  );
  insert into public.profiles (id, username, display_name, email)
  values (
    new.id,
    v_username,
    coalesce(new.raw_user_meta_data->>'display_name', v_username),
    new.email
  )
  on conflict (id) do nothing;

  insert into public.user_settings (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_auth_user();
