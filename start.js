import { spawn } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const mode = process.argv[2] || 'all';

function launch(label, cmd, args, cwd) {
  const child = spawn(cmd, args, { cwd, stdio: 'inherit', shell: false });
  child.on('exit', (code) => {
    console.log(`[${label}] exited with code ${code}`);
  });
  return child;
}

const processes = [];

if (mode === 'all' || mode === '--dashboard-only' || mode === 'server') {
  console.log('🚀 Starting Zenith Messenger Server & Web Dashboard...');
  processes.push(launch('SERVER', process.execPath, ['server.js'], path.join(__dirname, 'server')));
}

if (mode === 'all' && process.env.BOT_TOKEN) {
  console.log('🤖 Starting Zenith SDK Bot Runner...');
  processes.push(launch('BOT', process.execPath, ['examples/basic-bot.js'], path.join(__dirname, 'sdk')));
} else if (mode === 'all') {
  console.log('ℹ️  BOT_TOKEN not set; skipping automatic bot start. Configure BOT_TOKEN in .env to run bots.');
}

process.on('SIGINT', () => {
  for (const p of processes) p.kill('SIGINT');
  process.exit(0);
});
