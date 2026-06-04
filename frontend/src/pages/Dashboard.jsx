import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/apiClient';

export default function Dashboard() {
  const [clients, setClients] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.getClients().then(res => {
      if (res.ok) setClients(res.data);
      setLoading(false);
    }).catch(() => setLoading(false));
  }, []);

  const activeClients = clients.filter(c => c.active).length;

  return (
    <div className="page">
      <h1 className="page-title">Dashboard</h1>
      <p className="page-subtitle">
        Distributed Rate Limiter running across multiple instances with shared Redis state.
      </p>

      {loading ? (
        <p className="loading">Loading...</p>
      ) : (
        <>
          <div className="stats-grid">
            <div className="stat-card">
              <div className="stat-number">{clients.length}</div>
              <div className="stat-label">Total Clients</div>
            </div>
            <div className="stat-card">
              <div className="stat-number">{activeClients}</div>
              <div className="stat-label">Active Clients</div>
            </div>
            <div className="stat-card">
              <div className="stat-number">3</div>
              <div className="stat-label">App Instances</div>
            </div>
            <div className="stat-card">
              <div className="stat-number">1</div>
              <div className="stat-label">Shared Redis</div>
            </div>
          </div>

          <div className="quick-actions">
            <h2>Quick Actions</h2>
            <div className="action-grid">
              <Link to="/clients" className="action-card">
                <div className="action-icon">👤</div>
                <div className="action-title">Register Client</div>
                <div className="action-desc">Add a new application that uses your rate limiter</div>
              </Link>
              <Link to="/rules" className="action-card">
                <div className="action-icon">📏</div>
                <div className="action-title">Create Rule</div>
                <div className="action-desc">Set rate limits per client and endpoint</div>
              </Link>
              <Link to="/test" className="action-card">
                <div className="action-icon">🧪</div>
                <div className="action-title">Live Test</div>
                <div className="action-desc">Send requests and watch distributed limiting in action</div>
              </Link>
            </div>
          </div>

          <div className="info-box">
            <h3>How It Works</h3>
            <ol>
              <li>Register a client to get an API key</li>
              <li>Create a rule — choose algorithm, limit, and window</li>
              <li>Use the API key to check requests via <code>POST /api/ratelimit/check</code></li>
              <li>The Live Test page shows requests distributed across instances in real-time</li>
            </ol>
          </div>
        </>
      )}
    </div>
  );
}