import { createClient } from '@supabase/supabase-js';
import { config } from '../core/config.js';
import { logger } from '../core/logger.js';

let supabaseAdmin = null;
let supabaseAnon = null;

if (config.supabase.isConfigured) {
  supabaseAdmin = createClient(config.supabase.url, config.supabase.serviceRoleKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  if (config.supabase.anonKey) {
    supabaseAnon = createClient(config.supabase.url, config.supabase.anonKey, {
      auth: { persistSession: false, autoRefreshToken: false },
    });
  }
  logger.info('Supabase database client initialized.');
} else {
  logger.warn(
    'SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY not set. Server running in local ephemeral mode until configured.'
  );
}

export { supabaseAdmin, supabaseAnon };
