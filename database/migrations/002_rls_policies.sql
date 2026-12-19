-- ============================================================================
-- ZENITH MESSENGER — Migration 002: Strict Row-Level Security (RLS) Policies
-- ============================================================================

-- Enable RLS on all user-facing and admin tables
alter table public.profiles enable row level security;
alter table public.user_settings enable row level security;
alter table public.user_devices enable row level security;
alter table public.user_sessions enable row level security;
alter table public.contacts enable row level security;
alter table public.blocks enable row level security;
alter table public.communities enable row level security;
alter table public.conversations enable row level security;
alter table public.conversation_members enable row level security;
alter table public.messages enable row level security;
alter table public.message_receipts enable row level security;
alter table public.message_reactions enable row level security;
alter table public.attachments enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_invites enable row level security;
alter table public.channels enable row level security;
alter table public.channel_subscribers enable row level security;
alter table public.statuses enable row level security;
alter table public.status_views enable row level security;
alter table public.calls enable row level security;
alter table public.call_participants enable row level security;
alter table public.bots enable row level security;
alter table public.bot_sessions enable row level security;
alter table public.bot_permissions enable row level security;
alter table public.plugins enable row level security;
alter table public.api_keys enable row level security;
alter table public.notifications enable row level security;
alter table public.reports enable row level security;
alter table public.audit_logs enable row level security;
alter table public.system_settings enable row level security;

-- Helper predicates
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
as $$
  select exists (
    select 1 from public.profiles
    where id = auth.uid() and role in ('admin', 'owner')
  );
$$;

create or replace function public.is_conversation_member(p_conv_id uuid)
returns boolean
language sql
stable
security definer
as $$
  select exists (
    select 1 from public.conversation_members
    where conversation_id = p_conv_id and user_id = auth.uid()
  );
$$;

-- Profiles
drop policy if exists "profiles_read_authenticated" on public.profiles;
create policy "profiles_read_authenticated" on public.profiles
  for select using (auth.role() = 'authenticated' and is_banned = false);

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own" on public.profiles
  for update using (auth.uid() = id)
  with check (auth.uid() = id and role = (select role from public.profiles where id = auth.uid()));

-- User Settings, Devices, Sessions (Strict Owner Only)
drop policy if exists "user_settings_owner_all" on public.user_settings;
create policy "user_settings_owner_all" on public.user_settings
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "user_devices_owner_all" on public.user_devices;
create policy "user_devices_owner_all" on public.user_devices
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "user_sessions_owner_select" on public.user_sessions;
create policy "user_sessions_owner_select" on public.user_sessions
  for select using (auth.uid() = user_id or public.is_admin());

-- Contacts & Blocks
drop policy if exists "contacts_owner_all" on public.contacts;
create policy "contacts_owner_all" on public.contacts
  for all using (auth.uid() = owner_id) with check (auth.uid() = owner_id);

drop policy if exists "blocks_owner_all" on public.blocks;
create policy "blocks_owner_all" on public.blocks
  for all using (auth.uid() = blocker_id) with check (auth.uid() = blocker_id);

-- Conversations & Members
drop policy if exists "conversations_member_read" on public.conversations;
create policy "conversations_member_read" on public.conversations
  for select using (public.is_conversation_member(id) or public.is_admin());

drop policy if exists "conversations_auth_insert" on public.conversations;
create policy "conversations_auth_insert" on public.conversations
  for insert with check (auth.uid() = created_by);

drop policy if exists "conv_members_read" on public.conversation_members;
create policy "conv_members_read" on public.conversation_members
  for select using (public.is_conversation_member(conversation_id) or public.is_admin());

drop policy if exists "conv_members_update_own" on public.conversation_members;
create policy "conv_members_update_own" on public.conversation_members
  for update using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Messages
drop policy if exists "messages_member_select" on public.messages;
create policy "messages_member_select" on public.messages
  for select using (public.is_conversation_member(conversation_id) or public.is_admin());

drop policy if exists "messages_member_insert" on public.messages;
create policy "messages_member_insert" on public.messages
  for insert with check (
    auth.uid() = sender_id and public.is_conversation_member(conversation_id)
  );

drop policy if exists "messages_sender_update" on public.messages;
create policy "messages_sender_update" on public.messages
  for update using (auth.uid() = sender_id or public.is_admin());

-- Receipts & Reactions
drop policy if exists "receipts_member_select" on public.message_receipts;
create policy "receipts_member_select" on public.message_receipts
  for select using (
    exists (
      select 1 from public.messages m
      where m.id = message_id and public.is_conversation_member(m.conversation_id)
    )
  );

drop policy if exists "receipts_own_upsert" on public.message_receipts;
create policy "receipts_own_upsert" on public.message_receipts
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "reactions_member_all" on public.message_reactions;
create policy "reactions_member_all" on public.message_reactions
  for select using (
    exists (
      select 1 from public.messages m
      where m.id = message_id and public.is_conversation_member(m.conversation_id)
    )
  );

