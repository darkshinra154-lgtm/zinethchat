import fs from 'node:fs';
import express from 'express';
import helmet from 'helmet';
import cors from 'cors';
import rateLimit from 'express-rate-limit';
import { config } from './core/config.js';
import authRoutes from './api/authRoutes.js';
import messagingRoutes from './api/messagingRoutes.js';
import adminAndMediaRoutes from './api/adminAndMediaRoutes.js';

export function createApp() {
  const app = express();
  app.disable('x-powered-by');
  app.use(helmet({ contentSecurityPolicy: false }));

  // Strict origin allowlist — never wildcard CORS on authenticated APIs
  app.use(
    cors({
      origin(origin, callback) {
        if (!origin) return callback(null, true);
        if (config.corsAllowedOrigins.includes(origin)) return callback(null, true);
        return callback(new Error('Origin not allowed by CORS policy'));
      },
      credentials: true,
    })
  );

  app.use(
    rateLimit({
      windowMs: 60 * 1000,
      max: 180,
      standardHeaders: true,
      legacyHeaders: false,
    })
  );

  app.use(express.json({ limit: '2mb' }));

  app.get('/health', (_req, res) => {
    res.json({
      ok: true,
      service: 'zenith-messenger-server',
      version: '1.0.0',
      supabaseConfigured: config.supabase.isConfigured,
      ephemeralJwtSecret: config.security.usingEphemeralJwtSecret,
      timestamp: new Date().toISOString(),
    });
  });

  app.use('/api/auth', authRoutes);
  app.use('/api', messagingRoutes);
  app.use('/api', adminAndMediaRoutes);

  // Serve Web Admin Dashboard statically at /dashboard
  if (fs.existsSync(config.paths.dashboardDir)) {
    app.use('/dashboard', express.static(config.paths.dashboardDir));
    app.get('/', (_req, res) => res.redirect('/dashboard'));
  }

  app.use((err, _req, res, _next) => {
    res.status(err.status || 400).json({ error: err.message || 'Request failed' });
  });

  return app;
}
