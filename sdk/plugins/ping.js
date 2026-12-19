const handler = {
  command: ['ping', 'test'],
  aliases: ['speed'],
  category: 'general',
  description: 'اختبار الاتصال وزمن الاستجابة',
  cooldown: 2,

  async execute(m) {
    const start = Date.now();
    await m.reply(`Pong! ⚡ (${Date.now() - start}ms)`);
  },
};

export default handler;