drop policy if exists "reactions_own_write" on public.message_reactions;
create policy "reactions_own_write" on public.message_reactions
  for insert with check (auth.uid() = user_id);

drop policy if exists "reactions_own_delete" on public.message_reactions;
create policy "reactions_own_delete" on public.message_reactions
  for delete using (auth.uid() = user_id);

-- Attachments
drop policy if exists "attachments_member_read" on public.attachments;
create policy "attachments_member_read" on public.attachments
  for select using (
    auth.uid() = uploader_id or exists (
      select 1 from public.messages m
      where m.id = message_id and public.is_conversation_member(m.conversation_id)
    )
  );

drop policy if exists "attachments_uploader_insert" on public.attachments;
create policy "attachments_uploader_insert" on public.attachments
  for insert with check (auth.uid() = uploader_id);

-- Groups & Communities
drop policy if exists "groups_member_read" on public.groups;
create policy "groups_member_read" on public.groups
  for select using (public.is_conversation_member(conversation_id) or public.is_admin());

drop policy if exists "group_members_read" on public.group_members;
create policy "group_members_read" on public.group_members
  for select using (
    exists (
      select 1 from public.group_members gm
      where gm.group_id = group_id and gm.user_id = auth.uid()
    ) or public.is_admin()
  );

drop policy if exists "communities_read" on public.communities;
create policy "communities_read" on public.communities
  for select using (is_public = true or creator_id = auth.uid() or public.is_admin());

-- Channels
drop policy if exists "channels_public_read" on public.channels;
create policy "channels_public_read" on public.channels
  for select using (is_public = true or owner_id = auth.uid() or public.is_admin());

drop policy if exists "channel_subs_own" on public.channel_subscribers;
create policy "channel_subs_own" on public.channel_subscribers
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- Statuses (respect expiration & owner/contact access)
drop policy if exists "statuses_visible_read" on public.statuses;
create policy "statuses_visible_read" on public.statuses
  for select using (
    expires_at > now() and (
      user_id = auth.uid()
      or privacy_mode = 'everyone'
      or (
        privacy_mode = 'contacts'
        and exists (
          select 1 from public.contacts c
          where c.owner_id = statuses.user_id and c.contact_user_id = auth.uid()
        )
      )
      or auth.uid() = any(allowed_user_ids)
    )
    and not (auth.uid() = any(blocked_user_ids))
  );

drop policy if exists "statuses_own_write" on public.statuses;
create policy "statuses_own_write" on public.statuses
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "status_views_owner_or_viewer" on public.status_views;
create policy "status_views_owner_or_viewer" on public.status_views
  for select using (
    viewer_id = auth.uid() or exists (
      select 1 from public.statuses s where s.id = status_id and s.user_id = auth.uid()
    )
  );

-- Calls
drop policy if exists "calls_participant_read" on public.calls;
create policy "calls_participant_read" on public.calls
  for select using (
    caller_id = auth.uid() or exists (
      select 1 from public.call_participants cp where cp.call_id = id and cp.user_id = auth.uid()
    )
  );

-- Notifications & Reports
drop policy if exists "notifications_owner_all" on public.notifications;
create policy "notifications_owner_all" on public.notifications
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "reports_create_auth" on public.reports;
create policy "reports_create_auth" on public.reports
  for insert with check (auth.uid() = reporter_id);

drop policy if exists "reports_admin_read" on public.reports;
create policy "reports_admin_read" on public.reports
  for select using (auth.uid() = reporter_id or public.is_admin());

-- Server/Admin-Only Tables (Deny direct client access; managed via Node.js service role)
drop policy if exists "bots_admin_only" on public.bots;
create policy "bots_admin_only" on public.bots for all using (public.is_admin());

drop policy if exists "bot_sessions_admin_only" on public.bot_sessions;
create policy "bot_sessions_admin_only" on public.bot_sessions for all using (public.is_admin());

drop policy if exists "bot_permissions_admin_only" on public.bot_permissions;
create policy "bot_permissions_admin_only" on public.bot_permissions for all using (public.is_admin());

drop policy if exists "plugins_admin_only" on public.plugins;
create policy "plugins_admin_only" on public.plugins for all using (public.is_admin());

drop policy if exists "api_keys_admin_only" on public.api_keys;
create policy "api_keys_admin_only" on public.api_keys for all using (public.is_admin());

drop policy if exists "audit_logs_admin_read" on public.audit_logs;
create policy "audit_logs_admin_read" on public.audit_logs for select using (public.is_admin());

drop policy if exists "system_settings_read_all" on public.system_settings;
create policy "system_settings_read_all" on public.system_settings for select using (auth.role() = 'authenticated');

drop policy if exists "system_settings_admin_write" on public.system_settings;
create policy "system_settings_admin_write" on public.system_settings for all using (public.is_admin());
