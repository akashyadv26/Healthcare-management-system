import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { RefreshCw } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { auditApi, extractApiError } from '../../api/endpoints';
import { formatDateTime } from '../../utils/formatters';

const OUTCOME_VARIANT = {
  SUCCESS: 'success',
  FAILURE: 'warning',
  DENIED: 'danger',
};

const KNOWN_ACTIONS = [
  'SETUP_INITIALIZED',
  'LOGIN_SUCCESS',
  'LOGIN_FAILURE',
  'ACCOUNT_LOCKED',
  'TOKEN_REUSE_DETECTED',
  'LOGOUT',
  'LOGOUT_ALL_SESSIONS',
  'PASSWORD_CHANGED',
];

export default function AuditLogsPage() {
  const { t, i18n } = useTranslation();
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);
  const [actionFilter, setActionFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchLogs = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await auditApi.listLogs({
        page,
        size: 15,
        action: actionFilter || undefined,
      });
      setData(res);
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    } finally {
      setLoading(false);
    }
  }, [page, actionFilter, t]);

  useEffect(() => {
    fetchLogs();
  }, [fetchLogs]);

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">{t('audit.title')}</h1>
            <p className="mt-1 text-sm text-slate-600">{t('audit.subtitle')}</p>
          </div>

          <div className="flex items-center gap-2.5">
            <select
              aria-label={t('audit.filterAction')}
              value={actionFilter}
              onChange={(e) => {
                setActionFilter(e.target.value);
                setPage(0);
              }}
              className="hcms-input w-auto py-2"
            >
              <option value="">{t('audit.allActions')}</option>
              {KNOWN_ACTIONS.map((a) => (
                <option key={a} value={a}>
                  {a}
                </option>
              ))}
            </select>
            <button type="button" onClick={fetchLogs} className="hcms-btn-secondary py-2">
              <RefreshCw className="h-4 w-4" aria-hidden="true" />
              <span className="hidden sm:inline">{t('common.refresh')}</span>
            </button>
          </div>
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        <div className="hcms-card overflow-hidden">
          {loading ? (
            <div className="flex justify-center py-12">
              <Spinner size="lg" />
            </div>
          ) : !data?.items?.length ? (
            <p className="py-12 text-center text-sm text-slate-500">{t('common.noData')}</p>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                    <tr>
                      <th className="px-4 py-3">{t('audit.timestamp')}</th>
                      <th className="px-4 py-3">{t('audit.action')}</th>
                      <th className="px-4 py-3">{t('audit.actor')}</th>
                      <th className="px-4 py-3">{t('audit.outcome')}</th>
                      <th className="px-4 py-3">{t('audit.ipAddress')}</th>
                      <th className="px-4 py-3">{t('audit.correlationId')}</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {data.items.map((log) => (
                      <tr key={log.id} className="hover:bg-slate-50/70">
                        <td className="whitespace-nowrap px-4 py-3 text-xs text-slate-600">
                          {formatDateTime(log.createdAt, i18n.language)}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 font-mono text-xs font-medium text-slate-900">
                          {log.action}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 text-slate-700">
                          {log.actorEmail || '—'}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3">
                          <Badge variant={OUTCOME_VARIANT[log.outcome] || 'neutral'}>
                            {log.outcome}
                          </Badge>
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 font-mono text-xs text-slate-500">
                          {log.ipAddress || '—'}
                        </td>
                        <td className="max-w-[160px] truncate px-4 py-3 font-mono text-[11px] text-slate-400">
                          {log.correlationId || '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {data.totalPages > 1 && (
                <div className="flex items-center justify-between border-t border-slate-200 px-4 py-3 text-xs text-slate-600">
                  <span>
                    {t('common.pageOf', { page: data.page + 1, total: data.totalPages })}
                  </span>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      disabled={!data.hasPrevious}
                      onClick={() => setPage((p) => Math.max(0, p - 1))}
                      className="hcms-btn-secondary py-1.5 px-3 text-xs"
                    >
                      {t('common.previous')}
                    </button>
                    <button
                      type="button"
                      disabled={!data.hasNext}
                      onClick={() => setPage((p) => p + 1)}
                      className="hcms-btn-secondary py-1.5 px-3 text-xs"
                    >
                      {t('common.next')}
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </AppShell>
  );
}
