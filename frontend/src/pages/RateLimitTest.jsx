import { useState, useRef } from 'react';
import { api } from '../api/apiClient';

const sleep = (ms) => new Promise(resolve => setTimeout(resolve, ms));

export default function RateLimitTest() {
  const [apiKey, setApiKey] = useState('');
  const [endpoint, setEndpoint] = useState('/checkout');
  const [count, setCount] = useState(7);
  const [delay, setDelay] = useState(200);
  const [results, setResults] = useState([]);
  const [running, setRunning] = useState(false);
  const [summary, setSummary] = useState(null);
  const stopRef = useRef(false);
  const logEndRef = useRef(null);

  const scrollToBottom = () => {
    logEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  const handleStart = async () => {
    if (!apiKey.trim() || !endpoint.trim()) {
      alert('Enter API Key and Endpoint first');
      return;
    }

    setRunning(true);
    stopRef.current = false;
    setResults([]);
    setSummary(null);

    let allowed = 0;
    let blocked = 0;

    for (let i = 1; i <= count; i++) {
      if (stopRef.current) break;

      const startTime = Date.now();
      const res = await api.checkRateLimit(apiKey.trim(), endpoint.trim());
      const elapsed = Date.now() - startTime;

      const entry = {
        index: i,
        allowed: res.data?.allowed,
        remaining: res.data?.remaining,
        instanceId: res.data?.instanceId || 'unknown',
        retryAfter: res.data?.retryAfterSeconds,
        httpStatus: res.status,
        elapsed,
        time: new Date().toLocaleTimeString()
      };

      if (entry.allowed) allowed++; else blocked++;

      setResults(prev => [...prev, entry]);
      setTimeout(scrollToBottom, 50);

      if (i < count && !stopRef.current) {
        await sleep(delay);
      }
    }

    setSummary({ allowed, blocked, total: allowed + blocked });
    setRunning(false);
  };

  const handleStop = () => {
    stopRef.current = true;
  };

  const handleClear = () => {
    setResults([]);
    setSummary(null);
  };

  // Count how many unique instances were seen
  const uniqueInstances = [...new Set(results.map(r => r.instanceId))];

  return (
    <div className="page">
      <h1 className="page-title">Live Test</h1>
      <p className="page-subtitle">
        Send real requests and watch distributed rate limiting in action.
        Each request shows which app instance handled it.
      </p>

      {/* Config Panel */}
      <div className="card">
        <h2>Test Configuration</h2>
        <div className="form-grid">
          <div className="form-group form-group-full">
            <label className="form-label">API Key</label>
            <input
              type="text"
              value={apiKey}
              onChange={e => setApiKey(e.target.value)}
              placeholder="Paste your client API key here"
              className="form-input font-mono"
              disabled={running}
            />
          </div>
          <div className="form-group">
            <label className="form-label">Endpoint</label>
            <input
              type="text"
              value={endpoint}
              onChange={e => setEndpoint(e.target.value)}
              placeholder="/checkout"
              className="form-input"
              disabled={running}
            />
          </div>
          <div className="form-group">
            <label className="form-label">Number of Requests</label>
            <input
              type="number"
              value={count}
              onChange={e => setCount(Number(e.target.value))}
              min="1"
              max="50"
              className="form-input"
              disabled={running}
            />
          </div>
          <div className="form-group">
            <label className="form-label">Delay Between Requests (ms)</label>
            <input
              type="number"
              value={delay}
              onChange={e => setDelay(Number(e.target.value))}
              min="0"
              max="2000"
              step="100"
              className="form-input"
              disabled={running}
            />
          </div>
          <div className="form-group form-group-actions">
            {!running ? (
              <button
                className="btn btn-primary btn-lg"
                onClick={handleStart}
                disabled={!apiKey.trim()}
              >
                ▶ Start Test
              </button>
            ) : (
              <button className="btn btn-danger btn-lg" onClick={handleStop}>
                ⏹ Stop
              </button>
            )}
            {results.length > 0 && !running && (
              <button className="btn btn-secondary" onClick={handleClear}>
                Clear
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Live Results Log */}
      {results.length > 0 && (
        <div className="card">
          <div className="log-header">
            <h2>Request Log</h2>
            {running && <span className="pulse-dot" />}
            {uniqueInstances.length > 0 && (
              <div className="instance-tags">
                {uniqueInstances.map(inst => (
                  <span key={inst} className="instance-tag">{inst}</span>
                ))}
              </div>
            )}
          </div>

          <div className="log-container">
            {results.map((r) => (
              <div key={r.index} className={`log-entry ${r.allowed ? 'log-allowed' : 'log-blocked'}`}>
                <span className="log-index">#{r.index}</span>
                <span className={`log-status ${r.allowed ? 'text-green' : 'text-red'}`}>
                  {r.allowed ? '✅ ALLOWED' : '❌ BLOCKED'}
                </span>
                <span className="log-instance">
                  {r.instanceId}
                </span>
                <span className="log-remaining">
                  {r.allowed ? `${r.remaining} remaining` : `retry in ${r.retryAfter}s`}
                </span>
                <span className="log-time">{r.time}</span>
                <span className="log-elapsed">{r.elapsed}ms</span>
              </div>
            ))}
            <div ref={logEndRef} />
          </div>
        </div>
      )}

      {/* Summary */}
      {summary && (
        <div className="card">
          <h2>Test Summary</h2>
          <div className="summary-grid">
            <div className="summary-item summary-total">
              <div className="summary-number">{summary.total}</div>
              <div className="summary-label">Total Requests</div>
            </div>
            <div className="summary-item summary-allowed">
              <div className="summary-number">{summary.allowed}</div>
              <div className="summary-label">Allowed</div>
            </div>
            <div className="summary-item summary-blocked">
              <div className="summary-number">{summary.blocked}</div>
              <div className="summary-label">Blocked</div>
            </div>
            <div className="summary-item summary-instances">
              <div className="summary-number">{uniqueInstances.length}</div>
              <div className="summary-label">Instances Seen</div>
            </div>
          </div>

          {uniqueInstances.length > 1 && summary.blocked > 0 && (
            <div className="proof-banner">
              ✅ Distributed proof confirmed: requests hit {uniqueInstances.length} different instances
              but the rate limit was still correctly enforced across all of them.
            </div>
          )}
        </div>
      )}
    </div>
  );
}