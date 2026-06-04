import { useEffect, useState } from 'react';
import { api } from '../api/apiClient';

export default function Clients() {
  const [clients, setClients] = useState([]);
  const [loading, setLoading] = useState(true);
  const [newName, setNewName] = useState('');
  const [registering, setRegistering] = useState(false);
  const [newClient, setNewClient] = useState(null);
  const [error, setError] = useState('');
  const [copied, setCopied] = useState('');

  const loadClients = () => {
    setLoading(true);
    api.getClients().then(res => {
      if (res.ok) setClients(res.data);
      setLoading(false);
    });
  };

  useEffect(() => { loadClients(); }, []);

  const handleRegister = async (e) => {
    e.preventDefault();
    if (!newName.trim()) return;
    setRegistering(true);
    setError('');
    setNewClient(null);

    const res = await api.registerClient(newName.trim());
    if (res.ok) {
      setNewClient(res.data);
      setNewName('');
      loadClients();
    } else {
      setError(res.data?.message || 'Failed to register client');
    }
    setRegistering(false);
  };

  const handleDeactivate = async (id) => {
    if (!window.confirm('Deactivate this client?')) return;
    await api.deactivateClient(id);
    loadClients();
  };

  const copyToClipboard = (text, id) => {
    navigator.clipboard.writeText(text);
    setCopied(id);
    setTimeout(() => setCopied(''), 2000);
  };

  return (
    <div className="page">
      <h1 className="page-title">Clients</h1>
      <p className="page-subtitle">Register applications that will use the rate limiter.</p>

      {/* Register Form */}
      <div className="card">
        <h2>Register New Client</h2>
        <form onSubmit={handleRegister} className="inline-form">
          <input
            type="text"
            value={newName}
            onChange={e => setNewName(e.target.value)}
            placeholder="Client name (e.g. Checkout App)"
            className="form-input"
            disabled={registering}
          />
          <button type="submit" className="btn btn-primary" disabled={registering || !newName.trim()}>
            {registering ? 'Registering...' : 'Register'}
          </button>
        </form>
        {error && <p className="error-msg">{error}</p>}
      </div>

      {/* New Client API Key — Show Prominently */}
      {newClient && (
        <div className="success-box">
          <h3>✅ Client Registered Successfully</h3>
          <p>
            <strong>Name:</strong> {newClient.name}<br />
            <strong>ID:</strong> {newClient.id}
          </p>
          <div className="api-key-display">
            <span className="api-key-label">API Key (copy this — it's used in all API calls):</span>
            <div className="api-key-row">
              <code className="api-key-value">{newClient.apiKey}</code>
              <button
                className="btn btn-sm"
                onClick={() => copyToClipboard(newClient.apiKey, 'new')}
              >
                {copied === 'new' ? '✅ Copied' : 'Copy'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Clients Table */}
      <div className="card">
        <h2>All Clients</h2>
        {loading ? (
          <p className="loading">Loading clients...</p>
        ) : clients.length === 0 ? (
          <p className="empty-state">No clients registered yet. Register your first client above.</p>
        ) : (
          <div className="table-wrapper">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>API Key</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {clients.map(client => (
                  <tr key={client.id}>
                    <td>{client.id}</td>
                    <td><strong>{client.name}</strong></td>
                    <td>
                      <div className="api-key-cell">
                        <code className="api-key-short" title={client.apiKey}>
                          {client.apiKey.substring(0, 8)}...
                        </code>
                        <button
                          className="btn btn-xs"
                          onClick={() => copyToClipboard(client.apiKey, client.id)}
                        >
                          {copied === client.id ? '✅' : 'Copy'}
                        </button>
                      </div>
                    </td>
                    <td>
                      <span className={`badge ${client.active ? 'badge-green' : 'badge-red'}`}>
                        {client.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td>{new Date(client.createdAt).toLocaleDateString()}</td>
                    <td>
                      {client.active && (
                        <button
                          className="btn btn-danger btn-sm"
                          onClick={() => handleDeactivate(client.id)}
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
    </div>
  );
}