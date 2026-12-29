import React, { useEffect, useState } from 'react';
import { apiClient } from '../api/client';
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
  BarChart, Bar, Cell
} from 'recharts';
import { FolderKanban, Server, KeyRound, Activity, CheckCircle2, AlertTriangle, Clock, Percent } from 'lucide-react';

export function OverviewPage() {
  const [data, setData] = useState(null);
  const [recentLogs, setRecentLogs] = useState([]);
  const [recentAudits, setRecentAudits] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([
      apiClient.get('/api/analytics/overview'),
      apiClient.get('/api/logs/requests?size=6'),
      apiClient.get('/api/logs/audit?size=5'),
    ])
      .then(([ov, logs, audits]) => {
        if (!active) return;
        setData(ov.data);
        setRecentLogs(logs.data.content || []);
        setRecentAudits(audits.data.content || []);
        setError(null);
      })
      .catch((err) => {
        if (active) setError(err.response?.data?.message || 'Failed to load dashboard overview');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, []);

  if (loading) {
    return (
      <div data-testid="overview-skeleton" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {Array.from({ length: 8 }).map((_, i) => (
          <div key={i} className="h-24 rounded-xl bg-slate-200 dark:bg-slate-800/60 animate-pulse" />
        ))}
      </div>
    );
  }

  if (error) {
    return (
      <div role="alert" className="rounded-xl border border-rose-300 dark:border-rose-800 bg-rose-50 dark:bg-rose-950/40 p-4 text-sm text-rose-700 dark:text-rose-200">
        {error}
      </div>
    );
  }

  const kpis = [
    { label: 'Total Projects', value: data.totalProjects, icon: FolderKanban, color: 'text-indigo-500' },
    { label: 'Active Environments', value: data.activeEnvironments, icon: Server, color: 'text-sky-500' },
    { label: 'Active API Keys', value: data.activeApiKeys, icon: KeyRound, color: 'text-violet-500' },
    { label: 'Total API Requests', value: data.totalRequests, icon: Activity, color: 'text-blue-500' },
    { label: 'Successful Requests', value: data.successfulRequests, icon: CheckCircle2, color: 'text-emerald-500' },
    { label: 'Failed Requests', value: data.failedRequests, icon: AlertTriangle, color: 'text-rose-500' },
    { label: 'Avg Response Time', value: `${data.averageResponseTimeMs} ms`, icon: Clock, color: 'text-amber-500' },
    { label: 'API Success Rate', value: `${data.successRatePercent}%`, icon: Percent, color: 'text-emerald-500' },
  ];

  const statusColor = (code) => {
    if (code >= 500) return '#f43f5e';
    if (code >= 400) return '#f59e0b';
    return '#10b981';
  };

  return (
    <div className="space-y-6">
      {/* KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-slate-500 dark:text-slate-400">{k.label}</span>
                <Icon className={`h-4 w-4 ${k.color}`} />
              </div>
              <div className="mt-2 text-2xl font-semibold tracking-tight font-mono">{k.value}</div>
            </div>
          );
        })}
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-semibold mb-4">Requests Per Day</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data.requestsPerDay}>
                <CartesianGrid strokeDasharray="3 3" stroke="#334155" opacity={0.25} />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area type="monotone" dataKey="total" stroke="#6366f1" fill="#6366f1" fillOpacity={0.2} name="Total" />
                <Area type="monotone" dataKey="success" stroke="#10b981" fill="#10b981" fillOpacity={0.15} name="Success" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-semibold mb-4">HTTP Status Distribution</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.statusDistribution}>
                <CartesianGrid strokeDasharray="3 3" stroke="#334155" opacity={0.25} />
                <XAxis dataKey="statusCode" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="count" radius={[6, 6, 0, 0]}>
                  {data.statusDistribution.map((entry, idx) => (
                    <Cell key={idx} fill={statusColor(entry.statusCode)} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Bottom Tables */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-semibold mb-3">Recent API Activity</h3>
          <div className="space-y-2">
            {recentLogs.length === 0 && <p className="text-xs text-slate-500">No requests recorded yet.</p>}
            {recentLogs.map((l) => (
              <div key={l.id} className="flex items-center justify-between text-xs py-2 border-b border-slate-100 dark:border-slate-800 last:border-0">
                <div className="flex items-center gap-2 min-w-0">
                  <span className="font-mono font-semibold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800">{l.httpMethod}</span>
                  <span className="font-mono truncate text-slate-700 dark:text-slate-300">{l.endpoint}</span>
                </div>
                <div className="flex items-center gap-3 shrink-0 font-mono">
                  <span className={l.statusCode < 400 ? 'text-emerald-500' : l.statusCode < 500 ? 'text-amber-500' : 'text-rose-500'}>
                    {l.statusCode}
                  </span>
                  <span className="text-slate-400">{l.responseTimeMs}ms</span>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-semibold mb-3">Recent Security &amp; Admin Events</h3>
          <div className="space-y-2">
            {recentAudits.length === 0 && <p className="text-xs text-slate-500">No audit events recorded.</p>}
            {recentAudits.map((a) => (
              <div key={a.id} className="py-2 border-b border-slate-100 dark:border-slate-800 last:border-0 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-mono font-semibold text-indigo-600 dark:text-indigo-400">{a.action}</span>
                  <span className="text-slate-400">{new Date(a.createdAt).toLocaleString()}</span>
                </div>
                <p className="mt-0.5 text-slate-600 dark:text-slate-400">{a.description}</p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
