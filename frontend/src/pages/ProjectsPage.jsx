import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useDispatch, useSelector } from 'react-redux';
import { apiClient } from '../api/client';
import { addToast, setSelectedProjectId } from '../store/uiSlice';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { Plus, Archive, Server, KeyRound } from 'lucide-react';

export function ProjectsPage() {
  const dispatch = useDispatch();
  const { user } = useSelector((s) => s.auth);
  const isAdmin = user?.globalRole === 'ADMIN';
  const [projects, setProjects] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [archiveTarget, setArchiveTarget] = useState(null);
  const { register, handleSubmit, reset, formState: { errors } } = useForm();

  const loadProjects = () => {
    setLoading(true);
    apiClient.get('/api/projects')
      .then((res) => setProjects(res.data))
      .catch(() => dispatch(addToast({ type: 'error', message: 'Failed to load projects' })))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadProjects(); }, []);

  const onCreate = async (data) => {
    try {
      const res = await apiClient.post('/api/projects', data);
      dispatch(addToast({ message: `Project "${res.data.name}" created` }));
      dispatch(setSelectedProjectId(res.data.id));
      reset();
      setShowModal(false);
      loadProjects();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to create project' }));
    }
  };

  const confirmArchive = async () => {
    try {
      await apiClient.delete(`/api/projects/${archiveTarget.id}`);
      dispatch(addToast({ message: `Project "${archiveTarget.name}" archived` }));
      setArchiveTarget(null);
      loadProjects();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to archive project' }));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold">Projects</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">Manage API services, environments, and access boundaries.</p>
        </div>
        {isAdmin && (
          <button
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium"
          >
            <Plus className="h-4 w-4" /> New Project
          </button>
        )}
      </div>

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {[1, 2, 3].map((i) => <div key={i} className="h-40 rounded-xl bg-slate-200 dark:bg-slate-800 animate-pulse" />)}
        </div>
      ) : projects.length === 0 ? (
        <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 p-10 text-center text-sm text-slate-500">
          No projects assigned to your account.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {projects.map((p) => (
            <div key={p.id} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 flex flex-col justify-between">
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-semibold text-base">{p.name}</h3>
                    <span className="font-mono text-xs text-slate-400">{p.slug}</span>
                  </div>
                  <span className={`px-2 py-0.5 text-[11px] font-mono rounded-full ${
                    p.status === 'ACTIVE' ? 'bg-emerald-500/10 text-emerald-500' : 'bg-slate-500/10 text-slate-400'
                  }`}>
                    {p.status}
                  </span>
                </div>
                <p className="mt-3 text-sm text-slate-600 dark:text-slate-400 line-clamp-2">{p.description || 'No description provided.'}</p>
              </div>

              <div className="mt-5 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
                <div className="flex items-center gap-4">
                  <span className="inline-flex items-center gap-1"><Server className="h-3.5 w-3.5" /> {p.environmentCount} envs</span>
                  <span className="inline-flex items-center gap-1"><KeyRound className="h-3.5 w-3.5" /> {p.activeKeyCount} keys</span>
                </div>
                {isAdmin && p.status === 'ACTIVE' && (
                  <button
                    onClick={() => setArchiveTarget(p)}
                    className="inline-flex items-center gap-1 text-rose-500 hover:text-rose-400"
                  >
                    <Archive className="h-3.5 w-3.5" /> Archive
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
            <h2 className="text-lg font-semibold mb-4">Create New Project</h2>
            <form onSubmit={handleSubmit(onCreate)} className="space-y-4">
              <div>
                <label htmlFor="projectName" className="block text-xs font-medium mb-1">Project Name</label>
                <input
                  id="projectName"
                  {...register('name', { required: 'Project name is required' })}
                  placeholder="Orders API"
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
                />
                {errors.name && <p className="mt-1 text-xs text-rose-500">{errors.name.message}</p>}
              </div>
              <div>
                <label htmlFor="projectDesc" className="block text-xs font-medium mb-1">Description</label>
                <textarea
                  id="projectDesc"
                  rows={3}
                  {...register('description')}
                  placeholder="Order lifecycle and fulfillment endpoints"
                  className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setShowModal(false)} className="px-4 py-2 text-sm rounded-lg border border-slate-300 dark:border-slate-700">Cancel</button>
                <button type="submit" className="px-4 py-2 text-sm rounded-lg bg-indigo-600 text-white font-medium">Create Project</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={!!archiveTarget}
        title="Archive Project"
        message={`Archive "${archiveTarget?.name}"? Usage logs and audit history will be preserved.`}
        confirmLabel="Archive Project"
        onConfirm={confirmArchive}
        onCancel={() => setArchiveTarget(null)}
      />
    </div>
  );
}
