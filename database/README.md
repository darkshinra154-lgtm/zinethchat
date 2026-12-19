# قاعدة بيانات Zenith Messenger (Supabase PostgreSQL)

تحتوي هذه المجلدات على ملفات SQL الجاهزة والقابلة لإعادة التطبيق بأمان لتهيئة Supabase:

1. `migrations/001_initial_schema.sql` — جميع الجداول الأساسية (31 جدولًا)، الفهارس، العلاقات، والدوال التلقائية (`triggers`).
2. `migrations/002_rls_policies.sql` — سياسات أمان مستوى الصف (RLS) لجميع الجداول لحماية بيانات المستخدمين.
3. `migrations/003_storage_buckets.sql` — حاويات تخزين الملفات والوسائط (`zenith-avatars`, `zenith-media`, `zenith-stickers`) مع سياسات وصول مقيدة بالمسار.
4. `seed/seed.sql` — إعدادات النظام الافتراضية وتعريف الإضافات الأساسية (دون أي مفاتيح سرية).

## خطوات التهيئة في Supabase

1. أنشئ مشروعًا جديدًا في [Supabase](https://supabase.com).
2. افتح **SQL Editor** ونفّذ الملفات بالترتيب: `001` ثم `002` ثم `003` ثم `seed.sql`.
3. انسخ `SUPABASE_URL` و`SUPABASE_ANON_KEY` و`SUPABASE_SERVICE_ROLE_KEY` إلى ملف `.env` في جذر المشروع (لا تضع `SERVICE_ROLE_KEY` داخل تطبيق Android إطلاقًا).
