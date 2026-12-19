(() => {
  // Security: Keep Bearer JWT strictly in JS memory — never store in localStorage/sessionStorage
  let authToken = null;
  let lang = 'ar';
  let activeTab = 'overview';
  let requiresInitialSetup = false;

  const I18N = {
    ar: {
      subtitle: 'لوحة تحكم المدير والمالك',
      setupSubtitle: 'إعداد أولي: أنشئ رمز مرور المالك لقفل اللوحة',
      passcode: 'رمز مرور المدير',
      login: 'تسجيل الدخول',
      claim: 'تفعيل لوحة التحكم',
      connected: 'متصل بالخادم',
      refresh: 'تحديث',
      logout: 'خروج',
      otherLang: 'English',
      tabs: [
        ['overview', 'نظرة عامة'],
        ['users', 'المستخدمون'],
        ['bots', 'إدارة البوتات'],
        ['api_keys', 'مفاتيح API'],
        ['plugins', 'الإضافات'],
        ['reports', 'البلاغات'],
        ['logs', 'سجل التدقيق'],
        ['settings', 'إعدادات النظام'],
      ],
      createBot: 'إنشاء بوت جديد',
      createKey: 'توليد مفتاح API',
      empty: 'لا توجد سجلات بعد.',
      saveOnce: 'احفظ هذا الرمز الآن — لن يظهر مرة أخرى:',
    },
    en: {
      subtitle: 'Administrator & Owner Console',
      setupSubtitle: 'First-run setup: create your owner passcode to lock the console',
      passcode: 'Admin Passcode',
      login: 'Sign in',
      claim: 'Activate Console',
      connected: 'Server Online',
      refresh: 'Refresh',
      logout: 'Sign out',
      otherLang: 'العربية',
      tabs: [
        ['overview', 'Overview'],
        ['users', 'Users'],
        ['bots', 'Bots Manager'],
        ['api_keys', 'API Keys'],
        ['plugins', 'Plugins'],
        ['reports', 'Reports'],
        ['logs', 'Audit Logs'],
        ['settings', 'Settings'],
      ],
      createBot: 'Create Bot',
      createKey: 'Generate API Key',
      empty: 'No records yet.',
      saveOnce: 'Copy this secret now — it will not be shown again:',
    },
  };

  const t = (key) => I18N[lang][key] || key;
  const $ = (id) => document.getElementById(id);

  function el(tag, props = {}, children = []) {
    const node = document.createElement(tag);
    Object.entries(props).forEach(([k, v]) => {
      if (k === 'className') node.className = v;
      else if (k === 'textContent') node.textContent = v;
      else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2).toLowerCase(), v);
      else node.setAttribute(k, String(v));
    });
    for (const ch of children) {
      if (ch == null) continue;
      node.appendChild(typeof ch === 'string' ? document.createTextNode(ch) : ch);
    }
    return node;
  }

  async function api(path, options = {}) {
    const res = await fetch(path, {
      ...options,
      headers: {
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...(authToken ? { Authorization: `Bearer ${authToken}` } : {}),
        ...(options.headers || {}),
      },
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || `HTTP ${res.status}`);
    return data;
  }

  function applyLang() {
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === 'ar' ? 'rtl' : 'ltr';
    $('lang-toggle').textContent = t('otherLang');
    $('lang-toggle-auth').textContent = t('otherLang');
    $('auth-subtitle').textContent = requiresInitialSetup ? t('setupSubtitle') : t('subtitle');
    $('passcode-label').textContent = t('passcode');
    $('auth-submit').textContent = requiresInitialSetup ? t('claim') : t('login');
    $('conn-badge').textContent = t('connected');
    $('refresh-btn').textContent = t('refresh');
    $('logout-btn').textContent = t('logout');
    renderNav();
    if (authToken) renderTab();
  }

  function renderNav() {
    const nav = $('nav-list');
    nav.replaceChildren();
    for (const [id, label] of t('tabs')) {
      const btn = el('button', {
        type: 'button',
        className: `nav-btn ${activeTab === id ? 'active' : ''}`,
        textContent: label,
        onClick: () => {
          activeTab = id;
          renderNav();
          renderTab();
        },
      });
      nav.appendChild(btn);
    }
  }

  function buildTable(headers, rows) {
    if (!rows.length) return el('p', { className: 'muted', textContent: t('empty') });
    const table = el('table', {}, [
      el('thead', {}, [el('tr', {}, headers.map((h) => el('th', { textContent: h })))]),
      el('tbody', {}, rows.map((cells) => el('tr', {}, cells.map((c) => el('td', {}, [c]))))),
    ]);
    return el('div', { className: 'table-wrap' }, [table]);
  }

  async function renderTab() {
    const area = $('content-area');
    const tabMeta = t('tabs').find(([id]) => id === activeTab);
    $('page-title').textContent = tabMeta ? tabMeta[1] : '';
    area.replaceChildren(el('p', { className: 'muted', textContent: '...' }));

    try {
      if (activeTab === 'overview') {
        const data = await api('/api/admin/overview');
        const s = data.stats;
        const grid = el('div', { className: 'stats-grid' }, [
          ['Users', s.users],
          ['Conversations', s.conversations],
          ['Messages', s.messages],
          ['Bots', s.bots],
          ['Open Reports', s.openReports],
          ['Online WS', s.realtime.onlineUsers],
          ['Memory (MB)', s.memoryMb],
          ['Uptime (s)', s.uptimeSeconds],
        ].map(([label, val]) =>
          el('div', { className: 'card' }, [
            el('div', { className: 'muted', textContent: label }),
            el('div', { className: 'stat-value', textContent: String(val) }),
          ])
        ));
        const info = el('div', { className: 'card' }, [
          el('strong', { textContent: 'Supabase Status: ' }),
          el('span', {
            className: 'muted',
            textContent: s.supabaseConfigured ? 'Connected' : 'Local Runtime Mode (Configure SUPABASE_URL & SUPABASE_SERVICE_ROLE_KEY in .env)',
          }),
        ]);
        area.replaceChildren(grid, info);
      } else if (activeTab === 'users') {
        const { users } = await api('/api/admin/users');
        const rows = users.map((u) => [
          u.username,
          u.email,
          u.role,
          u.isBanned ? 'Suspended' : 'Active',
          el('button', {
            type: 'button',
            className: 'btn-ghost',
            textContent: u.isBanned ? 'Unban' : 'Ban',
            onClick: async () => {
              await api(`/api/admin/users/${encodeURIComponent(u.id)}/ban`, {
                method: 'PATCH',
                body: JSON.stringify({ banned: !u.isBanned }),
              });
              renderTab();
            },
          }),
        ]);
        area.replaceChildren(el('div', { className: 'card' }, [buildTable(['Username', 'Email', 'Role', 'Status', 'Action'], rows)]));
      } else if (activeTab === 'bots') {
        const { bots } = await api('/api/admin/bots');
        const secretSlot = el('div', {});
        const nameInput = el('input', { placeholder: 'Bot Name', required: 'true' });
        const userInput = el('input', { placeholder: 'bot_username', required: 'true' });
        const form = el('form', {
          className: 'inline-form',
          onSubmit: async (e) => {
            e.preventDefault();
            const created = await api('/api/admin/bots', {
              method: 'POST',
              body: JSON.stringify({ name: nameInput.value.trim(), username: userInput.value.trim() }),
            });
            secretSlot.replaceChildren(
              el('div', { className: 'token-banner', textContent: `${t('saveOnce')} ${created.botToken}` })
            );
            nameInput.value = '';
            userInput.value = '';
            const refreshed = await api('/api/admin/bots');
            tableHolder.replaceChildren(buildBotsTable(refreshed.bots));
          },
        }, [nameInput, userInput, el('button', { type: 'submit', className: 'btn-primary', textContent: t('createBot') })]);

        const buildBotsTable = (list) =>
          buildTable(
            ['Name', 'Username', 'Status', 'Prefix', 'Actions'],
            list.map((b) => [
              b.name,
              `@${b.username}`,
              b.status,
              b.prefix,
              el('div', { style: 'display:flex;gap:6px;' }, [
                ['restart', 'Start'],
                ['stop', 'Stop'],
                ['isolate', 'Isolate'],
              ].map(([action, lbl]) =>
                el('button', {
                  type: 'button',
                  className: 'btn-ghost',
                  textContent: lbl,
                  onClick: async () => {
                    await api(`/api/admin/bots/${encodeURIComponent(b.id)}/action`, {
                      method: 'POST',
                      body: JSON.stringify({ action }),
                    });
                    renderTab();
                  },
                })
              )),
            ])
          );
        const tableHolder = el('div', {}, [buildBotsTable(bots)]);
        area.replaceChildren(el('div', { className: 'card' }, [form, secretSlot, tableHolder]));
      } else if (activeTab === 'api_keys') {
        const { apiKeys } = await api('/api/admin/api-keys');
        const secretSlot = el('div', {});
        const nameInput = el('input', { placeholder: 'Key Name', required: 'true' });
        const form = el('form', {
          className: 'inline-form',
          onSubmit: async (e) => {
            e.preventDefault();
            const created = await api('/api/admin/api-keys', {
              method: 'POST',
              body: JSON.stringify({ name: nameInput.value.trim() }),
            });
            secretSlot.replaceChildren(
              el('div', { className: 'token-banner', textContent: `${t('saveOnce')} ${created.rawKey}` })
            );
            nameInput.value = '';
            const refreshed = await api('/api/admin/api-keys');
            tableHolder.replaceChildren(buildKeyTable(refreshed.apiKeys));
          },
        }, [nameInput, el('button', { type: 'submit', className: 'btn-primary', textContent: t('createKey') })]);
        const buildKeyTable = (list) =>
          buildTable(
            ['Name', 'Prefix', 'Status', 'Action'],
            list.map((k) => [
              k.name,
              k.key_prefix,
              k.is_revoked ? 'Revoked' : 'Active',
              k.is_revoked
                ? '-'
                : el('button', {
                    type: 'button',
                    className: 'btn-danger-outline',
                    textContent: 'Revoke',
                    onClick: async () => {
                      await api(`/api/admin/api-keys/${encodeURIComponent(k.id)}`, { method: 'DELETE' });
                      renderTab();
                    },
                  }),
            ])
          );
        const tableHolder = el('div', {}, [buildKeyTable(apiKeys)]);
        area.replaceChildren(el('div', { className: 'card' }, [form, secretSlot, tableHolder]));
      } else if (activeTab === 'plugins') {
        const { plugins } = await api('/api/admin/plugins');
        area.replaceChildren(el('div', { className: 'card' }, [buildTable(['Name', 'Category', 'Commands', 'Enabled'], plugins.map((p) => [p.name, p.category, (p.commands || []).join(', '), String(p.enabled)]))]));
      } else if (activeTab === 'reports') {
        const { reports } = await api('/api/admin/reports');
        area.replaceChildren(el('div', { className: 'card' }, [buildTable(['Target', 'Reason', 'Status', 'Created'], reports.map((r) => [`${r.targetType}:${r.targetId}`, r.reason, r.status, r.createdAt]))]));
      } else if (activeTab === 'logs') {
        const { logs } = await api('/api/admin/audit-logs');
        area.replaceChildren(el('div', { className: 'card' }, [buildTable(['Action', 'Resource', 'Role', 'Timestamp'], logs.map((l) => [l.action, l.resource_type, l.actor_role, l.created_at]))]));
      } else if (activeTab === 'settings') {
        const { settings } = await api('/api/admin/overview');
        const rows = Object.entries(settings).map(([k, v]) => [k, String(v)]);
        area.replaceChildren(el('div', { className: 'card' }, [buildTable(['Key', 'Value'], rows)]));
      }
    } catch (err) {
      area.replaceChildren(el('div', { className: 'card error-text', textContent: err.message }));
    }
  }

  async function init() {
    try {
      const status = await api('/api/admin/setup-status');
      requiresInitialSetup = Boolean(status.requiresInitialSetup);
      $('email-group').classList.toggle('hidden', !requiresInitialSetup);
    } catch {
      $('auth-error').textContent = 'Cannot reach server API.';
    }
    applyLang();
  }

  $('auth-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    $('auth-error').textContent = '';
    const passcode = $('admin-passcode').value;
    const email = $('admin-email').value.trim();
    try {
      const endpoint = requiresInitialSetup ? '/api/admin/setup-claim' : '/api/admin/login';
      const data = await api(endpoint, {
        method: 'POST',
        body: JSON.stringify(requiresInitialSetup ? { email: email || undefined, passcode } : { passcode }),
      });
      authToken = data.token;
      requiresInitialSetup = false;
      $('admin-passcode').value = '';
      $('auth-screen').classList.add('hidden');
      $('app-shell').classList.remove('hidden');
      renderNav();
      renderTab();
    } catch (err) {
      $('auth-error').textContent = err.message;
    }
  });

  $('logout-btn').addEventListener('click', () => {
    authToken = null;
    $('app-shell').classList.add('hidden');
    $('auth-screen').classList.remove('hidden');
  });

  $('refresh-btn').addEventListener('click', renderTab);
  const toggleLang = () => { lang = lang === 'ar' ? 'en' : 'ar'; applyLang(); };
  $('lang-toggle').addEventListener('click', toggleLang);
  $('lang-toggle-auth').addEventListener('click', toggleLang);

  init();
})();
