# ZENITH MESSENGER ECOSYSTEM

منصة مراسلة فورية متكاملة مستوحاة من سهولة استخدام WhatsApp مع هوية بصرية مستقلة (`Zenith Emerald`) ودعم افتراضي كامل للغة العربية **RTL** والإنجليزية **LTR**.

## مكونات المنظومة

| المكون | المسار | الوصف |
| --- | --- | --- |
| **Android Native App** | `/app` | Kotlin + Jetpack Compose + Material 3 + Room Offline Cache + Outbox Queue + Retrofit + OkHttp WebSocket + DataStore + Coil |
| **Node.js Server (Termux)** | `/server` | Express + WebSocket (`ws`) + Supabase JS + Zod + Helmet + Rate Limit + WebRTC Signaling + Audit Logs |
| **Web Admin Dashboard** | `/dashboard/public` | لوحة تحكم ويب RTL/LTR آمنة (Bearer JWT في الذاكرة فقط دون `localStorage`) مع إعداد أولي لقفل اللوحة |
| **Bot SDK (`@zenith-messenger/sdk`)** | `/sdk` | واجهة `conn` و`m` موحدة + `PluginLoader` مع منع تعارض الأوامر والصلاحيات و`cooldown` |
| **Supabase Database** | `/database` | 31 جدولًا مع فهارس وTriggers وسياسات RLS صارمة وحاويات Storage |

---

## 1. إعداد قاعدة بيانات Supabase

1. أنشئ مشروعًا في [Supabase](https://supabase.com).
2. افتح **SQL Editor** ونفّذ الملفات بالترتيب:
   - `database/migrations/001_initial_schema.sql`
   - `database/migrations/002_rls_policies.sql`
   - `database/migrations/003_storage_buckets.sql`
   - `database/seed/seed.sql`
3. انسخ `.env.example` إلى `.env` وأدخل القيم الحقيقية (`SUPABASE_URL` و`SUPABASE_ANON_KEY` و`SUPABASE_SERVICE_ROLE_KEY`).
   - **تنبيه أمني:** لا تضع `SUPABASE_SERVICE_ROLE_KEY` داخل تطبيق Android إطلاقًا (تم استبعاده تلقائيًا من `BuildConfig` في `app/build.gradle.kts`).

---

## 2. تشغيل الخادم ولوحة التحكم على Termux (Android)

```bash
pkg update && pkg install nodejs-lts git -y
cp .env.example .env
npm --prefix server install
npm start
```

- الخادم: `http://localhost:3000`
- لوحة التحكم: `http://localhost:3000/dashboard`
- عند أول تشغيل بدون `ADMIN_PASSCODE` في `.env`، ستظهر شاشة **الإعداد الأولي** لإنشاء رمز مرور المالك وقفل اللوحة تلقائيًا (وتُحفظ كلمة المرور بتجزئة `scrypt`).

---

## 3. تشغيل البوتات عبر Zenith SDK

```bash
cd sdk && npm install
BOT_TOKEN=zbot_YOUR_TOKEN ZENITH_SERVER_URL=http://localhost:3000 node examples/basic-bot.js
```

الأوامر التجريبية المدمجة في `sdk/plugins/`:
- `!ping` — اختبار الاتصال وزمن الاستجابة.
- `!info` — عرض معلومات البوت والخادم.

---

## 4. بناء تطبيق Android (CodeAssist / Gradle)

- يدعم المشروع الاستيراد المباشر باستخدام Gradle Wrapper (`./gradlew assembleDebug`).
- يتيح التطبيق الدخول عبر الخادم الحقيقي (`Login` / `Register`) أو متابعة الاستكشاف في وضع التخزين المحلي (`Room`).
- **ملاحظة المكالمات (WebRTC):** تم تنفيذ signaling عبر WebSocket وتجهيز إعدادات STUN. للمكالمات عبر شبكات مختلفة/بيانات الهاتف، أضف بيانات خادم TURN (`TURN_URL`, `TURN_USERNAME`, `TURN_CREDENTIAL`) في ملف `.env`.
- **ملاحظة التشفير من طرف إلى طرف (E2EE):** جميع الاتصالات محمية بـ HTTPS/TLS وSupabase RLS. تكامل Signal Protocol E2EE موضّح بأمانة كوحدة مستقبلية قيد التحقق قبل إظهاره كمفعّل.
