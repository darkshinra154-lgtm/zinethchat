import crypto from 'node:crypto';
import { Router } from 'express';
import { z } from 'zod';
import { hashPassword, verifyPassword, signJwt } from '../security/crypto.js';
import { runtimeStore } from '../database/runtimeStore.js';
import { supabaseAdmin, supabaseAnon } from '../database/supabaseClient.js';
import { requireAuth } from '../middleware/auth.js';

const router = Router();

const registerSchema = z.object({
  email: z.string().email(),
  password: z.string().min(8).max(128),
  displayName: z.string().min(2).max(60),
  username: z.string().min(3).max(32).regex(/^[a-zA-Z0-9_]+$/),
});

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1),
});

router.post('/register', async (req, res) => {
  const parsed = registerSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: 'Invalid input', details: parsed.error.flatten() });
  }
  const { email, password, displayName, username } = parsed.data;

  if (supabaseAdmin) {
    const { data, error } = await supabaseAdmin.auth.admin.createUser({
      email,
      password,
      email_confirm: false,
      user_metadata: { display_name: displayName, username: username.toLowerCase() },
    });
    if (error) return res.status(400).json({ error: error.message });
    const token = signJwt({ sub: data.user.id, email, username: username.toLowerCase(), role: 'user' });
    runtimeStore.recordAudit({ actorId: data.user.id, actorRole: 'user', action: 'auth.register', resourceType: 'user', resourceId: data.user.id });
    return res.status(201).json({
      user: { id: data.user.id, email, username: username.toLowerCase(), displayName, role: 'user' },
      token,
      emailVerificationRequired: true,
    });
  }

  // Ephemeral dev mode when Supabase is not configured yet
  const lowerEmail = email.toLowerCase();
  for (const u of runtimeStore.users.values()) {
    if (u.email === lowerEmail || u.username === username.toLowerCase()) {
      return res.status(409).json({ error: 'Email or username already registered' });
    }
  }
  const user = {
    id: crypto.randomUUID(),
    email: lowerEmail,
    username: username.toLowerCase(),
    displayName,
    bio: 'متاح على Zenith Messenger',
    role: 'user',
    isBanned: false,
    passwordHash: hashPassword(password),
    createdAt: new Date().toISOString(),
  };
  runtimeStore.users.set(user.id, user);
  const token = signJwt({ sub: user.id, email: user.email, username: user.username, role: user.role });
  runtimeStore.recordAudit({ actorId: user.id, actorRole: 'user', action: 'auth.register', resourceType: 'user', resourceId: user.id });

  return res.status(201).json({
    user: { id: user.id, email: user.email, username: user.username, displayName: user.displayName, role: user.role },
    token,
    mode: 'local_ephemeral',
  });
});

router.post('/login', async (req, res) => {
  const parsed = loginSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'Invalid credentials payload' });
  const { email, password } = parsed.data;

  if (supabaseAnon) {
    const { data, error } = await supabaseAnon.auth.signInWithPassword({ email, password });
    if (error || !data.user) return res.status(401).json({ error: error?.message || 'Invalid credentials' });
    return res.json({
      user: { id: data.user.id, email: data.user.email, role: 'user' },
      token: data.session.access_token,
      refreshToken: data.session.refresh_token,
    });
  }

  const lowerEmail = email.toLowerCase();
  const user = [...runtimeStore.users.values()].find((u) => u.email === lowerEmail);
  if (!user || !verifyPassword(password, user.passwordHash)) {
    return res.status(401).json({ error: 'Invalid email or password' });
  }
  if (user.isBanned) {
    return res.status(403).json({ error: 'This account is suspended' });
  }
  const token = signJwt({ sub: user.id, email: user.email, username: user.username, role: user.role });
  return res.json({
    user: { id: user.id, email: user.email, username: user.username, displayName: user.displayName, role: user.role },
    token,
    mode: 'local_ephemeral',
  });
});

router.get('/me', requireAuth, (req, res) => {
  return res.json({ user: req.user });
});

router.post('/logout', requireAuth, (req, res) => {
  runtimeStore.recordAudit({ actorId: req.user.id, actorRole: req.user.role, action: 'auth.logout', resourceType: 'session' });
  return res.json({ ok: true });
});

export default router;
