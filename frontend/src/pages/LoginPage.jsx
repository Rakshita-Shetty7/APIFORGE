import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { loginUser, registerUser, clearAuthError } from '../store/authSlice';
import { Logo } from '../components/Logo';
import { Shield, Code2, Eye } from 'lucide-react';

export function LoginPage() {
  const [mode, setMode] = useState('login');
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { loading, error } = useSelector((s) => s.auth);
  const { register, handleSubmit, formState: { errors } } = useForm();

  const onSubmit = async (data) => {
    const action = mode === 'login' ? loginUser(data) : registerUser(data);
    const res = await dispatch(action);
    if (!res.error) {
      navigate('/');
    }
  };

  const handleDemoLogin = async (email) => {
    const res = await dispatch(loginUser({ email, password: 'Demo@12345' }));
    if (!res.error) {
      navigate('/');
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-950 text-slate-100 p-4">
      <div className="w-full max-w-md space-y-6">
        <div className="flex flex-col items-center text-center">
          <Logo />
          <p className="mt-3 text-sm text-slate-400">Build. Secure. Manage. Monitor.</p>
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-900 p-6 shadow-xl space-y-5">
          <div className="flex rounded-lg bg-slate-950 p-1 border border-slate-800">
            <button
              type="button"
              onClick={() => { setMode('login'); dispatch(clearAuthError()); }}
              className={`flex-1 py-1.5 text-sm font-medium rounded-md transition-colors ${mode === 'login' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'}`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => { setMode('register'); dispatch(clearAuthError()); }}
              className={`flex-1 py-1.5 text-sm font-medium rounded-md transition-colors ${mode === 'register' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'}`}
            >
              Register
            </button>
          </div>

          {error && (
            <div role="alert" className="rounded-lg bg-rose-950/70 border border-rose-800 px-3.5 py-2.5 text-sm text-rose-200">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            {mode === 'register' && (
              <div>
                <label htmlFor="fullName" className="block text-xs font-medium text-slate-300 mb-1">Full Name</label>
                <input
                  id="fullName"
                  {...register('fullName', { required: 'Full name is required', minLength: { value: 2, message: 'Min 2 characters' } })}
                  placeholder="Alex Rivera"
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                {errors.fullName && <p className="mt-1 text-xs text-rose-400">{errors.fullName.message}</p>}
              </div>
            )}

            <div>
              <label htmlFor="email" className="block text-xs font-medium text-slate-300 mb-1">Email</label>
              <input
                id="email"
                type="email"
                {...register('email', { required: 'Email is required' })}
                placeholder="admin@apiforge.demo"
                className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
              {errors.email && <p className="mt-1 text-xs text-rose-400">{errors.email.message}</p>}
            </div>

            <div>
              <label htmlFor="password" className="block text-xs font-medium text-slate-300 mb-1">Password</label>
              <input
                id="password"
                type="password"
                {...register('password', { required: 'Password is required', minLength: { value: 8, message: 'Min 8 characters' } })}
                placeholder="••••••••"
                className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
              {errors.password && <p className="mt-1 text-xs text-rose-400">{errors.password.message}</p>}
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-60 text-sm font-semibold text-white transition-colors"
            >
              {loading ? 'Authenticating...' : mode === 'login' ? 'Sign In to Workspace' : 'Create Account'}
            </button>
          </form>

          <div className="pt-4 border-t border-slate-800">
            <p className="text-xs font-medium text-slate-400 mb-2.5">One-Click Demo Access (Dev Profile)</p>
            <div className="grid grid-cols-3 gap-2">
              <button
                type="button"
                onClick={() => handleDemoLogin('admin@apiforge.demo')}
                className="flex flex-col items-center gap-1 p-2.5 rounded-lg border border-slate-800 bg-slate-950 hover:border-indigo-500/60 text-xs transition-colors"
              >
                <Shield className="h-4 w-4 text-indigo-400" />
                <span className="font-medium">Admin</span>
              </button>
              <button
                type="button"
                onClick={() => handleDemoLogin('developer@apiforge.demo')}
                className="flex flex-col items-center gap-1 p-2.5 rounded-lg border border-slate-800 bg-slate-950 hover:border-indigo-500/60 text-xs transition-colors"
              >
                <Code2 className="h-4 w-4 text-emerald-400" />
                <span className="font-medium">Developer</span>
              </button>
              <button
                type="button"
                onClick={() => handleDemoLogin('viewer@apiforge.demo')}
                className="flex flex-col items-center gap-1 p-2.5 rounded-lg border border-slate-800 bg-slate-950 hover:border-indigo-500/60 text-xs transition-colors"
              >
                <Eye className="h-4 w-4 text-amber-400" />
                <span className="font-medium">Viewer</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
