import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import { authApi, extractApiError } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

export default function AccountSecurityPage() {
  const { t } = useTranslation();
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleChangePassword(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);
    try {
      await authApi.changePassword({ currentPassword, newPassword });
      setSuccess(t('account.passwordUpdated'));
      setCurrentPassword('');
      setNewPassword('');
      await logout(false);
      navigate('/login', { replace: true });
    } catch (err) {
      const apiErr = extractApiError(err, t('common.errorGeneric'));
      setError(apiErr.details?.newPassword || apiErr.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRevokeAll() {
    await logout(true);
    navigate('/login', { replace: true });
  }

  return (
    <AppShell>
      <div className="max-w-xl space-y-6">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">{t('account.title')}</h1>
          <p className="mt-1 text-sm text-slate-600">{t('account.subtitle')}</p>
        </div>

        <section className="hcms-card p-6">
          {error && (
            <Alert variant="error" className="mb-4">
              {error}
            </Alert>
          )}
          {success && (
            <Alert variant="success" className="mb-4">
              {success}
            </Alert>
          )}

          <form onSubmit={handleChangePassword} className="space-y-4">
            <div>
              <label htmlFor="acct-current-password" className="hcms-label">
                {t('account.currentPassword')}
              </label>
              <input
                id="acct-current-password"
                type="password"
                className="hcms-input"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                required
              />
            </div>

            <div>
              <label htmlFor="acct-new-password" className="hcms-label">
                {t('account.newPassword')}
              </label>
              <input
                id="acct-new-password"
                type="password"
                className="hcms-input"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
              />
              <p className="mt-1 text-xs text-slate-500">{t('setup.passwordHint')}</p>
            </div>

            <div className="flex flex-wrap items-center gap-3 pt-2">
              <button type="submit" disabled={submitting} className="hcms-btn-primary">
                {t('account.changePassword')}
              </button>
              <button type="button" onClick={handleRevokeAll} className="hcms-btn-secondary">
                {t('account.revokeAllSessions')}
              </button>
            </div>
          </form>
        </section>
      </div>
    </AppShell>
  );
}
