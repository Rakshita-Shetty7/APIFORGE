import React, { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { apiClient, gatewayClient } from '../api/client';
import { Play, Copy, Check, Terminal } from 'lucide-react';

const ENDPOINTS = [
  { method: 'GET', path: '/products', label: 'GET /products' },
  { method: 'GET', path: '/products/101', label: 'GET /products/101' },
  { method: 'GET', path: '/users', label: 'GET /users' },
  { method: 'GET', path: '/status', label: 'GET /status' },
  { method: 'POST', path: '/echo', label: 'POST /echo' },
];

export function PlaygroundPage() {
  const { selectedProjectId, selectedEnvironment } = useSelector((s) => s.ui);
  const [projects, setProjects] = useState([]);
  const [projectId, setProjectId] = useState(selectedProjectId || '');
  const [env, setEnv] = useState(selectedEnvironment || 'DEVELOPMENT');
  const [endpointIdx, setEndpointIdx] = useState(0);
  const [apiKey, setApiKey] = useState('');
  const [body, setBody] = useState('{\n  "message": "Hello APIForge Gateway"\n}');
  const [sending, setSending] = useState(false);
  const [response, setResponse] = useState(null);
  const [history, setHistory] = useState([]);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    apiClient.get('/api/projects').then((res) => {
      setProjects(res.data);
      if (!projectId && res.data.length > 0) setProjectId(res.data[0].id);
    }).catch(() => {});
  }, []);

  useEffect(() => {
    if (selectedProjectId) setProjectId(selectedProjectId);
  }, [selectedProjectId]);

  const currentEp = ENDPOINTS[endpointIdx];
  const fullPath = `/gateway/${projectId || 1}/${env.toLowerCase()}${currentEp.path}`;

  const curlCommand = `curl -X ${currentEp.method} "http://localhost:8080${fullPath}" \\\n  -H "X-API-Key: ${apiKey ? 'af_••••••••' : '<YOUR_API_KEY>'}"${
    currentEp.method === 'POST' ? ` \\\n  -H "Content-Type: application/json" \\\n  -d '${body.replace(/\n/g, ' ')}'` : ''
  }`;

  const handleSend = async () => {
    setSending(true);
    const start = performance.now();
    try {
      const res = await gatewayClient.request({
        method: currentEp.method,
        url: fullPath,
        headers: {
          ...(apiKey ? { 'X-API-Key': apiKey.trim() } : {}),
          ...(currentEp.method === 'POST' ? { 'Content-Type': 'application/json' } : {}),
        },
        data: currentEp.method === 'POST' ? JSON.parse(body || '{}') : undefined,
        validateStatus: () => true,
      });
      const elapsed = Math.round(performance.now() - start);
      const result = {
        status: res.status,
        elapsedMs: elapsed,
        headers: res.headers,
        data: res.data,
      };
      setResponse(result);
      // Never store raw API keys in session history
      setHistory((prev) => [
        { id: Date.now(), method: currentEp.method, path: fullPath, status: res.status, elapsedMs: elapsed, time: new Date().toLocaleTimeString() },
        ...prev.slice(0, 9),
      ]);
    } catch (err) {
      setResponse({
        status: 0,
        elapsedMs: Math.round(performance.now() - start),
        headers: {},
        data: { error: 'NETWORK_ERROR', message: err.message },
      });
    } finally {
      setSending(false);
    }
  };

  const copyResponse = () => {
    if (!response) return;
    navigator.clipboard.writeText(JSON.stringify(response.data, null, 2));
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold">API Playground</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">Execute live HTTP requests against the APIForge gateway. Raw API keys are kept in memory only for the active request.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-4">
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div>
                <label className="block text-xs font-medium mb-1">Project</label>
                <select value={projectId} onChange={(e) => setProjectId(e.target.value)} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2 text-sm">
                  {projects.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Environment</label>
                <select value={env} onChange={(e) => setEnv(e.target.value)} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2 text-sm font-mono">
                  <option value="DEVELOPMENT">DEVELOPMENT</option>
                  <option value="STAGING">STAGING</option>
                  <option value="PRODUCTION">PRODUCTION</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Endpoint</label>
                <select value={endpointIdx} onChange={(e) => setEndpointIdx(Number(e.target.value))} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2 text-sm font-mono">
                  {ENDPOINTS.map((ep, idx) => <option key={ep.label} value={idx}>{ep.label}</option>)}
                </select>
              </div>
            </div>

            <div className="flex flex-col sm:flex-row gap-2">
              <div className="flex-1 flex items-center rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 px-3 py-2 font-mono text-xs overflow-x-auto">
                <span className="font-bold text-indigo-500 mr-2">{currentEp.method}</span>
                <span>{fullPath}</span>
              </div>
              <button
                type="button"
                onClick={handleSend}
                disabled={sending}
                className="inline-flex items-center justify-center gap-2 px-5 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-60 text-white text-sm font-medium shrink-0"
              >
                <Play className="h-4 w-4" /> {sending ? 'Sending...' : 'Send Request'}
              </button>
            </div>

            <div>
              <label htmlFor="playgroundApiKey" className="block text-xs font-medium mb-1">X-API-Key Header</label>
              <input
                id="playgroundApiKey"
                type="password"
                value={apiKey}
                onChange={(e) => setApiKey(e.target.value)}
                placeholder="Paste generated af_dev_... / af_stg_... / af_prod_... key"
                className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm font-mono"
              />
            </div>

            {currentEp.method === 'POST' && (
              <div>
                <label className="block text-xs font-medium mb-1">JSON Request Body</label>
                <textarea
                  rows={4}
                  value={body}
                  onChange={(e) => setBody(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-950 text-slate-100 px-3 py-2 text-xs font-mono"
                />
              </div>
            )}
          </div>

          {/* Response Viewer */}
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <h3 className="text-sm font-semibold">Response</h3>
                {response && (
                  <>
                    <span data-testid="playground-status" className={`px-2 py-0.5 text-xs font-mono font-semibold rounded ${
                      response.status >= 200 && response.status < 300 ? 'bg-emerald-500/15 text-emerald-500' :
                      response.status >= 400 && response.status < 500 ? 'bg-amber-500/15 text-amber-500' :
                      'bg-rose-500/15 text-rose-500'
                    }`}>
                      HTTP {response.status}
                    </span>
                    <span className="text-xs font-mono text-slate-400">{response.elapsedMs} ms</span>
                  </>
                )}
              </div>
              {response && (
                <button onClick={copyResponse} className="inline-flex items-center gap-1 text-xs text-slate-400 hover:text-indigo-400">
                  {copied ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
                  {copied ? 'Copied' : 'Copy JSON'}
                </button>
              )}
            </div>
            <pre data-testid="playground-body" className="rounded-lg bg-slate-950 text-slate-100 p-4 text-xs font-mono overflow-x-auto max-h-80">
              {response ? JSON.stringify(response.data, null, 2) : '// Send a request to inspect the live gateway response'}
            </pre>
          </div>
        </div>

        {/* Right Panel: cURL & History */}
        <div className="space-y-4">
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-2">
            <div className="flex items-center gap-2 text-sm font-semibold">
              <Terminal className="h-4 w-4 text-indigo-500" /> Generated cURL
            </div>
            <pre className="rounded-lg bg-slate-950 text-slate-300 p-3 text-[11px] font-mono overflow-x-auto whitespace-pre-wrap">{curlCommand}</pre>
          </div>

          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
            <h3 className="text-sm font-semibold">Session History</h3>
            {history.length === 0 && <p className="text-xs text-slate-500">No requests sent in this session.</p>}
            <div className="space-y-2">
              {history.map((h) => (
                <div key={h.id} className="text-xs border-b border-slate-100 dark:border-slate-800 pb-2 last:border-0">
                  <div className="flex items-center justify-between font-mono">
                    <span className={h.status < 400 ? 'text-emerald-500' : 'text-amber-500'}>{h.method} {h.status}</span>
                    <span className="text-slate-400">{h.elapsedMs}ms</span>
                  </div>
                  <div className="font-mono text-[11px] text-slate-500 truncate">{h.path}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
