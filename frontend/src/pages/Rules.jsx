import { useEffect, useState } from 'react';
import { api } from '../api/apiClient';

const ALGORITHMS = ['FIXED_WINDOW', 'SLIDING_WINDOW', 'TOKEN_BUCKET'];

const defaultForm = {
  clientId: '',
  endpoint: '',
  requestLimit: 10,
  windowSizeSeconds: 60,
  algorithm: 'FIXED_WINDOW'
};

export default function Rules() {
  const [clients, setClients] = useState([]);
  const [selectedClientId, setSelectedClientId] = useState('');
  const [rules, setRules] = useState([]);
  const [loadingRules, setLoadingRules] = useState(false);
  const [form, setForm] = useState(defaultForm);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    api.getClients().then(res => {
      if (res.ok) {
        const active = res.data.filter(c => c.active);
        setClients(active);
        if (active.length > 0) {
          setSelectedClientId(String(active[0].id));
          setForm(f => ({ ...f, clientId: active[0].id }));
        }
      }
    });
  }, []);

  useEffect(() => {
    if (!selectedClientId) return;
    setLoadingRules(true);
    api.getRulesByClient(selectedClientId).then(res => {
      if (res.ok) setRules(res.data);
      setLoadingRules(false);
    });
  }, [selectedClientId]);

  const handleClientChange = (e) => {
    const id = e.target.value;
    setSelectedClientId(id);
    setForm(f => ({ ...f, clientId: Number(id) }));
  };

  const handleFormChange = (e) => {
    const { name, value } = e.target;
    setForm(f => ({
      ...f,
      [name]: name === 'requestLimit' || name === 'windowSizeSeconds' ? Number(value) : value
    }));
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setCreating(true);
    setError('');
    setSuccess('');

    const res = await api.createRule({ ...form, clientId: Number(selectedClientId) });
    if (res.ok) {
      setSuccess(`Rule created for ${form.endpoint}`);
      setForm({ ...defaultForm, clientId: Number(selectedClientId) });
      const refreshed = await api.getRulesByClient(selectedClientId);
      if (refreshed.ok) setRules(refreshed.data);
    } else {
      setError(res.data?.message || 'Failed to create rule');
    }
    setCreating(false);
  };

  const handleDeactivate = async (ruleId) => {
    if (!window.confirm('Deactivate this rule?')) return;
    await api.deactivateRule(ruleId);
    const refreshed = await api.getRulesByClient(selectedClientId);
    if (refreshed.ok) setRules(refreshed.data);
  };

  return (
    <div className="page">
      <h1 className="page-title">Rules</h1>
      <p className="page-subtitle">Define rate limits per client and endpoint.</p>

      {clients.length === 0 ? (
        <div className="info-box">
          No active clients found. <a href="/clients">Register a client first.</a>
        </div>
      ) : (
        <>
          {/* Client selector */}
          <div className="card">
            <label className="form-label">Select Client</label>
            <select
              className="form-select"
              value={selectedClientId}
              onChange={handleClientChange}
            >
              {clients.map(c => (
                <option key={c.id} value={c.id}>{c.name} (ID: {c.id})</option>
              ))}
            </select>
          </div>

          {/* Create Rule Form */}
          <div className="card">
            <h2>Create New Rule</h2>
            <form onSubmit={handleCreate} className="form-grid">
              <div className="form-group">
                <label className="form-label">Endpoint</label>
                <input
                  name="endpoint"
                  type="text"
                  value={form.endpoint}
                  onChange={handleFormChange}
                  placeholder="/checkout"
                  className="form-input"
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">Request Limit</label>
                <input
                  name="requestLimit"
                  type="number"
                  value={form.requestLimit}
                  onChange={handleFormChange}
                  min="1"
                  className="form-input"
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">Window (seconds)</label>
                <input
                  name="windowSizeSeconds"
                  type="number"
                  value={form.windowSizeSeconds}
                  onChange={handleFormChange}
                  min="1"
                  className="form-input"
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">Algorithm</label>
                <select
                  name="algorithm"
                  value={form.algorithm}
                  onChange={handleFormChange}
                  className="form-select"
                >
                  {ALGORITHMS.map(a => (
                    <option key={a} value={a}>{a.replace(/_/g, ' ')}</option>
                  ))}
                </select>
              </div>
              <div className="form-group form-group-full">
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={creating || !form.endpoint}
                >
                  {creating ? 'Creating...' : 'Create Rule'}
                </button>
              </div>
            </form>
            {error && <p className="error-msg">{error}</p>}
            {success && <p className="success-msg">✅ {success}</p>}
          </div>

          {/* Rules Table */}
          <div className="card">
            <h2>Rules for this Client</h2>
            {loadingRules ? (
              <p className="loading">Loading rules...</p>
            ) : rules.length === 0 ? (
              <p className="empty-state">No rules yet. Create one above.</p>
            ) : (
              <div className="table-wrapper">
                <table className="table">
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Endpoint</th>
                      <th>Limit</th>
                      <th>Window</th>
                      <th>Algorithm</th>
                      <th>Status</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {rules.map(rule => (
                      <tr key={rule.id}>
                        <td>{rule.id}</td>
                        <td><code>{rule.endpoint}</code></td>
                        <td>{rule.requestLimit} req</td>
                        <td>{rule.windowSizeSeconds}s</td>
                        <td>
                          <span className="algo-badge">
                            {rule.algorithm.replace(/_/g, ' ')}
                          </span>
                        </td>
                        <td>
                          <span className={`badge ${rule.active ? 'badge-green' : 'badge-red'}`}>
                            {rule.active ? 'Active' : 'Inactive'}
                          </span>
                        </td>
                        <td>
                          {rule.active && (
                            <button
                              className="btn btn-danger btn-sm"
                              onClick={() => handleDeactivate(rule.id)}
                            >
                              Deactivate
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}