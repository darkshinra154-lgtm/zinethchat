-- ============================================================================
-- ZENITH MESSENGER — Migration 003: Supabase Storage Buckets & Policies
-- ============================================================================

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('zenith-avatars', 'zenith-avatars', true, 5242880, array['image/jpeg', 'image/png', 'image/webp']),
  ('zenith-media', 'zenith-media', false, 52428800, array[
    'image/jpeg', 'image/png', 'image/webp', 'image/gif',
    'video/mp4', 'video/webm',
    'audio/mpeg', 'audio/ogg', 'audio/mp4', 'audio/wav',
    'application/pdf', 'application/zip', 'text/plain'
  ]),
  ('zenith-stickers', 'zenith-stickers', true, 2097152, array['image/webp', 'image/png'])
on conflict (id) do update set
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- Public read for avatars & stickers; owner-only upload/update/delete under <uid>/ prefix
drop policy if exists "avatars_public_read" on storage.objects;
create policy "avatars_public_read" on storage.objects
  for select using (bucket_id = 'zenith-avatars');

drop policy if exists "avatars_owner_write" on storage.objects;
create policy "avatars_owner_write" on storage.objects
  for insert with check (
    bucket_id = 'zenith-avatars' and auth.uid()::text = (storage.foldername(name))[1]
  );

drop policy if exists "avatars_owner_delete" on storage.objects;
create policy "avatars_owner_delete" on storage.objects
  for delete using (
    bucket_id = 'zenith-avatars' and auth.uid()::text = (storage.foldername(name))[1]
  );

-- Private media bucket: uploader stores under <conversation_id>/<uid>/<filename>
drop policy if exists "media_auth_upload" on storage.objects;
create policy "media_auth_upload" on storage.objects
  for insert with check (
    bucket_id = 'zenith-media' and auth.uid()::text = (storage.foldername(name))[2]
  );

drop policy if exists "media_auth_read" on storage.objects;
create policy "media_auth_read" on storage.objects
  for select using (
    bucket_id = 'zenith-media' and (
      auth.uid()::text = (storage.foldername(name))[2]
      or public.is_conversation_member((storage.foldername(name))[1]::uuid)
    )
  );
