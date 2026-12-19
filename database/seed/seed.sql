-- ============================================================================
-- ZENITH MESSENGER — Non-sensitive Default System Settings Seed
-- ============================================================================

insert into public.system_settings (key, value, description)
values
  ('app.name', '"Zenith Messenger"'::jsonb, 'Platform display name'),
  ('app.default_language', '"ar"'::jsonb, 'Default UI language (ar | en)'),
  ('media.max_upload_mb', '50'::jsonb, 'Maximum media file size in MB'),
  ('rate_limit.messages_per_min', '60'::jsonb, 'Default per-user message rate limit'),
  ('status.ttl_hours', '24'::jsonb, 'Story/Status expiration time in hours'),
  ('registration.enabled', 'true'::jsonb, 'Allow new user sign-ups'),
  ('e2ee.protocol_status', '"planned_signal_lib"'::jsonb, 'Honest status of E2EE protocol integration')
on conflict (key) do nothing;

insert into public.plugins (slug, name, version, category, description, commands, is_enabled)
values
  ('ping', 'Ping & Latency', '1.0.0', 'general', 'اختبار الاتصال وزمن الاستجابة', array['ping', 'test'], true),
  ('info', 'System Info', '1.0.0', 'general', 'عرض معلومات البوت والخادم', array['info', 'status'], true),
  ('group-admin', 'Group Tools', '1.0.0', 'groups', 'أدوات إدارة المجموعات والترحيب', array['rules', 'groupinfo'], true)
on conflict (slug) do nothing;
