import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useDispatch, useSelector } from 'react-redux';
import { apiClient } from '../api/client';
import { addToast } from '../store/uiSlice';
import { Plus, Power } from 'lucide-react';

export function EnvironmentsPage() {
  const dispatch = useDispatch();
  const { selectedProjectId } = useSelector((s) => s.ui);
  const { user } = useSelector((s) => s.auth);
  const canWrite = user?.globalRole !== 'VIEWER';
  const [envs, setEnvs] = useState([]);
  const [loading, setLoading] = useState(false);
  const [showModal, setShowModal] = useState(false);
  const { register, handleSubmit, reset } = useForm({
    defaultValues: { environmentType: 'DEVELOPMENT', rateLimit: 60 },
  });

  const loadEnvs = () => {
    if (!selectedProjectId) return;
    setLoading(true);
    apiClient.get(`/api/projects/${selectedProjectId}/environments`)
      .then((res) => setEnvs(res.data))
      .catch(() => dispatch(addToast({ type: 'error', message: 'Failed to load environments' })))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadEnvs(); }, [selectedProjectId]);

  const onCreate = async (data) => {
    try {
      await apiClient.post(`/api/projects/${selectedProjectId}/environments`, {
        ...data,
        rateLimit: Number(data.rateLimit),
      });
      dispatch(addToast({ message: 'Environment created' }));
      reset();
      setShowModal(false);
      loadEnvs();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to create environment' }));
    }
  };

  const toggleStatus = async (env) => {
    const next = env.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE';
    try {
      await apiClient.patch(`/api/environments/${env.id}/status`, { status: next });
      dispatch(addToast({ message: `${env.name} marked ${next}` }));
      loadEnvs();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to update status' }));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold">Environments</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">Configure isolated Development, Staging, and Production rate limits.</p>
        </div>
        {canWrite && selectedProjectId && (
          <button
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium"
          >
            <Plus className="h-4 w-4" /> Add Environment
          </button>
        )}
      </div>

      {loading ? (
        <div className="h-40 rounded-xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {envs.map((e) => (
            <div key={e.id} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
              <div className="flex items-center justify-between">
                <span className="font-mono text-xs font-semibold px-2 py-0.5 rounded bg-indigo-500/10 text-indigo-500">
                  {e.environmentType}
                </span>
                <span className={`text-xs font-mono ${e.status === 'ACTIVE' ? 'text-emerald-500' : 'text-slate-400'}`}>
                  {e.status}
                </span>
              </div>
              <div>
                <h3 className="font-semibold">{e.name}</h3>
                <p className="mt-1 text-xs font-mono text-slate-500 break-all">{e.baseUrl}</p>
              </div>
              <div className="pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs">
                <span className="font-mono">Rate Limit: <strong>{e.rateLimit}</strong> req/min</span>
                {canWrite && (
                  <button
                    onClick={() => toggleStatus(e)}
                    className="inline-flex items-center gap-1 text-slate-500 hover:text-indigo-500"
                  >
                    <Power className="h-3.5 w-3.5" /> {e.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6">
            <h2 className="text-lg font-semibold mb-4">Create Environment</h2>
            <form onSubmit={handleSubmit(onCreate)} className="space-y-4">
              <div>
                <label className="block text-xs font-medium mb-1">Name</label>
                <input {...register('name', { required: true })} placeholder="Development" className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Type</label>
                <select {...register('environmentType')} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2 text-sm">
                  <option value="DEVELOPMENT">DEVELOPMENT</option>
                  <option value="STAGING">STAGING</option>
                  <option value="PRODUCTION">PRODUCTION</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Base URL</label>
                <input {...register('baseUrl', { required: true })} defaultValue={`http://localhost:8080/gateway/${selectedProjectId}/development`} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm font-mono" />
              </div>
              <div>
                <label className="block text-xs font-medium mb-1">Rate Limit (requests/min)</label>
                <input type="number" {...register('rateLimit', { required: true, min: 1 })} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setShowModal(false)} className="px-4 py-2 text-sm rounded-lg border border-slate-300 dark:border-slate-700">Cancel</button>
                <button type="submit" className="px-4 py-2 text-sm rounded-lg bg-indigo-600 text-white font-medium">Save</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
