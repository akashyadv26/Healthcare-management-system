import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { extractApiError, rbacApi } from '../../api/endpoints';

export default function RbacCatalogPage() {
  const { t } = useTranslation();
  const [tab, setTab] = useState('roles');
  const [roles, setRoles] = useState([]);
  const [permissions, setPermissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    Promise.all([rbacApi.listRoles(), rbacApi.listPermissions()])
      .then(([r, p]) => {
        setRoles(r || []);
        setPermissions(p || []);
      })
      .catch((err) => setError(extractApiError(err, t('common.errorGeneric')).message))
      .finally(() => setLoading(false));
  }, [t]);

  return (
    <AppShell>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">{t('rbac.title')}</h1>
          <p className="mt-1 text-sm text-slate-600">{t('rbac.subtitle')}</p>
        </div>

        <div className="flex gap-2 border-b border-slate-200">
          <button
            type="button"
            onClick={() => setTab('roles')}
            className={`border-b-2 px-4 py-2.5 text-sm font-medium transition-colors ${
              tab === 'roles'
                ? 'border-brand-700 text-brand-800'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            {t('rbac.rolesTab')} ({roles.length})
          </button>
          <button
            type="button"
            onClick={() => setTab('permissions')}
            className={`border-b-2 px-4 py-2.5 text-sm font-medium transition-colors ${
              tab === 'permissions'
                ? 'border-brand-700 text-brand-800'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            {t('rbac.permissionsTab')} ({permissions.length})
          </button>
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        {loading ? (
          <div className="flex justify-center py-12">
            <Spinner size="lg" />
          </div>
        ) : tab === 'roles' ? (
          <div className="grid gap-4 md:grid-cols-2">
            {roles.map((role) => (
              <div key={role.id} className="hcms-card p-5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h2 className="text-base font-semibold text-slate-900">{role.name}</h2>
                    <p className="font-mono text-xs text-slate-500">{role.code}</p>
                  </div>
                  <Badge variant={role.system ? 'brand' : 'neutral'}>
                    {role.system ? t('rbac.systemRole') : t('rbac.customRole')}
                  </Badge>
                </div>
                <p className="mt-2 text-sm text-slate-600">{role.description}</p>
                <div className="mt-4 flex flex-wrap gap-1.5">
                  {role.permissions.map((perm) => (
                    <span
                      key={perm}
                      className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] text-slate-700"
                    >
                      {perm}
                    </span>
                  ))}
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="hcms-card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3">{t('rbac.module')}</th>
                    <th className="px-4 py-3">{t('rbac.code')}</th>
                    <th className="px-4 py-3">{t('rbac.description')}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {permissions.map((perm) => (
                    <tr key={perm.id} className="hover:bg-slate-50/70">
                      <td className="whitespace-nowrap px-4 py-3">
                        <Badge variant="neutral">{perm.moduleName}</Badge>
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 font-mono text-xs text-slate-800">
                        {perm.code}
                      </td>
                      <td className="px-4 py-3 text-slate-600">{perm.description}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </AppShell>
  );
}
