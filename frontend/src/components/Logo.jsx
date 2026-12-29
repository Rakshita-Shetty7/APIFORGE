import React from 'react';

export function Logo({ className = '' }) {
  return (
    <div className={`flex items-center gap-2.5 ${className}`}>
      <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-white shadow-sm">
        <svg viewBox="0 0 24 24" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
          <polyline points="4 17 10 11 4 5" />
          <line x1="12" y1="19" x2="20" y2="19" />
        </svg>
      </div>
      <div className="leading-none">
        <span className="font-semibold tracking-tight text-white text-base">APIForge</span>
        <span className="block text-[10px] font-mono text-slate-400 tracking-wider uppercase mt-0.5">Gateway &amp; Keys</span>
      </div>
    </div>
  );
}
