import { HeartPulse } from 'lucide-react';

export default function BrandMark({ dark = false, subtitle = null }) {
  return (
    <div className="flex items-center gap-2.5">
      <div
        className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-lg ${
          dark ? 'bg-brand-600 text-white' : 'bg-brand-700 text-white'
        }`}
      >
        <HeartPulse className="h-5 w-5" aria-hidden="true" />
      </div>
      <div className="min-w-0 leading-tight">
        <p className={`text-base font-bold tracking-tight ${dark ? 'text-white' : 'text-slate-900'}`}>
          OpenHCMS
        </p>
        {subtitle && (
          <p className={`truncate text-xs ${dark ? 'text-slate-400' : 'text-slate-500'}`}>
            {subtitle}
          </p>
        )}
      </div>
    </div>
  );
}
