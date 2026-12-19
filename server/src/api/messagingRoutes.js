import crypto from 'node:crypto';
import { Router } from 'express';
import { z } from 'zod';
import { requireAuth } from '../middleware/auth.js';
import { runtimeStore } from '../database/runtimeStore.js';
import { realtimeHub } from '../realtime/hub.js';

const router = Router();
router.use(requireAuth);

const createConversationSchema = z.object({
  type: z.enum(['direct', 'group', 'channel', 'community_announcement']).default('direct'),
  title: z.string().min(1).max(120),
  description: z.string().max(500).optional().default(''),
});

const sendMessageSchema = z.object({
  conversationId: z.string().min(1),
  clientTempId: z.string().optional(),
  type: z.enum([
    'text', 'image', 'video', 'file', 'document', 'audio', 'voice',
    'sticker', 'gif', 'location', 'contact', 'interactive', 'poll', 'system',
  ]).default('text'),
  body: z.string().max(8000).default(''),
  replyToId: z.string().nullable().optional(),
  metadata: z.record(z.unknown()).optional().default({}),
});

router.get('/conversations', (req, res) => {
  const list = [...runtimeStore.conversations.values()].sort(
    (a, b) => new Date(b.lastMessageAt).getTime() - new Date(a.lastMessageAt).getTime()
  );
  return res.json({ conversations: list });
});

router.post('/conversations', (req, res) => {
  const parsed = createConversationSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'Invalid conversation data' });

  const conv = {
    id: crypto.randomUUID(),
    ...parsed.data,
    createdBy: req.user.id,
    lastMessagePreview: '',
    lastMessageAt: new Date().toISOString(),
    createdAt: new Date().toISOString(),
  };
  runtimeStore.conversations.set(conv.id, conv);
  runtimeStore.messages.set(conv.id, []);
  return res.status(201).json({ conversation: conv });
});

router.get('/conversations/:id/messages', (req, res) => {
  const convId = req.params.id;
  const limit = Math.min(Number(req.query.limit || 50), 200);
  const msgs = runtimeStore.messages.get(convId) || [];
  return res.json({ messages: msgs.slice(-limit) });
});

router.post('/messages', (req, res) => {
  const parsed = sendMessageSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: 'Invalid message payload', details: parsed.error.flatten() });
  }
  const { conversationId, clientTempId, type, body, replyToId, metadata } = parsed.data;
  if (!runtimeStore.messages.has(conversationId)) {
    runtimeStore.messages.set(conversationId, []);
  }
  const list = runtimeStore.messages.get(conversationId);

  // Deduplication via clientTempId
  if (clientTempId) {
    const existing = list.find((m) => m.clientTempId === clientTempId);
    if (existing) return res.json({ message: existing, deduplicated: true });
  }

  const msg = {
    id: crypto.randomUUID(),
    clientTempId: clientTempId || null,
    conversationId,
    senderId: req.user.id,
    senderUsername: req.user.username || req.user.role,
    type,
    body,
    replyToId: replyToId || null,
    metadata,
    status: 'delivered',
    reactions: [],
    isEdited: false,
    isPinned: false,
    deletedForEveryone: false,
    createdAt: new Date().toISOString(),
  };
  list.push(msg);

  const conv = runtimeStore.conversations.get(conversationId);
  if (conv) {
    conv.lastMessagePreview = type === 'text' ? body.slice(0, 120) : `[${type}]`;
    conv.lastMessageAt = msg.createdAt;
  }

  realtimeHub.broadcastToConversation(conversationId, 'message.upsert', msg);
  return res.status(201).json({ message: msg });
});

router.patch('/messages/:id', (req, res) => {
  const { body } = req.body || {};
  if (typeof body !== 'string' || !body.trim()) {
    return res.status(400).json({ error: 'Message body required' });
  }
  for (const [convId, list] of runtimeStore.messages.entries()) {
    const msg = list.find((m) => m.id === req.params.id);
    if (msg) {
      if (msg.senderId !== req.user.id && req.user.role !== 'admin' && req.user.role !== 'owner') {
        return res.status(403).json({ error: 'Cannot edit another user message' });
      }
      msg.body = body.trim().slice(0, 8000);
      msg.isEdited = true;
      msg.editedAt = new Date().toISOString();
      realtimeHub.broadcastToConversation(convId, 'message.update', msg);
      return res.json({ message: msg });
    }
  }
  return res.status(404).json({ error: 'Message not found' });
});

router.delete('/messages/:id', (req, res) => {
  for (const [convId, list] of runtimeStore.messages.entries()) {
    const msg = list.find((m) => m.id === req.params.id);
    if (msg) {
      if (msg.senderId !== req.user.id && req.user.role !== 'admin' && req.user.role !== 'owner') {
        return res.status(403).json({ error: 'Cannot delete another user message' });
      }
      msg.deletedForEveryone = true;
      msg.body = '';
      realtimeHub.broadcastToConversation(convId, 'message.delete', { id: msg.id, conversationId: convId });
      return res.json({ ok: true, message: msg });
    }
  }
  return res.status(404).json({ error: 'Message not found' });
});

router.post('/messages/:id/reactions', (req, res) => {
  const { emoji } = req.body || {};
  if (typeof emoji !== 'string' || emoji.length < 1 || emoji.length > 16) {
    return res.status(400).json({ error: 'Valid emoji required' });
  }
  for (const [convId, list] of runtimeStore.messages.entries()) {
    const msg = list.find((m) => m.id === req.params.id);
    if (msg) {
      msg.reactions = msg.reactions.filter((r) => r.userId !== req.user.id);
      msg.reactions.push({ userId: req.user.id, emoji });
      realtimeHub.broadcastToConversation(convId, 'message.update', msg);
      return res.json({ message: msg });
    }
  }
  return res.status(404).json({ error: 'Message not found' });
});

// Unified search respecting basic query bounds
router.get('/search', (req, res) => {
  const q = String(req.query.q || '').trim().toLowerCase();
  if (!q) return res.json({ messages: [], conversations: [], channels: [] });

  const matchedConvs = [...runtimeStore.conversations.values()].filter((c) =>
    (c.title || '').toLowerCase().includes(q)
  );
  const matchedMessages = [];
  for (const list of runtimeStore.messages.values()) {
    for (const m of list) {
      if (!m.deletedForEveryone && (m.body || '').toLowerCase().includes(q)) {
        matchedMessages.push(m);
        if (matchedMessages.length >= 50) break;
      }
    }
  }
  const matchedChannels = [...runtimeStore.channels.values()].filter(
    (ch) => ch.name.toLowerCase().includes(q) || ch.handle.toLowerCase().includes(q)
  );
  return res.json({
    conversations: matchedConvs,
    messages: matchedMessages,
    channels: matchedChannels,
  });
});

export default router;
