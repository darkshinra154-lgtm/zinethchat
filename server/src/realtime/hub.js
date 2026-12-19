import { WebSocketServer } from 'ws';
import { verifyJwt, sha256 } from '../security/crypto.js';
import { runtimeStore } from '../database/runtimeStore.js';
import { logger } from '../core/logger.js';
import { config } from '../core/config.js';

export class RealtimeHub {
  constructor() {
    this.wss = null;
    this.clients = new Map(); // userId -> Set<WebSocket>
    this.botSockets = new Map(); // botId -> WebSocket
  }

  attach(httpServer) {
    this.wss = new WebSocketServer({ server: httpServer, path: '/ws' });

    this.wss.on('connection', (ws, req) => {
      const url = new URL(req.url || '/ws', config.appBaseUrl);
      const token = url.searchParams.get('token') || '';
      const identity = this.authenticateToken(token);

      if (!identity) {
        ws.close(4001, 'Unauthorized');
        return;
      }

      ws.identity = identity;
      ws.isAlive = true;

      if (identity.role === 'bot' && identity.botId) {
        this.botSockets.set(identity.botId, ws);
        const bot = runtimeStore.bots.get(identity.botId);
        if (bot) {
          bot.status = 'running';
          bot.last_heartbeat_at = new Date().toISOString();
        }
      } else {
        if (!this.clients.has(identity.id)) this.clients.set(identity.id, new Set());
        this.clients.get(identity.id).add(ws);
      }

      this.sendJson(ws, {
        event: 'connected',
        data: {
          userId: identity.id,
          role: identity.role,
          serverTime: new Date().toISOString(),
          webrtcIceServers: this.getIceServers(),
        },
      });

      ws.on('pong', () => {
        ws.isAlive = true;
      });

      ws.on('message', (raw) => {
        try {
          const payload = JSON.parse(raw.toString('utf8'));
          this.handleClientEvent(ws, payload);
        } catch {
          this.sendJson(ws, { event: 'error', data: { message: 'Invalid JSON frame' } });
        }
      });

      ws.on('close', () => {
        if (identity.role === 'bot' && identity.botId) {
          this.botSockets.delete(identity.botId);
          const bot = runtimeStore.bots.get(identity.botId);
          if (bot && bot.status === 'running') bot.status = 'stopped';
        } else {
          const set = this.clients.get(identity.id);
          if (set) {
            set.delete(ws);
            if (set.size === 0) this.clients.delete(identity.id);
          }
        }
      });
    });

    const interval = setInterval(() => {
      for (const ws of this.wss.clients) {
        if (!ws.isAlive) {
          ws.terminate();
          continue;
        }
        ws.isAlive = false;
        ws.ping();
      }
    }, 30000);

    this.wss.on('close', () => clearInterval(interval));
    logger.info('WebSocket Realtime & WebRTC Signaling hub attached at /ws');
  }

  authenticateToken(token) {
    if (!token) return null;
    const jwt = verifyJwt(token);
    if (jwt?.sub) return { id: jwt.sub, role: jwt.role || 'user', username: jwt.username };

    const hash = sha256(token);
    for (const bot of runtimeStore.bots.values()) {
      if (bot.token_hash === hash && bot.status !== 'isolated') {
        return { id: bot.id, botId: bot.id, role: 'bot', username: bot.username };
      }
    }
    return null;
  }

  getIceServers() {
    const servers = config.webrtc.stunUrls.map((url) => ({ urls: url }));
    if (config.webrtc.turnUrl) {
      servers.push({
        urls: config.webrtc.turnUrl,
        username: config.webrtc.turnUsername,
        credential: config.webrtc.turnCredential,
      });
    }
    return servers;
  }

  handleClientEvent(ws, payload) {
    const { event, data = {} } = payload || {};
    const sender = ws.identity;

    switch (event) {
      case 'ping':
        this.sendJson(ws, { event: 'pong', data: { t: Date.now() } });
        break;
      case 'typing':
        this.broadcastToConversation(data.conversationId, 'typing', {
          conversationId: data.conversationId,
          userId: sender.id,
          username: sender.username,
          isTyping: Boolean(data.isTyping),
        }, sender.id);
        break;
      case 'webrtc.offer':
      case 'webrtc.answer':
      case 'webrtc.ice_candidate':
      case 'call.invite':
      case 'call.accept':
      case 'call.decline':
      case 'call.end':
        if (data.targetUserId) {
          this.sendToUser(data.targetUserId, event, {
            ...data,
            fromUserId: sender.id,
            timestamp: new Date().toISOString(),
          });
        }
        break;
      default:
        break;
    }
  }

  sendJson(ws, obj) {
    if (ws.readyState === 1) {
      ws.send(JSON.stringify(obj));
    }
  }

  sendToUser(userId, event, data) {
    const sockets = this.clients.get(userId);
    if (!sockets) return;
    for (const ws of sockets) this.sendJson(ws, { event, data });
  }

  broadcastToBots(event, data) {
    for (const ws of this.botSockets.values()) {
      this.sendJson(ws, { event, data });
    }
  }

  broadcastToConversation(_conversationId, event, data, excludeUserId = null) {
    for (const [uid, sockets] of this.clients.entries()) {
      if (uid === excludeUserId) continue;
      for (const ws of sockets) this.sendJson(ws, { event, data });
    }
    this.broadcastToBots(event, data);
  }

  getStats() {
    let userConnections = 0;
    for (const set of this.clients.values()) userConnections += set.size;
    return {
      onlineUsers: this.clients.size,
      userConnections,
      connectedBots: this.botSockets.size,
    };
  }
}

export const realtimeHub = new RealtimeHub();
