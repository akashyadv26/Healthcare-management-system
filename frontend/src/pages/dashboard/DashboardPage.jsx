import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  Building2,
  GitBranch,
  ShieldCheck,
  Activity,
  ScrollText,
  KeyRound,
  ArrowRight,
} from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Badge from '../../components/ui/Badge';
import { useAuth } from '../../context/AuthContext';
import { healthApi } from '../../api/endpoints';
import { formatNumber } from '../../utils/formatters';

export default function DashboardPage() {
  const { t, i18n } = useTranslation();
  const { user, hasPermission } = useAuth();
  const [health, setHealth] = useState(null);

  useEffect(() => {
    healthApi
      .getStatus()
      .then((data) => setHealth(data))
      .catch(() => setHealth(null));
  }, []);

  const stats = [
    {
      label: t('dashboard.orgLabel'),
      value: user?.organization?.name || 'Platform',
      sub: user?.organization ? t(`setup.orgTypes.${user.organization.organizationType}`) : null,
      icon: Building2,
    },
    {
      label: t('dashboard.branchLabel'),
      value: user?.defaultBranch?.name || '—',
      sub: user?.defaultBranch?.code || null,
      icon: GitBranch,
    },
    {
      label: t('dashboard.permissionsCount'),
      value: formatNumber(user?.permissions?.length || 0, i18n.language),
      sub: `${user?.roles?.length || 0} ${t('rbac.rolesTab').toLowerCase()}`,
      icon: ShieldCheck,
    },
    {
      label: t('dashboard.apiStatus'),
      value: health?.status || '—',
      sub: health?.deploymentMode || null,
      icon: Activity,
    },
  ];

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">
              {t('dashboard.welcome', { name: user?.fullName || '' })}
            </h1>
            <div className="mt-2 flex flex-wrap items-center gap-2">
              <Badge variant="brand">{t('dashboard.phaseBadge')}</Badge>
              {(user?.roles || []).map((role) => (
                <Badge key={role} variant="neutral">
                  {role}
                </Badge>
              ))}
            </div>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {stats.map((stat) => {
            const Icon = stat.icon;
            return (
              <div key={stat.label} className="hcms-card p-5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-medium text-slate-500">{stat.label}</span>
                  <Icon className="h-4 w-4 text-brand-700" aria-hidden="true" />
                </div>
                <p className="mt-2 truncate text-lg font-bold text-slate-900">{stat.value}</p>
                {stat.sub && <p className="mt-0.5 truncate text-xs text-slate-500">{stat.sub}</p>}
              </div>
            );
          })}
        </div>

        <div className="grid gap-6 lg:grid-cols-3">
          <section className="hcms-card p-6 lg:col-span-2">
            <h2 className="text-base font-semibold text-slate-900">{t('dashboard.roadmapTitle')}</h2>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">{t('dashboard.roadmapDesc')}</p>
            {health?.supportedLanguages && (
              <div className="mt-4 flex flex-wrap items-center gap-2">
                <span className="text-xs font-medium text-slate-500">{t('common.language')}:</span>
                {health.supportedLanguages.map((code) => (
                  <Badge key={code} variant="success">
                    {code.toUpperCase()}
                  </Badge>
                ))}
              </div>
            )}
          </section>

          <section className="hcms-card p-6">
            <h2 className="text-base font-semibold text-slate-900">{t('dashboard.quickActions')}</h2>
            <div className="mt-4 space-y-2.5">
              {hasPermission('role:read') && (
                <Link
                  to="/app/rbac"
                  className="flex items-center justify-between rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm font-medium text-slate-700 transition-colors hover:border-brand-300 hover:bg-brand-50/50 hover:text-brand-800"
                >
                  <span className="flex items-center gap-2.5">
                    <ShieldCheck className="h-4 w-4 text-brand-700" aria-hidden="true" />
                    {t('nav.rolesPermissions')}
                  </span>
                  <ArrowRight className="h-4 w-4 opacity-60" aria-hidden="true" />
                </Link>
              )}
              {hasPermission('audit:read') && (
                <Link
                  to="/app/audit-logs"
                  className="flex items-center justify-between rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm font-medium text-slate-700 transition-colors hover:border-brand-300 hover:bg-brand-50/50 hover:text-brand-800"
                >
                  <span className="flex items-center gap-2.5">
                    <ScrollText className="h-4 w-4 text-brand-700" aria-hidden="true" />
                    {t('nav.auditLogs')}
                  </span>
                  <ArrowRight className="h-4 w-4 opacity-60" aria-hidden="true" />
                </Link>
              )}
              <Link
                to="/app/account"
                className="flex items-center justify-between rounded-lg border border-slate-200 px-3.5 py-2.5 text-sm font-medium text-slate-700 transition-colors hover:border-brand-300 hover:bg-brand-50/50 hover:text-brand-800"
              >
                <span className="flex items-center gap-2.5">
                  <KeyRound className="h-4 w-4 text-brand-700" aria-hidden="true" />
                  {t('nav.account')}
                </span>
                <ArrowRight className="h-4 w-4 opacity-60" aria-hidden="true" />
              </Link>
            </div>
          </section>
        </div>
      </div>
    </AppShell>
  );
}
