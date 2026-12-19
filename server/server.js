import http from 'node:http';
import { createApp } from './src/app.js';
import { config } from './src/core/config.js';
import { logger } from './src/core/logger.js';
import { realtimeHub } from './src/realtime/hub.js';

const app = createApp();
const server = http.createServer(app);
realtimeHub.attach(server);

server.listen(config.port, config.host, () => {
  logger.info(
    {
      host: config.host,
      port: config.port,
      dashboard: `http://localhost:${config.port}/dashboard`,
      supabaseConfigured: config.supabase.isConfigured,
    },
    'Zenith Messenger Server is running'
  );
  if (config.security.usingEphemeralJwtSecret) {
    logger.warn('JWT_SECRET is unset; using an ephemeral in-memory secret for this session.');
  }
});

process.on('SIGINT', () => {
  logger.info('Shutting down Zenith Messenger Server...');
  server.close(() => process.exit(0));
});
