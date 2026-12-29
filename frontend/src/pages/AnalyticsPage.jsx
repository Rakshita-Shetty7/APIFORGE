import React, { useEffect, useState } from 'react';
import { apiClient } from '../api/client';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

export function AnalyticsPage() {
  const [endpoints, setEndpoints] = useState([]);
  const [environments, setEnvironments] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      apiClient.get('/api/analytics/endpoints'),
      apiClient.get('/api/analytics/environments'),
    ]).then(([ep, env]) => {
      setEndpoints(ep.data);
      setEnvironments(env.data);
    }).finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="h-64 rounded-xl bg-slate-200 dark:bg-slate-800 animate-pulse" />;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold">Usage Analytics</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">Aggregated endpoint latency and environment consumption from PostgreSQL.</p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-semibold mb-4">Environment-wise Usage</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={environments}>
                <CartesianGrid strokeDasharray="3 3" stroke="#334155" opacity={0.25} />
                <XAxis dataKey="environmentType" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="total" fill="#6366f1" name="Total" radius={[6, 6, 0, 0]} />
                <Bar dataKey="success" fill="#10b981" name="Success" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-semibold mb-4">Most Frequently Accessed Endpoints</h3>
          <div className="space-y-2.5">
            {endpoints.map((ep) => (
              <div key={ep.endpoint} className="flex items-center justify-between text-xs py-2 border-b border-slate-100 dark:border-slate-800 last:border-0">
                <span className="font-mono truncate max-w-[65%]">{ep.endpoint}</span>
                <div className="flex items-center gap-4 font-mono">
                  <span>{ep.count} reqs</span>
                  <span className="text-slate-400">{ep.avgResponseTimeMs} ms</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
