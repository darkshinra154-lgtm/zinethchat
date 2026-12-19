const handler = {
  command: ['info', 'status'],
  category: 'general',
  description: 'عرض معلومات البوت والنظام',
  cooldown: 5,

  async execute(m, { conn }) {
    const uptime = Math.floor(process.uptime());
    await m.reply(
      `🤖 Zenith Bot\n• الخادم: ${conn.serverUrl}\n• وقت التشغيل: ${uptime}s\n• إصدار Node.js: ${process.version}`
    );
  },
};

export default handler;
