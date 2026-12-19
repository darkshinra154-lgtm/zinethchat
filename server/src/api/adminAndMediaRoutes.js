import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { Router } from 'express';
import multer from 'multer';
import { z } from 'zod';
import { requireAuth, requireAdmin } from '../middleware/auth.js';
import { runtimeStore } from '../database/runtimeStore.js';
import { sha256, generateToken, signJwt } from '../security/crypto.js';
import { realtimeHub } from '../realtime/hub.js';
import { config } from '../core/config.js';

const router = Router();

fs.mkdirSync(config.paths.uploadsDir, { recursive: true });

const ALLOWED_MIME_PREFIXES = ['image/', 'video/', 'audio/', 'text/plain', 'application/pdf'];
const storage = multer.diskStorage({
  destination: (_req, _file, cb) => cb(null, config.paths.uploadsDir),
  filename: (_req, file, cb) => {
    const ext = path.extname(path.basename(file.originalname || '')).slice(0, 10).replace(/[^a-zA-Z0-9.]/g, '');
    cb(null, `${Date.now()}_${crypto.randomBytes(8).toString('hex')}${ext}`);
  },
});

const upload = multer({
  storage,
  limits: { fileSize: config.security.maxUploadBytes },
  fileFilter: (_req, file, cb) => {
    const ok = ALLOWED_MIME_PREFIXES.some((prefix) => file.mimetype.startsWith(prefix));
    cb(ok ? null : new Error('Unsupported file type'), ok);
  },
});

// Media upload endpoint with strict path confinement
router.post('/media/upload', requireAuth, upload.single('file'), (req, res) => {
  if (!req.file) return res.status(400).json({ error: 'No file provided' });
  const resolved = path.resolve(req.file.path);
  if (!resolved.startsWith(config.paths.uploadsDir + path.sep)) {
    return res.status(400).json({ error: 'Invalid upload path' });
  }
  return res.status(201).json({
    id: crypto.randomUUID(),
    fileName: req.file.originalname,
    storedName: req.file.filename,
    mimeType: req.file.mimetype,
    sizeBytes: req.file.size,
    url: `/api/media/${encodeURIComponent(req.file.filename)}`,
  });
});

router.get('/media/:filename', (req, res) => {
  const safeName = path.basename(req.params.filename);
  const resolved = path.resolve(config.paths.uploadsDir, safeName);
  if (!resolved.startsWith(config.paths.uploadsDir + path.sep) || !fs.existsSync(resolved)) {
    return res.status(404).json({ error: 'Media file not found' });
  }
  return res.sendFile(resolved);
});

// WebRTC ICE configuration endpoint
router.get('/webrtc/config', requireAuth, (_req, res) => {
  return res.json({
    iceServers: realtimeHub.getIceServers(),
    note: config.webrtc.turnUrl
      ? 'TURN relay configured for cross-network calls.'
      : 'Only STUN configured. Cross-NAT cellular calls require TURN_URL/TURN_USERNAME/TURN_CREDENTIAL in .env.',
  });
});

// Reports submission
router.post('/reports', requireAuth, (req, res) => {
  const schema = z.object({
    targetType: z.enum(['user', 'message', 'group', 'channel', 'status']),
    targetId: z.string().min(1),
    reason: z.string().min(2).max(200),
    details: z.string().max(1000).optional().default(''),
  });
  const parsed = schema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'Invalid report payload' });
  const report = {
    id: crypto.randomUUID(),
    reporterId: req.user.id,
    ...parsed.data,
    status: 'open',
    createdAt: new Date().toISOString(),
  };
  runtimeStore.reports.unshift(report);
  return res.status(201).json({ report });
});

// ============================================================================
// Admin Dashboard Auth (First-Run Claim or env ADMIN_PASSCODE)
// ============================================================================
router.get('/admin/setup-status', (_req, res) => {
  return res.json({
    requiresInitialSetup: !runtimeStore.adminSetup.claimed,
    managedByEnv: Boolean(config.security.adminPasscode),
    supabaseConfigured: config.supabase.isConfigured,
  });
});

router.post('/admin/setup-claim', (req, res) => {
  const schema = z.object({
    email: z.string().email().optional(),
    passcode: z.string().min(8).max(128),
  });
  const parsed = schema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'Passcode must be at least 8 characters' });

  const result = runtimeStore.claimAdminPasscode(parsed.data.email, parsed.data.passcode);
  if (!result.ok) return res.status(409).json({ error: result.error });

  const token = signJwt({ sub: 'owner', email: runtimeStore.adminSetup.email, username: 'owner', role: 'owner' }, 60 * 60 * 12);
  return res.status(201).json({ token, role: 'owner', email: runtimeStore.adminSetup.email });
});

router.post('/admin/login', (req, res) => {
  const { passcode } = req.body || {};
  if (!passcode || !runtimeStore.verifyAdminCredential(passcode)) {
    return res.status(401).json({ error: 'Invalid administrator passcode' });
  }
  const token = signJwt({ sub: 'owner', email: runtimeStore.adminSetup.email, username: 'owner', role: 'owner' }, 60 * 60 * 12);
  runtimeStore.recordAudit({ actorRole: 'owner', action: 'admin.login', resourceType: 'dashboard', ip: req.ip });
  return res.json({ token, role: 'owner', email: runtimeStore.adminSetup.email });
});

