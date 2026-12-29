import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useDispatch, useSelector } from 'react-redux';
import { apiClient } from '../api/client';
import { addToast } from '../store/uiSlice';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { KeyRound, Plus, Copy, RotateCw, Ban, Check } from 'lucide-react';

const AVAILABLE_SCOPES = ['read:products', 'read:users', 'read:status', 'write:echo'];

export function ApiKeysPage() {
  const dispatch = useDispatch();
  const { selectedProjectId } = useSelector((s) => s.ui);
  const { user } = useSelector((s) => s.auth);
  const canWrite = user?.globalRole !== 'VIEWER';

  const [keys, setKeys] = useState([]);
  const [envs, setEnvs] = useState([]);
  const [showModal, setShowModal] = useState(false);
  const [revealedKey, setRevealedKey] = useState(null);
  const [copied, setCopied] = useState(false);
  const [revokeTarget, setRevokeTarget] = useState(null);
  const [selectedScopes, setSelectedScopes] = useState(AVAILABLE_SCOPES);

  const { register, handleSubmit, reset } = useForm();

  const loadData = () => {
    if (!selectedProjectId) return;
    Promise.all([
      apiClient.get(`/api/projects/${selectedProjectId}/keys`),
      apiClient.get(`/api/projects/${selectedProjectId}/environments`),
    ]).then(([kRes, eRes]) => {
      setKeys(kRes.data);
      setEnvs(eRes.data);
    }).catch(() => {});
  };

  useEffect(() => { loadData(); }, [selectedProjectId]);

  const toggleScope = (scope) => {
    setSelectedScopes((prev) => prev.includes(scope) ? prev.filter((s) => s !== scope) : [...prev, scope]);
  };

  const onCreate = async (data) => {
    try {
      const payload = {
        name: data.name,
        environmentId: Number(data.environmentId),
        scopes: selectedScopes.length > 0 ? selectedScopes : ['read:status'],
        expiresAt: data.expiresAt ? new Date(data.expiresAt).toISOString() : null,
      };
      const res = await apiClient.post(`/api/projects/${selectedProjectId}/keys`, payload);
      setRevealedKey(res.data.rawKey);
      setShowModal(false);
      reset();
      loadData();
      dispatch(addToast({ message: 'API key generated' }));
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to generate API key' }));
    }
  };

  const handleRotate = async (id) => {
    try {
      const res = await apiClient.post(`/api/keys/${id}/rotate`);
      setRevealedKey(res.data.rawKey);
      loadData();
      dispatch(addToast({ message: 'API key rotated' }));
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to rotate key' }));
    }
  };

  const confirmRevoke = async () => {
    try {
      await apiClient.patch(`/api/keys/${revokeTarget.id}/revoke`);
      dispatch(addToast({ message: `Key "${revokeTarget.name}" revoked` }));
      setRevokeTarget(null);
      loadData();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to revoke key' }));
    }
  };

  const copyKey = () => {
    if (!revealedKey) return;
    navigator.clipboard.writeText(revealedKey);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold">API Keys</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">Generate, rotate, and revoke environment-scoped credentials. Full secrets are shown once.</p>
        </div>
        {canWrite && selectedProjectId && (
          <button
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium"
          >
            <Plus className="h-4 w-4" /> Generate Key
          </button>
        )}
      </div>

      {/* One-time reveal banner */}
      {revealedKey && (
        <div className="rounded-xl border border-emerald-500/40 bg-emerald-500/10 p-4 space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-sm font-semibold text-emerald-600 dark:text-emerald-400">Copy your new API key now — it will never be shown again</span>
            <button onClick={() => setRevealedKey(null)} className="text-xs text-slate-400 hover:text-slate-200">Dismiss</button>
          </div>
          <div className="flex items-center gap-2">
            <code className="flex-1 rounded-lg bg-slate-950 text-emerald-300 px-3 py-2 font-mono text-xs break-all">{revealedKey}</code>
            <button
              onClick={copyKey}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-medium"
            >
              {copied ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy'}
            </button>
          </div>
        </div>
      )}

      <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Masked Key</th>
              <th className="px-4 py-3">Environment</th>
              <th className="px-4 py-3">Scopes</th>
              <th className="px-4 py-3">Status</th>
              {canWrite && <th className="px-4 py-3 text-right">Actions</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
            {keys.map((k) => (
              <tr key={k.id}>
                <td className="px-4 py-3 font-medium">{k.name}</td>
                <td className="px-4 py-3 font-mono text-xs text-slate-500">{k.maskedKey}</td>
                <td className="px-4 py-3 font-mono text-xs">{k.environmentType}</td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1">
                    {k.scopes.map((s) => (
                      <span key={s} className="px-1.5 py-0.5 text-[11px] font-mono rounded bg-slate-100 dark:bg-slate-800">{s}</span>
                    ))}
                  </div>
                </td>
                <td className="px-4 py-3">
                  <span className={`px-2 py-0.5 text-[11px] font-mono rounded-full ${
                    k.status === 'ACTIVE' ? 'bg-emerald-500/10 text-emerald-500' : 'bg-rose-500/10 text-rose-500'
                  }`}>{k.status}</span>
                </td>
                {canWrite && (
                  <td className="px-4 py-3 text-right space-x-2">
                    {k.status === 'ACTIVE' && (
                      <>
                        <button onClick={() => handleRotate(k.id)} title="Rotate Key" className="inline-flex items-center gap-1 text-xs text-indigo-500 hover:underline">
                          <RotateCw className="h-3.5 w-3.5" /> Rotate
                        </button>
                        <button onClick={() => setRevokeTarget(k)} title="Revoke Key" className="inline-flex items-center gap-1 text-xs text-rose-500 hover:underline">
                          <Ban className="h-3.5 w-3.5" /> Revoke
                        </button>
                      </>
                    )}
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6">
            <div className="flex items-center gap-2 mb-4">
              <KeyRound className="h-5 w-5 text-indigo-500" />
              <h2 className="text-lg font-semibold">Generate API Key</h2>
            </div>
            <form onSubmit={handleSubmit(onCreate)} className="space-y-4">
              <div>
                <label htmlFor="keyName" className="block text-xs font-medium mb-1">Key Name</label>
                <input id="keyName" {...register('name', { required: true })} placeholder="CI/CD Runner Key" className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
              <div>
                <label htmlFor="keyEnv" className="block text-xs font-medium mb-1">Environment</label>
                <select id="keyEnv" {...register('environmentId', { required: true })} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2 text-sm">
                  {envs.map((e) => (
                    <option key={e.id} value={e.id}>{e.name} ({e.environmentType})</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1.5">Allowed Scopes</label>
                <div className="grid grid-cols-2 gap-2">
                  {AVAILABLE_SCOPES.map((s) => (
                    <label key={s} className="flex items-center gap-2 text-xs font-mono">
                      <input type="checkbox" checked={selectedScopes.includes(s)} onChange={() => toggleScope(s)} />
                      {s}
                    </label>
                  ))}
                </div>
              </div>
              <div>
                <label htmlFor="expiresAt" className="block text-xs font-medium mb-1">Expiration (optional)</label>
                <input id="expiresAt" type="datetime-local" {...register('expiresAt')} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setShowModal(false)} className="px-4 py-2 text-sm rounded-lg border border-slate-300 dark:border-slate-700">Cancel</button>
                <button type="submit" className="px-4 py-2 text-sm rounded-lg bg-indigo-600 text-white font-medium">Generate Key</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={!!revokeTarget}
        title="Revoke API Key"
        message={`Immediately revoke "${revokeTarget?.name}" (${revokeTarget?.maskedKey})? Any clients using it will receive HTTP 401.`}
        confirmLabel="Revoke Key"
        onConfirm={confirmRevoke}
        onCancel={() => setRevokeTarget(null)}
      />
    </div>
  );
}
