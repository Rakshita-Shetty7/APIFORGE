import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { apiClient } from '../api/client';
import { updateUserProfileLocal } from '../store/authSlice';
import { addToast } from '../store/uiSlice';

export function SettingsPage() {
  const dispatch = useDispatch();
  const { user } = useSelector((s) => s.auth);
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const saveProfile = async (e) => {
    e.preventDefault();
    try {
      const res = await apiClient.put('/api/users/me', { fullName });
      dispatch(updateUserProfileLocal(res.data));
      dispatch(addToast({ message: 'Profile updated' }));
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to update profile' }));
    }
  };

  const changePassword = async (e) => {
    e.preventDefault();
    try {
      await apiClient.post('/api/users/me/password', { currentPassword, newPassword });
      setCurrentPassword('');
      setNewPassword('');
      dispatch(addToast({ message: 'Password updated successfully' }));
    } catch (err) {
      dispatch(addToast({ type: 'error', message: err.response?.data?.message || 'Failed to change password' }));
    }
  };

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-xl font-semibold">Settings</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">Manage your profile and account credentials.</p>
      </div>

      <form onSubmit={saveProfile} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
        <h2 className="text-sm font-semibold">Profile Information</h2>
        <div>
          <label className="block text-xs font-medium mb-1">Full Name</label>
          <input value={fullName} onChange={(e) => setFullName(e.target.value)} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>
        <div>
          <label className="block text-xs font-medium mb-1">Email</label>
          <input disabled value={user?.email || ''} className="w-full rounded-lg border border-slate-200 dark:border-slate-800 bg-slate-100 dark:bg-slate-950 px-3 py-2 text-sm text-slate-500" />
        </div>
        <button type="submit" className="px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium">Save Profile</button>
      </form>

      <form onSubmit={changePassword} className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
        <h2 className="text-sm font-semibold">Change Password</h2>
        <div>
          <label className="block text-xs font-medium mb-1">Current Password</label>
          <input type="password" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>
        <div>
          <label className="block text-xs font-medium mb-1">New Password (min 8 chars)</label>
          <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} className="w-full rounded-lg border border-slate-300 dark:border-slate-700 bg-transparent px-3 py-2 text-sm" />
        </div>
        <button type="submit" className="px-4 py-2 rounded-lg bg-indigo-600 text-white text-sm font-medium">Update Password</button>
      </form>
    </div>
  );
}
