import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

export class PluginLoader {
  constructor(pluginsDir, options = {}) {
    this.pluginsDir = path.resolve(pluginsDir);
    this.prefix = options.prefix || '!';
    this.plugins = new Map();
    this.commands = new Map();
    this.cooldowns = new Map();
  }

  async loadAll() {
    this.plugins.clear();
    this.commands.clear();
    if (!fs.existsSync(this.pluginsDir)) return [];

    const files = fs.readdirSync(this.pluginsDir).filter((f) => f.endsWith('.js'));
    const loaded = [];
    for (const file of files) {
      try {
        const plugin = await this.loadFile(path.join(this.pluginsDir, file));
        if (plugin) loaded.push(plugin);
      } catch (err) {
        console.error(`[PluginLoader] Failed to load ${file}:`, err.message);
      }
    }
    return loaded;
  }

  async loadFile(filePath) {
    const resolved = path.resolve(filePath);
    if (!resolved.startsWith(this.pluginsDir + path.sep)) {
      throw new Error('Plugin path escapes configured plugins directory');
    }
    const url = `${pathToFileURL(resolved).href}?t=${Date.now()}`;
    const mod = await import(url);
    const handler = mod.default;
    if (!handler || typeof handler.execute !== 'function') return null;

    const commands = [
      ...(Array.isArray(handler.command) ? handler.command : handler.command ? [handler.command] : []),
      ...(Array.isArray(handler.aliases) ? handler.aliases : []),
    ].map((c) => String(c).toLowerCase());

    // Prevent command collisions
    for (const cmd of commands) {
      if (this.commands.has(cmd)) {
        throw new Error(`Command conflict detected for "${cmd}" in ${path.basename(resolved)}`);
      }
    }

    const meta = {
      id: path.basename(resolved, '.js'),
      file: resolved,
      commands,
      category: handler.category || 'general',
      description: handler.description || '',
      cooldown: Number(handler.cooldown || 0),
      ownerOnly: Boolean(handler.ownerOnly),
      adminOnly: Boolean(handler.adminOnly),
      groupOnly: Boolean(handler.groupOnly),
      privateOnly: Boolean(handler.privateOnly),
      enabled: true,
      handler,
    };

    this.plugins.set(meta.id, meta);
    for (const cmd of commands) this.commands.set(cmd, meta);
    return meta;
  }

  async dispatch(m, conn) {
    const text = (m.text || '').trim();
    if (!text.startsWith(this.prefix)) return false;
    const withoutPrefix = text.slice(this.prefix.length).trim();
    const parts = withoutPrefix.split(/\s+/);
    const command = (parts.shift() || '').toLowerCase();
    const args = parts;
    const plugin = this.commands.get(command);
    if (!plugin || !plugin.enabled) return false;

    // Permission checks
    if (plugin.ownerOnly && !m.isOwner) {
      await m.reply('هذا الأمر مخصص لمالك البوت فقط.');
      return true;
    }
    if (plugin.adminOnly && !m.isAdmin && !m.isOwner) {
      await m.reply('هذا الأمر مخصص للمشرفين فقط.');
      return true;
    }
    if (plugin.groupOnly && !m.isGroup) {
      await m.reply('هذا الأمر يعمل داخل المجموعات فقط.');
      return true;
    }
    if (plugin.privateOnly && m.isGroup) {
      await m.reply('هذا الأمر يعمل في المحادثات الخاصة فقط.');
      return true;
    }

    // Cooldown enforcement
    if (plugin.cooldown > 0) {
      const key = `${plugin.id}:${m.sender}`;
      const last = this.cooldowns.get(key) || 0;
      const elapsed = Date.now() - last;
      if (elapsed < plugin.cooldown * 1000) {
        return true;
      }
      this.cooldowns.set(key, Date.now());
    }

    const ctx = { conn, args, usedPrefix: this.prefix, command };
    try {
      if (typeof plugin.handler.before === 'function') await plugin.handler.before(m, ctx);
      await plugin.handler.execute(m, ctx);
      if (typeof plugin.handler.after === 'function') await plugin.handler.after(m, ctx);
    } catch (err) {
      console.error(`[PluginLoader] Error executing ${command}:`, err.message);
      await m.reply('حدث خطأ أثناء تنفيذ الأمر.');
    }
    return true;
  }
}