// Protected Admin Routes
router.get('/admin/overview', requireAuth, requireAdmin, (_req, res) => {
  let totalMessages = 0;
  for (const list of runtimeStore.messages.values()) totalMessages += list.length;

  return res.json({
    stats: {
      users: runtimeStore.users.size,
      conversations: runtimeStore.conversations.size,
      messages: totalMessages,
      groups: runtimeStore.groups.size,
      channels: runtimeStore.channels.size,
      bots: runtimeStore.bots.size,
      plugins: runtimeStore.plugins.size,
      openReports: runtimeStore.reports.filter((r) => r.status === 'open').length,
      realtime: realtimeHub.getStats(),
      uptimeSeconds: Math.floor(process.uptime()),
      memoryMb: Math.round(process.memoryUsage().rss / (1024 * 1024)),
      supabaseConfigured: config.supabase.isConfigured,
    },
    settings: runtimeStore.settings,
  });
});

router.get('/admin/users', requireAuth, requireAdmin, (_req, res) => {
  const users = [...runtimeStore.users.values()].map(({ passwordHash: _, ...safe }) => safe);
  return res.json({ users });
});

router.patch('/admin/users/:id/ban', requireAuth, requireAdmin, (req, res) => {
  const user = runtimeStore.users.get(req.params.id);
  if (!user) return res.status(404).json({ error: 'User not found' });
  user.isBanned = Boolean(req.body?.banned);
  runtimeStore.recordAudit({
    actorId: req.user.id,
    actorRole: req.user.role,
    action: user.isBanned ? 'user.ban' : 'user.unban',
    resourceType: 'user',
    resourceId: user.id,
  });
  return res.json({ ok: true, id: user.id, isBanned: user.isBanned });
});

router.get('/admin/bots', requireAuth, requireAdmin, (_req, res) => {
  const bots = [...runtimeStore.bots.values()].map(({ token_hash: _, ...safe }) => safe);
  return res.json({ bots });
});

router.post('/admin/bots', requireAuth, requireAdmin, (req, res) => {
  const schema = z.object({
    name: z.string().min(2).max(60),
    username: z.string().min(3).max(32).regex(/^[a-zA-Z0-9_]+$/),
    prefix: z.string().min(1).max(4).default('!'),
    rateLimitPerMin: z.number().int().min(10).max(600).default(60),
  });
  const parsed = schema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'Invalid bot definition' });

  const rawToken = generateToken('zbot');
  const bot = {
    id: crypto.randomUUID(),
    ...parsed.data,
    token_hash: sha256(rawToken),
    status: 'stopped',
    messagesProcessed: 0,
    createdAt: new Date().toISOString(),
  };
  runtimeStore.bots.set(bot.id, bot);
  runtimeStore.recordAudit({ actorId: req.user.id, actorRole: req.user.role, action: 'bot.create', resourceType: 'bot', resourceId: bot.id });
  const { token_hash: _, ...safe } = bot;
  return res.status(201).json({ bot: safe, botToken: rawToken });
});

router.post('/admin/bots/:id/action', requireAuth, requireAdmin, (req, res) => {
  const bot = runtimeStore.bots.get(req.params.id);
  if (!bot) return res.status(404).json({ error: 'Bot not found' });
  const action = String(req.body?.action || '');
  if (action === 'stop') bot.status = 'stopped';
  else if (action === 'isolate') bot.status = 'isolated';
  else if (action === 'restart') bot.status = 'running';
  else return res.status(400).json({ error: 'Unsupported action' });
  runtimeStore.recordAudit({ actorId: req.user.id, actorRole: req.user.role, action: `bot.${action}`, resourceType: 'bot', resourceId: bot.id });
  const { token_hash: _, ...safe } = bot;
  return res.json({ bot: safe });
});

router.get('/admin/api-keys', requireAuth, requireAdmin, (_req, res) => {
  const keys = [...runtimeStore.apiKeys.values()].map(({ key_hash: _, ...safe }) => safe);
  return res.json({ apiKeys: keys });
});

router.post('/admin/api-keys', requireAuth, requireAdmin, (req, res) => {
  const name = String(req.body?.name || '').trim();
  if (name.length < 2) return res.status(400).json({ error: 'Key name required' });
  const { record, rawKey } = runtimeStore.createApiKey({ name, ownerId: req.user.id });
  runtimeStore.recordAudit({ actorId: req.user.id, actorRole: req.user.role, action: 'api_key.create', resourceType: 'api_key', resourceId: record.id });
  const { key_hash: _, ...safe } = record;
  return res.status(201).json({ apiKey: safe, rawKey });
});

router.delete('/admin/api-keys/:id', requireAuth, requireAdmin, (req, res) => {
  const key = runtimeStore.apiKeys.get(req.params.id);
  if (!key) return res.status(404).json({ error: 'API key not found' });
  key.is_revoked = true;
  runtimeStore.recordAudit({ actorId: req.user.id, actorRole: req.user.role, action: 'api_key.revoke', resourceType: 'api_key', resourceId: key.id });
  return res.json({ ok: true });
});

router.get('/admin/plugins', requireAuth, requireAdmin, (_req, res) => {
  return res.json({ plugins: [...runtimeStore.plugins.values()] });
});

router.get('/admin/reports', requireAuth, requireAdmin, (_req, res) => {
  return res.json({ reports: runtimeStore.reports });
});

router.get('/admin/audit-logs', requireAuth, requireAdmin, (_req, res) => {
  return res.json({ logs: runtimeStore.auditLogs.slice(0, 100) });
});

router.patch('/admin/settings', requireAuth, requireAdmin, (req, res) => {
  const updates = req.body || {};
  const allowedKeys = Object.keys(runtimeStore.settings);
  for (const [k, v] of Object.entries(updates)) {
    if (allowedKeys.includes(k)) runtimeStore.settings[k] = v;
  }
  runtimeStore.recordAudit({ actorId: req.user.id, actorRole: req.user.role, action: 'settings.update', resourceType: 'system', metadata: { keys: Object.keys(updates) } });
  return res.json({ settings: runtimeStore.settings });
});

export default router;
