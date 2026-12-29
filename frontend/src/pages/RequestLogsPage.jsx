import React, { useEffect, useState } from 'react';
import { apiClient } from '../api/client';
import { Download, Search } from 'lucide-react';

export function RequestLogsPage() {
  const [logs, setLogs] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [search, setSearch] = useState('');
  const [method, setMethod] = useState('');
  const [envType, setEnvType] = useState('');
  const [selected, setSelected] = useState(null);

  const loadLogs = () => {
    const params = new URLSearchParams({ page, size: 15 });
    if (search) params.set('search', search);
    if (method) params.set('method', method);
    if (envType) params.set('environmentType', envType);
    apiClient.get(`/api/logs/requests?${params.toString()}`).then((res) => {
      setLogs(res.data.content || []);
      setTotalPages(res.data.totalPages || 0);
    }).catch(() => {});
  };

  useEffect(() => { loadLogs(); }, [page, method, envType]);

  const handleExport = async () => {
    const res = await apiClient.get('/api/logs/export', { responseType: 'blob' });
    const url = URL.createObjectURL(res.data);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'apiforge-request-logs.csv';
    a.click();
    URL.revokeObjectURL(url);
  };

  const badgeClass = (code) => {
    if (code >= 500) return 'bg-rose-500/15 text-rose-500';
    if (code >= 400) return 'bg-amber-500/15 text-amber-500';
    return 'bg-emerald-500/15 text-emerald-500';
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold">Request Logs</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">Searchable telemetry of all gateway requests. Secrets are never logged.</p>
        </div>
        <button onClick={handleExport} className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg border border-slate-300 dark:border-slate-700 text-sm font-medium hover:bg-slate-100 dark:hover:bg-slate-800">
          <Download className="h-4 w-4" /> Export CSV
        </button>
      </div>

      {/* Filters */}
      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[200px]">
          <Search className="h-4 w-4 absolute left-3 top-2.5 text-slate-400" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && loadLogs()}
            placeholder="Search endpoint or request ID (press Enter)..."
            className="w-full pl-9 pr-3 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 text-sm"
          />
        </div>
        <select value={method} onChange={(e) => { setPage(0); setMethod(e.target.value); }} className="rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm font-mono">
          <option value="">All Methods</option>
          <option value="GET">GET</option>
          <option value="POST">POST</option>
        </select>
        <select value={envType} onChange={(e) => { setPage(0); setEnvType(e.target.value); }} className="rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm font-mono">
          <option value="">All Environments</option>
          <option value="DEVELOPMENT">DEVELOPMENT</option>
          <option value="STAGING">STAGING</option>
          <option value="PRODUCTION">PRODUCTION</option>
        </select>
      </div>

      <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="border-b border-slate-200 dark:border-slate-800 uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Request ID</th>
              <th className="px-4 py-3">Method</th>
              <th className="px-4 py-3">Endpoint</th>
              <th className="px-4 py-3">Env</th>
              <th className="px-4 py-3">Key</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Latency</th>
              <th className="px-4 py-3">Timestamp</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800 font-mono">
            {logs.map((l) => (
              <tr key={l.id} onClick={() => setSelected(l)} className="cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/50">
                <td className="px-4 py-2.5 text-indigo-500">{l.requestId}</td>
                <td className="px-4 py-2.5 font-semibold">{l.httpMethod}</td>
                <td className="px-4 py-2.5 max-w-xs truncate">{l.endpoint}</td>
                <td className="px-4 py-2.5">{l.environmentType || '-'}</td>
                <td className="px-4 py-2.5 text-slate-400">{l.maskedApiKey || '-'}</td>
                <td className="px-4 py-2.5">
                  <span className={`px-2 py-0.5 rounded font-semibold ${badgeClass(l.statusCode)}`}>{l.statusCode}</span>
                </td>
                <td className="px-4 py-2.5">{l.responseTimeMs} ms</td>
                <td className="px-4 py-2.5 text-slate-400 font-sans">{new Date(l.createdAt).toLocaleString()}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="flex items-center justify-between text-xs text-slate-500">
        <span>Page {page + 1} of {Math.max(1, totalPages)}</span>
        <div className="space-x-2">
          <button disabled={page === 0} onClick={() => setPage((p) => p - 1)} className="px-3 py-1.5 rounded border border-slate-300 dark:border-slate-700 disabled:opacity-40">Previous</button>
          <button disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)} className="px-3 py-1.5 rounded border border-slate-300 dark:border-slate-700 disabled:opacity-40">Next</button>
        </div>
      </div>

      {selected && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4" onClick={() => setSelected(null)}>
          <div className="w-full max-w-lg rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-3" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-semibold text-base">Request Details</h3>
            <pre className="rounded-lg bg-slate-950 text-slate-200 p-4 text-xs font-mono overflow-x-auto">
              {JSON.stringify(selected, null, 2)}
            </pre>
            <div className="flex justify-end">
              <button onClick={() => setSelected(null)} className="px-4 py-2 text-sm rounded-lg bg-indigo-600 text-white">Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
