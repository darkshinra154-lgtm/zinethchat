import { verifyJwt, sha256 } from '../security/crypto.js';
import { supabaseAdmin } from '../database/supabaseClient.js';
import { runtimeStore } from '../database/runtimeStore.js';

export function extractBearer(req) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) return null;
  return header.slice(7).trim();
}

export async function requireAuth(req, res, next) {
  const token = extractBearer(req);
  if (!token) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  // 1. Check server-issued JWT
  const payload = verifyJwt(token);
  if (payload?.sub) {
    req.user = {
      id: payload.sub,
      email: payload.email,
      role: payload.role || 'user',
      username: payload.username,
    };
    return next();
  }

  // 2. Check Supabase Auth token if configured
  if (supabaseAdmin) {
    const { data, error } = await supabaseAdmin.auth.getUser(token);
    if (!error && data?.user) {
      const { data: profile } = await supabaseAdmin
        .from('profiles')
        .select('username, role, is_banned')
        .eq('id', data.user.id)
        .maybeSingle();
      if (profile?.is_banned) {
        return res.status(403).json({ error: 'Account is suspended' });
      }
      req.user = {
        id: data.user.id,
        email: data.user.email,
        username: profile?.username || data.user.email?.split('@')[0],
        role: profile?.role || 'user',
      };
      return next();
    }
  }

  // 3. Check Bot/API key token (Bearer zk_...)
  const hash = sha256(token);
  for (const keyRec of runtimeStore.apiKeys.values()) {
    if (!keyRec.is_revoked && keyRec.key_hash === hash) {
      keyRec.last_used_at = new Date().toISOString();
      req.user = { id: keyRec.owner_id || `apikey:${keyRec.id}`, role: 'bot', scopes: keyRec.scopes };
      return next();
    }
  }
  for (const bot of runtimeStore.bots.values()) {
    if (bot.token_hash === hash && bot.status !== 'isolated') {
      req.user = { id: bot.id, role: 'bot', username: bot.username, botId: bot.id };
      return next();
    }
  }

  return res.status(401).json({ error: 'Invalid or expired token' });
}

export function requireAdmin(req, res, next) {
  if (!req.user || !['admin', 'owner'].includes(req.user.role)) {
    return res.status(403).json({ error: 'Administrator privileges required' });
  }
  return next();
}
