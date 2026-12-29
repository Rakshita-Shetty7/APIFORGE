import React, { useEffect, useState } from 'react';
import { apiClient } from '../api/client';

export function AuditLogsPage() {
  const [logs, setLogs] = useState([]);

  useEffect(() => {
    apiClient.get('/api/logs/audit?size=30').then((res) => setLogs(res.data.content || [])).catch(() => {});
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold">Audit Logs</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">Immutable, read-only record of administrative and security events.</p>
      </div>

      <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="border-b border-slate-200 dark:border-slate-800 uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Timestamp</th>
              <th className="px-4 py-3">Actor</th>
              <th className="px-4 py-3">Action</th>
              <th className="px-4 py-3">Resource</th>
              <th className="px-4 py-3">Description</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
            {logs.map((a) => (
              <tr key={a.id}>
                <td className="px-4 py-3 text-slate-400 whitespace-nowrap">{new Date(a.createdAt).toLocaleString()}</td>
                <td className="px-4 py-3 font-medium">{a.actorName}</td>
                <td className="px-4 py-3 font-mono text-indigo-500">{a.action}</td>
                <td className="px-4 py-3 font-mono">{a.resourceType} #{a.resourceId}</td>
                <td className="px-4 py-3 text-slate-600 dark:text-slate-300">{a.description}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
