import crypto from 'node:crypto';
import path from 'node:path';
import dotenv from 'dotenv';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
dotenv.config({ path: path.resolve(__dirname, '../../../.env') });
dotenv.config();

// Never hardcode secrets: generate an ephemeral cryptographically random key in dev if unset
const ephemeralJwtSecret = crypto.randomBytes(32).toString('hex');

export const config = {
  env: process.env.NODE_ENV || 'development',
  port: Number(process.env.PORT || 3000),
  host: process.env.HOST || '0.0.0.0',
  appBaseUrl: process.env.APP_BASE_URL || `http://localhost:${process.env.PORT || 3000}`,
  corsAllowedOrigins: (process.env.CORS_ALLOWED_ORIGINS || 'http://localhost:3000,http://127.0.0.1:3000')
    .split(',')
    .map((o) => o.trim())
    .filter(Boolean),
  supabase: {
    url: process.env.SUPABASE_URL || '',
    anonKey: process.env.SUPABASE_ANON_KEY || '',
    serviceRoleKey: process.env.SUPABASE_SERVICE_ROLE_KEY || '',
    storageBucket: process.env.STORAGE_BUCKET || 'zenith-media',
    isConfigured: Boolean(process.env.SUPABASE_URL && process.env.SUPABASE_SERVICE_ROLE_KEY),
  },
  security: {
    jwtSecret: process.env.JWT_SECRET || ephemeralJwtSecret,
    usingEphemeralJwtSecret: !process.env.JWT_SECRET,
    adminEmail: process.env.ADMIN_EMAIL || '',
    adminPasscode: process.env.ADMIN_PASSCODE || '',
    maxUploadBytes: 50 * 1024 * 1024,
  },
  webrtc: {
    stunUrls: (process.env.STUN_URLS || 'stun:stun.l.google.com:19302,stun:stun1.l.google.com:19302')
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean),
    turnUrl: process.env.TURN_URL || '',
    turnUsername: process.env.TURN_USERNAME || '',
    turnCredential: process.env.TURN_CREDENTIAL || '',
  },
  paths: {
    uploadsDir: path.resolve(__dirname, '../../uploads'),
    logsDir: path.resolve(__dirname, '../../logs'),
    dashboardDir: path.resolve(__dirname, '../../../dashboard/public'),
    pluginsDir: path.resolve(__dirname, '../../../sdk/plugins'),
  },
};
