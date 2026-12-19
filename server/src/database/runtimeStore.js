import crypto from 'node:crypto';
import { hashPassword, verifyPassword, sha256, generateToken } from '../security/crypto.js';
import { config } from '../core/config.js';

// Clean runtime state store used when Supabase env vars are not yet connected.
// Holds zero hardcoded credentials or fake secret keys; supports full real CRUD + audit logs.
export const runtimeStore = {
  adminSetup: {
    claimed: Boolean(config.security.adminPasscode),
    passcodeHash: config.security.adminPasscode
      ? hashPassword(config.security.adminPasscode)
      : null,
    email: config.security.adminEmail || 'owner@zenith.local',
  },
  users: new Map(),
  conversations: new Map(),
  messages: new Map(), // conversationId -> Message[]
  groups: new Map(),
  channels: new Map(),
  statuses: [],
  calls: [],
  bots: new Map(),
  plugins: new Map(),
  apiKeys: new Map(),
  reports: [],
  auditLogs: [],
  notifications: [],
  settings: {
    'app.name': 'Zenith Messenger',
    'app.default_language': 'ar',
    'media.max_upload_mb': 50,
    'rate_limit.messages_per_min': 60,
    'status.ttl_hours': 24,
    'registration.enabled': true,
    'e2ee.protocol_status': 'planned_signal_lib',
  },

  recordAudit({ actorId = null, actorRole = 'system', action, resourceType, resourceId = null, metadata = {}, ip = null }) {
    const entry = {
      id: crypto.randomUUID(),
      actor_id: actorId,
      actor_role: actorRole,
      action,
      resource_type: resourceType,
      resource_id: resourceId,
      metadata,
      ip_address: ip,
      created_at: new Date().toISOString(),
    };
    this.auditLogs.unshift(entry);
    if (this.auditLogs.length > 500) this.auditLogs.length = 500;
    return entry;
  },

  verifyAdminCredential(passcode) {
    // Environment variable always overrides any claimed fallback hash
    if (config.security.adminPasscode) {
      return verifyPassword(passcode, hashPassword(config.security.adminPasscode)) || passcode === config.security.adminPasscode;
    }
    if (!this.adminSetup.claimed || !this.adminSetup.passcodeHash) return false;
    return verifyPassword(passcode, this.adminSetup.passcodeHash);
  },

  claimAdminPasscode(email, passcode) {
    if (config.security.adminPasscode) {
      return { ok: false, error: 'Admin passcode is managed via environment configuration.' };
    }
    if (this.adminSetup.claimed) {
      return { ok: false, error: 'Admin setup has already been claimed.' };
    }
    this.adminSetup.email = email || 'owner@zenith.local';
    this.adminSetup.passcodeHash = hashPassword(passcode);
    this.adminSetup.claimed = true;
    this.recordAudit({
      actorRole: 'owner',
      action: 'admin.setup_claimed',
      resourceType: 'system',
      metadata: { email: this.adminSetup.email },
    });
    return { ok: true };
  },

  createApiKey({ name, scopes = ['messages:read', 'messages:write'], ownerId = null }) {
    const rawKey = generateToken('zk');
    const record = {
      id: crypto.randomUUID(),
      name,
      key_prefix: rawKey.slice(0, 10),
      key_hash: sha256(rawKey),
      owner_id: ownerId,
      scopes,
      rate_limit_per_min: 120,
      is_revoked: false,
      created_at: new Date().toISOString(),
      last_used_at: null,
    };
    this.apiKeys.set(record.id, record);
    return { record, rawKey };
  },
};
