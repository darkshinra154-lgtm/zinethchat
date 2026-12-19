export class ZenithMessage {
  constructor(raw, conn, context = {}) {
    this.raw = raw;
    this.conn = conn;
    this.id = raw.id;
    this.chat = raw.conversationId || raw.chat;
    this.sender = raw.senderId || raw.sender;
    this.text = raw.body || raw.text || '';
    this.body = this.text;
    this.type = raw.type || 'text';
    this.metadata = raw.metadata || {};
    this.isGroup = Boolean(raw.isGroup || context.isGroup);
    this.isOwner = Boolean(context.isOwner);
    this.isAdmin = Boolean(context.isAdmin);
    this.quoted = raw.replyTo || (raw.replyToId ? { id: raw.replyToId } : null);
    this.mentionedJid = Array.isArray(raw.metadata?.mentions) ? raw.metadata.mentions : [];
    this.createdAt = raw.createdAt || new Date().toISOString();
  }

  async reply(content, extra = {}) {
    const payload = typeof content === 'string' ? { text: content, ...extra } : content;
    return this.conn.sendMessage(this.chat, {
      ...payload,
      replyToId: this.id,
    });
  }

  async react(emoji) {
    return this.conn.sendReaction(this.id, emoji);
  }

  async edit(newText) {
    return this.conn.editMessage(this.id, newText);
  }

  async delete() {
    return this.conn.deleteMessage(this.id);
  }

  async forward(targetChatId) {
    return this.conn.forwardMessage(targetChatId, this);
  }

  async download() {
    const url = this.metadata?.url || this.metadata?.mediaUrl;
    if (!url) throw new Error('This message does not contain downloadable media');
    return this.conn.downloadMedia(url);
  }
}
