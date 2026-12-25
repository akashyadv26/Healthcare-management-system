import { useState } from 'react';
import { NavLink, Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  LayoutDashboard,
  ShieldCheck,
  ScrollText,
  KeyRound,
  LogOut,
  Menu,
  X,
  Building2,
  GitBranch,
  UserCog,
  Settings,
  Globe,
  Users,
  CalendarClock,
  ExternalLink,
} from 'lucide-react';
import BrandMark from '../ui/BrandMark';
import LanguageSwitcher from '../common/LanguageSwitcher';
import { useAuth } from '../../context/AuthContext';

export default function AppShell({ children }) {
  const { t } = useTranslation();
  const { user, logout, hasPermission } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const navItems = [
    { to: '/app', label: t('nav.overview'), icon: LayoutDashboard, end: true, show: true },
    { to: '/app/patients', label: t('nav.patients'), icon: Users, show: hasPermission('patient:read') },
    { to: '/app/doctors', label: 'Doctors', icon: UserCog, show: hasPermission('doctor:read') },
    { to: '/app/appointments', label: t('nav.appointments'), icon: CalendarClock, show: hasPermission('appointment:read') },
    { to: '/app/operations', label: 'Lab, Billing & Alerts', icon: Settings, show: hasPermission('billing:read') || hasPermission('lab:read') || hasPermission('notification:read') },
    { to: '/app/services-pricing', label: 'Services & Pricing', icon: Settings, show: hasPermission('pricing:read') },
    { to: '/app/website', label: t('nav.publicWebsite'), icon: Globe, show: hasPermission('content:read') },
    { to: '/app/organizations', label: t('nav.organizations'), icon: Building2, show: hasPermission('org:read') },
    { to: '/app/branches', label: 'Branches', icon: GitBranch, show: hasPermission('branch:read') },
    { to: '/app/users', label: 'Users', icon: UserCog, show: hasPermission('user:read') },
    { to: '/app/settings', label: 'Settings', icon: Settings, show: hasPermission('settings:read') },
    { to: '/app/rbac', label: t('nav.rolesPermissions'), icon: ShieldCheck, show: hasPermission('role:read') },
    { to: '/app/audit-logs', label: t('nav.auditLogs'), icon: ScrollText, show: hasPermission('audit:read') },
    { to: '/app/account', label: t('nav.account'), icon: KeyRound, show: true },
  ].filter((item) => item.show);

  const plannedItems = [];

  async function handleLogout() {
    await logout(false);
    navigate('/login');
  }

  const sidebarContent = (
    <div className="flex h-full flex-col bg-slate-900 text-slate-200">
      <div className="flex items-center justify-between border-b border-slate-800 px-5 py-4">
        <Link to="/app" onClick={() => setSidebarOpen(false)}>
          <BrandMark dark subtitle={user?.organization?.name || t('app.tagline')} />
        </Link>
        <button
          type="button"
          className="rounded-md p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
          onClick={() => setSidebarOpen(false)}
          aria-label="Close navigation"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4">
        <ul className="space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <li key={item.to}>
                <NavLink
                  to={item.to}
                  end={item.end}
                  onClick={() => setSidebarOpen(false)}
                  className={({ isActive }) =>
                    `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors ${
                      isActive
                        ? 'bg-brand-700 text-white'
                        : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                    }`
                  }
                >
                  <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span className="truncate">{item.label}</span>
                </NavLink>
              </li>
            );
          })}
        </ul>

        <div className="mt-7 border-t border-slate-800 pt-5">
          <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
            {t('nav.plannedSection')}
          </p>
          <ul className="mt-2 space-y-1">
            {plannedItems.map((item) => {
              const Icon = item.icon;
              return (
                <li
                  key={item.label}
                  className="flex items-center justify-between rounded-lg px-3 py-2 text-xs text-slate-500"
                >
                  <span className="flex items-center gap-3 truncate">
                    <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                    <span className="truncate">{item.label}</span>
                  </span>
                  <span className="rounded bg-slate-800 px-1.5 py-0.5 text-[10px] font-semibold text-slate-400">
                    {item.phase}
                  </span>
                </li>
              );
            })}
          </ul>
        </div>
      </nav>

      <div className="border-t border-slate-800 p-3">
        <Link
          to="/"
          className="mb-1 flex items-center gap-3 rounded-lg px-3 py-2 text-xs font-medium text-slate-400 transition-colors hover:bg-slate-800 hover:text-slate-200"
        >
          <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
          <span>{t('common.home')}</span>
        </Link>
        <button
          type="button"
          onClick={handleLogout}
          className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-slate-300 transition-colors hover:bg-slate-800 hover:text-rose-300"
        >
          <LogOut className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{t('common.signOut')}</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-surface-muted">
      {/* Desktop Sidebar */}
      <aside className="hidden w-64 shrink-0 lg:block">{sidebarContent}</aside>

      {/* Mobile Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-900/60"
            onClick={() => setSidebarOpen(false)}
            aria-hidden="true"
          />
          <aside className="relative z-50 w-64 max-w-[80vw] shadow-xl">{sidebarContent}</aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-10 flex h-16 items-center justify-between gap-4 border-b border-slate-200 bg-white px-4 sm:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 lg:hidden"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="min-w-0">
              <p className="truncate text-sm font-semibold text-slate-900">
                {user?.organization?.name || 'OpenHCMS'}
              </p>
              <p className="truncate text-xs text-slate-500">
                {user?.defaultBranch?.name ? `${user.defaultBranch.name} · ` : ''}
                {user?.email}
              </p>
            </div>
          </div>

          <div className="flex shrink-0 items-center gap-3">
            <LanguageSwitcher id="app-language-selector" />
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 p-4 sm:p-6 lg:p-8">{children}</main>
      </div>
    </div>
  );
}
