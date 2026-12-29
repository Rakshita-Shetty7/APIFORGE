import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useDispatch, useSelector } from 'react-redux';
import { apiClient } from '../api/client';
import { addToast } from '../store/uiSlice';
import { UserPlus, Trash2 } from 'lucide-react';

export function TeamPage() {
  const dispatch = useDispatch();
  const { selectedProjectId } = useSelector((s) => s.ui);
  const { user } = useSelector((s) => s.auth);
  const isAdmin = user?.globalRole === 'ADMIN';
  const [members, setMembers] = useState([]);
  const { register, handleSubmit, reset } = useForm({ defaultValues: { role: 'DEVELOPER' } });

  const loadMembers = () => {
    if (!selectedProjectId) return;
    apiClient.get(`/api/projects/${selectedProjectId}/members`)
      .then((res) => setMembers(res.data))
      .catch(() => {});
  };

  useEffect(() => { loadMembers(); }, [selectedProjectId]);

  const onAdd = async (data) => {
    try {
      await apiClient.post(`/api/projects/${selectedProjectId}/members`, data);
      dispatch(addToast({ message: 'Team member assigned' }));
      reset({ email: '', role: 'DEVELOPER' });
      loadMembers();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to add member' }));
    }
  };

  const onRoleChange = async (userId, role) => {
    try {
      await apiClient.patch(`/api/projects/${selectedProjectId}/members/${userId}`, { role });
      dispatch(addToast({ message: 'Permission updated' }));
      loadMembers();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to update role' }));
    }
  };

  const onRemove = async (userId) => {
    try {
      await apiClient.delete(`/api/projects/${selectedProjectId}/members/${userId}`);
      dispatch(addToast({ message: 'Member removed' }));
      loadMembers();
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to remove member' }));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold">Team &amp; Permissions</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">Manage project-level RBAC assignments (ADMIN, DEVELOPER, VIEWER).</p>
      </div>

      {isAdmin && selectedProjectId && (
        <form onSubmit={handleSubmit(onAdd)} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 flex flex-wrap gap-3 items-end">
          <div className="flex-1 min-w-[220px]">
            <label className="block text-xs font-medium mb-1">User Email</label>
            <input {...register('email', { required: true })} placeholder="developer@apiforge.demo" className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium mb-1">Role</label>
            <select {...register('role')} className="rounded-lg border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2 text-sm font-mono">
              <option value="DEVELOPER">DEVELOPER</option>
              <option value="VIEWER">VIEWER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </div>
          <button type="submit" className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium">
            <UserPlus className="h-4 w-4" /> Assign Member
          </button>
        </form>
      )}

      <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 dark:border-slate-800 text-xs uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Member</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Project Role</th>
              <th className="px-4 py-3">Assigned</th>
              {isAdmin && <th className="px-4 py-3 text-right">Action</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
            {members.map((m) => (
              <tr key={m.id}>
                <td className="px-4 py-3 font-medium">{m.fullName}</td>
                <td className="px-4 py-3 text-slate-500">{m.email}</td>
                <td className="px-4 py-3">
                  {isAdmin ? (
                    <select
                      value={m.role}
                      onChange={(e) => onRoleChange(m.userId, e.target.value)}
                      className="rounded border border-slate-300 dark:border-slate-700 bg-transparent px-2 py-1 text-xs font-mono"
                    >
                      <option value="ADMIN">ADMIN</option>
                      <option value="DEVELOPER">DEVELOPER</option>
                      <option value="VIEWER">VIEWER</option>
                    </select>
                  ) : (
                    <span className="font-mono text-xs">{m.role}</span>
                  )}
                </td>
                <td className="px-4 py-3 text-xs text-slate-400">{new Date(m.assignedAt).toLocaleDateString()}</td>
                {isAdmin && (
                  <td className="px-4 py-3 text-right">
                    <button onClick={() => onRemove(m.userId)} className="text-rose-500 hover:text-rose-400">
                      <Trash2 className="h-4 w-4 inline" />
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
