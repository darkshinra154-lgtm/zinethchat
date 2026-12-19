import { EventEmitter } from 'node:events';
import WebSocket from 'ws';
import { ZenithMessage } from './Message.js';
import { Events } from './Events.js';

export class ZenithClient extends EventEmitter {
  constructor(options = {}) {
    super();
    this.token = options.token || process.env.BOT_TOKEN || '';
    this.serverUrl = (options.serverUrl || process.env.ZENITH_SERVER_URL || 'http://localhost:3000').replace(/\/$/, '');
    this.wsUrl = options.wsUrl || this.serverUrl.replace(/^http/, 'ws') + '/ws';
    this.prefix = options.prefix || process.env.BOT_PREFIX || '!';
    this.reconnectDelayMs = options.reconnectDelayMs || 3000;
    this.autoReconnect = options.autoReconnect !== false;
    this.ws = null;
    this.connected = false;
    this._closing = false;
  }

  async connect() {
    if (!this.token) {
      throw new Error('ZenithClient requires a valid bot or user token.');
    }
    this._closing = false;
    return new Promise((resolve, reject) => {
      const ws = new WebSocket(`${this.wsUrl}?token=${encodeURIComponent(this.token)}`);
      this.ws = ws;

      const onErrorOnce = (err) => {
        if (!this.connected) reject(err);
        this.emit(Events.ERROR, err);
      };
      ws.once('error', onErrorOnce);

      ws.on('open', () => {
        ws.off('error', onErrorOnce);
        ws.on('error', (err) => this.emit(Events.ERROR, err));
      });

      ws.on('message', (buffer) => {
        let packet;
        try {
          packet = JSON.parse(buffer.toString('utf8'));
        } catch {
          return;
        }
        const { event, data } = packet;
        if (event === Events.CONNECTED) {
          this.connected = true;
          this.emit(Events.CONNECTED, data);
          resolve(this);
        } else if (event === Events.MESSAGE_UPSERT) {
          const msg = new ZenithMessage(data, this);
          this.emit(Events.MESSAGE_UPSERT, msg);
          this.emit(Events.MESSAGE, msg);
        } else if (event) {
          this.emit(event, data);
        }
      });

      ws.on('close', (code, reason) => {
        this.connected = false;
        this.emit(Events.DISCONNECTED, { code, reason: reason?.toString() || '' });
        if (!this._closing && this.autoReconnect) {
          setTimeout(() => this.connect().catch((e) => this.emit(Events.ERROR, e)), this.reconnectDelayMs);
        }
      });
    });
  }

  disconnect() {
    this._closing = true;
    if (this.ws) this.ws.close(1000, 'Client closed');
  }

  async _request(method, endpoint, body = undefined) {
    const res = await fetch(`${this.serverUrl}${endpoint}`, {
      method,
      headers: {
        Authorization: `Bearer ${this.token}`,
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || `Request failed with status ${res.status}`);
    }
    return data;
  }

  async sendMessage(chatId, payload) {
    const type = payload.type || (payload.image ? 'image' : payload.video ? 'video' : payload.audio ? 'audio' : payload.document ? 'document' : payload.sticker ? 'sticker' : payload.location ? 'location' : payload.poll ? 'poll' : 'text');
    const body = payload.text ?? payload.caption ?? '';
    const metadata = { ...payload };
    delete metadata.text;
    delete metadata.type;
    delete metadata.replyToId;

    return this._request('POST', '/api/messages', {
      conversationId: chatId,
      type,
      body,
      replyToId: payload.replyToId || null,
      metadata,
    });
  }

  sendText(chatId, text, replyToId = null) {
    return this.sendMessage(chatId, { type: 'text', text, replyToId });
  }
  sendImage(chatId, url, caption = '') {
    return this.sendMessage(chatId, { type: 'image', image: url, caption });
  }
  sendVideo(chatId, url, caption = '') {
    return this.sendMessage(chatId, { type: 'video', video: url, caption });
  }
  sendAudio(chatId, url, ptt = false) {
    return this.sendMessage(chatId, { type: ptt ? 'voice' : 'audio', audio: url, ptt });
  }
  sendDocument(chatId, url, fileName = 'document') {
    return this.sendMessage(chatId, { type: 'document', document: url, fileName });
  }
  sendSticker(chatId, url) {
    return this.sendMessage(chatId, { type: 'sticker', sticker: url });
  }
  sendLocation(chatId, latitude, longitude, label = '') {
    return this.sendMessage(chatId, { type: 'location', location: { latitude, longitude, label } });
  }
  sendContact(chatId, displayName, username) {
    return this.sendMessage(chatId, { type: 'contact', contact: { displayName, username } });
  }
  sendPoll(chatId, question, options, allowMultiple = false) {
    return this.sendMessage(chatId, { type: 'poll', text: question, poll: { question, options, allowMultiple } });
  }
  sendButtons(chatId, text, buttons = []) {
    return this.sendMessage(chatId, { type: 'interactive', text, buttons });
  }
  sendReaction(messageId, emoji) {
    return this._request('POST', `/api/messages/${encodeURIComponent(messageId)}/reactions`, { emoji });
  }
  editMessage(messageId, body) {
    return this._request('PATCH', `/api/messages/${encodeURIComponent(messageId)}`, { body });
  }
  deleteMessage(messageId) {
    return this._request('DELETE', `/api/messages/${encodeURIComponent(messageId)}`);
  }
  forwardMessage(targetChatId, message) {
    return this.sendMessage(targetChatId, {
      type: message.type,
      text: message.text,
      forwardedFromId: message.id,
    });
  }
  getMessages(chatId, limit = 50) {
    return this._request('GET', `/api/conversations/${encodeURIComponent(chatId)}/messages?limit=${limit}`);
  }
  getChats() {
    return this._request('GET', '/api/conversations');
  }
  getChat(chatId) {
    return this.getChats().then((r) => (r.conversations || []).find((c) => c.id === chatId) || null);
  }
  createGroup(title, description = '') {
    return this._request('POST', '/api/conversations', { type: 'group', title, description });
  }
  async downloadMedia(url) {
    const target = url.startsWith('http') ? url : `${this.serverUrl}${url}`;
    const res = await fetch(target, { headers: { Authorization: `Bearer ${this.token}` } });
    if (!res.ok) throw new Error(`Media download failed: ${res.status}`);
    return Buffer.from(await res.arrayBuffer());
  }
}
