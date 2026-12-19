import pino from 'pino';
import { config } from './config.js';

export const logger = pino({
  level: config.env === 'production' ? 'info' : 'debug',
  redact: {
    paths: [
      'req.headers.authorization',
      'password',
      'token',
      'botToken',
      'serviceRoleKey',
      'passcode',
    ],
    censor: '[REDACTED]',
  },
});
