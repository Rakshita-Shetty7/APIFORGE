import React, { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import {
  LayoutDashboard, FolderKanban, Server, KeyRound, Terminal,
  BarChart3, ScrollText, Users, ShieldCheck, Settings, LogOut,
  Sun, Moon, ChevronRight, Menu, X, CheckCircle2, AlertCircle
} from 'lucide-react';
import { Logo } from './Logo';
import { logout } from '../store/authSlice';
import { toggleTheme, setSelectedProjectId, setSelectedEnvironment, removeToast, resetUiState } from '../store/uiSlice';
import { apiClient } from '../api/client';

const navItems = [
  { to: '/', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/projects', label: 'Projects', icon: FolderKanban },
  { to: '/environments', label: 'Environments', icon: Server },
  { to: '/keys', label: 'API Keys', icon: KeyRound },
  { to: '/playground', label: 'API Playground', icon: Terminal },
  { to: '/analytics', label: 'Usage Analytics', icon: BarChart3 },
  { to: '/logs', label: 'Request Logs', icon: ScrollText },
  { to: '/team', label: 'Team & Permissions', icon: Users },
  { to: '/audit', label: 'Audit Logs', icon: ShieldCheck },
  { to: '/settings', label: 'Settings', icon: Settings },
];

const routeTitles = {
  '/': 'Overview',
  '/projects': 'Projects',
  '/environments': 'Environments',
  '/keys': 'API Keys',
  '/playground': 'API Playground',
  '/analytics': 'Usage Analytics',
  '/logs': 'Request Logs',
  '/team': 'Team & Permissions',
  '/audit': 'Audit Logs',
  '/settings': 'Settings',
};

export function Layout() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const { user } = useSelector((s) => s.auth);
  const { theme, selectedProjectId, selectedEnvironment, toasts } = useSelector((s) => s.ui);
  const [projects, setProjects] = useState([]);
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    apiClient.get('/api/projects').then((res) => {
      setProjects(res.data);
      if (!selectedProjectId && res.data.length > 0) {
        dispatch(setSelectedProjectId(res.data[0].id));
      }
    }).catch(() => {});
  }, [dispatch, selectedProjectId]);

  useEffect(() => {
    if (toasts.length === 0) return;
    const timer = setTimeout(() => {
      dispatch(removeToast(toasts[0].id));
    }, 4000);
    return () => clearTimeout(timer);
  }, [toasts, dispatch]);

  const handleLogout = () => {
    dispatch(logout());
    dispatch(resetUiState());
    navigate('/login');
  };

  const currentTitle = routeTitles[location.pathname] || 'Dashboard';

  return (
    <div className="flex h-screen overflow-hidden bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100">
      {/* Sidebar */}
      <aside className={`fixed inset-y-0 left-0 z-40 w-64 bg-slate-900 border-r border-slate-800 flex flex-col transition-transform lg:static lg:translate-x-0 ${mobileOpen ? 'translate-x-0' : '-translate-x-full'}`}>
        <div className="flex h-16 items-center justify-between px-5 border-b border-slate-800">
          <Logo />
          <button onClick={() => setMobileOpen(false)} className="lg:hidden text-slate-400 hover:text-white">
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={() => setMobileOpen(false)}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-indigo-600 text-white'
                      : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800/70'
                  }`
                }
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="p-3 border-t border-slate-800">
          <button
            onClick={handleLogout}
            className="flex w-full items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium text-slate-400 hover:text-rose-400 hover:bg-slate-800/70 transition-colors"
          >
            <LogOut className="h-4 w-4" />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex flex-1 flex-col overflow-hidden">
        {/* Top Bar */}
        <header className="h-16 shrink-0 border-b border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900/60 px-4 lg:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <button onClick={() => setMobileOpen(true)} className="lg:hidden p-1.5 rounded-md text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800">
              <Menu className="h-5 w-5" />
            </button>
            <div className="flex items-center gap-1.5 text-sm">
              <span className="text-slate-500 dark:text-slate-400">APIForge</span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
              <span className="font-semibold text-slate-900 dark:text-white">{currentTitle}</span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            {/* Project Selector */}
            <select
              aria-label="Active Project"
              value={selectedProjectId || ''}
              onChange={(e) => dispatch(setSelectedProjectId(Number(e.target.value)))}
              className="hidden sm:block text-xs font-medium rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-2.5 py-1.5 focus:outline-none focus:ring-2 focus:ring-indigo-500"
            >
              {projects.map((p) => (
                <option key={p.id} value={p.id}>{p.name}</option>
              ))}
            </select>

            {/* Environment Selector */}
            <select
              aria-label="Active Environment"
              value={selectedEnvironment}
              onChange={(e) => dispatch(setSelectedEnvironment(e.target.value))}
              className="hidden md:block text-xs font-mono rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-2.5 py-1.5 focus:outline-none focus:ring-2 focus:ring-indigo-500"
            >
              <option value="DEVELOPMENT">DEVELOPMENT</option>
              <option value="STAGING">STAGING</option>
              <option value="PRODUCTION">PRODUCTION</option>
            </select>

            <button
              onClick={() => dispatch(toggleTheme())}
              aria-label="Toggle theme"
              className="p-2 rounded-lg border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
            >
              {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>

            <div className="flex items-center gap-2.5 pl-2 border-l border-slate-200 dark:border-slate-800">
              <div className="h-8 w-8 rounded-full bg-indigo-600 text-white flex items-center justify-center text-xs font-semibold">
                {user?.fullName?.split(' ').map((n) => n[0]).join('').slice(0, 2) || 'AF'}
              </div>
              <div className="hidden sm:block leading-tight">
                <div className="text-xs font-semibold">{user?.fullName}</div>
                <div className="text-[11px] font-mono text-indigo-600 dark:text-indigo-400">{user?.globalRole}</div>
              </div>
            </div>
          </div>
        </header>

        {/* Page Body */}
        <main className="flex-1 overflow-y-auto p-4 lg:p-6">
          <Outlet />
        </main>
      </div>

      {/* Toast Notifications */}
      <div className="fixed bottom-4 right-4 z-50 space-y-2 max-w-sm">
        {toasts.map((t) => (
          <div
            key={t.id}
            className={`flex items-center gap-2.5 px-4 py-3 rounded-lg shadow-lg border text-sm font-medium ${
              t.type === 'error'
                ? 'bg-rose-950 border-rose-800 text-rose-100'
                : 'bg-slate-900 border-slate-700 text-slate-100'
            }`}
          >
            {t.type === 'error' ? <AlertCircle className="h-4 w-4 text-rose-400 shrink-0" /> : <CheckCircle2 className="h-4 w-4 text-emerald-400 shrink-0" />}
            <span>{t.message}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
