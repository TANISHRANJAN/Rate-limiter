

const BASE = import.meta.env.VITE_API_URL || '';

const handleResponse = async (response) => {
  const data = await response.json();
  return { ok: response.ok, status: response.status, data };
};

export const api = {

  // ── Clients ────────────────────────────────────────────────────
  getClients: () =>
    fetch(`${BASE}/api/clients`).then(handleResponse),

  registerClient: (name) =>
    fetch(`${BASE}/api/clients`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name })
    }).then(handleResponse),

  deactivateClient: (id) =>
    fetch(`${BASE}/api/clients/${id}`, { method: 'DELETE' })
      .then(r => ({ ok: r.ok, status: r.status })),

  // ── Rules ──────────────────────────────────────────────────────
  getRulesByClient: (clientId) =>
    fetch(`${BASE}/api/rules/client/${clientId}`).then(handleResponse),

  createRule: (rule) =>
    fetch(`${BASE}/api/rules`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(rule)
    }).then(handleResponse),

  updateRule: (ruleId, rule) =>
    fetch(`${BASE}/api/rules/${ruleId}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(rule)
    }).then(handleResponse),

  deactivateRule: (ruleId) =>
    fetch(`${BASE}/api/rules/${ruleId}`, { method: 'DELETE' })
      .then(r => ({ ok: r.ok, status: r.status })),

  // ── Rate Limit Check ───────────────────────────────────────────
  checkRateLimit: (clientId, endpoint) =>
    fetch(`${BASE}/api/ratelimit/check`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ clientId, endpoint })
    }).then(handleResponse),
};