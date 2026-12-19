import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { ZenithClient, PluginLoader, Events } from '../index.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const token = process.env.BOT_TOKEN;

if (!token) {
  console.error('Set BOT_TOKEN in .env (create a bot in the Admin Dashboard first).');
  process.exit(1);
}

const conn = new ZenithClient({
  token,
  serverUrl: process.env.ZENITH_SERVER_URL || 'http://localhost:3000',
  prefix: process.env.BOT_PREFIX || '!',
});

const loader = new PluginLoader(path.resolve(__dirname, '../plugins'), { prefix: conn.prefix });
await loader.loadAll();

conn.on(Events.CONNECTED, () => {
  console.log('✅ Zenith Bot connected. Loaded plugins:', [...loader.plugins.keys()].join(', '));
});

conn.on(Events.MESSAGE, async (m) => {
  await loader.dispatch(m, conn);
});

await conn.connect();
