import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Lock } from 'lucide-react';
import PublicLayout from '../../components/layout/PublicLayout';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import { useAuth } from '../../context/AuthContext';
import { extractApiError } from '../../api/endpoints';

export default function LoginPage() {
  const { t } = useTranslation();
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = location.state?.from?.pathname || '/app';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [organizationSlug, setOrganizationSlug] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');

    if (!email.trim()) {
      setError(t('auth.emailRequired'));
      return;
    }
    if (!password) {
      setError(t('auth.passwordRequired'));
      return;
    }

    setSubmitting(true);
    try {
      await login({
        email: email.trim(),
        password,
        organizationSlug: organizationSlug.trim() || undefined,
      });
      navigate(from, { replace: true });
    } catch (err) {
      const apiErr = extractApiError(err, t('common.errorGeneric'));
      if (apiErr.code === 'ACCOUNT_LOCKED') {
        setError(t('auth.accountLocked'));
      } else if (apiErr.code === 'UNAUTHORIZED') {
        setError(t('auth.invalidCredentials'));
      } else {
        setError(apiErr.message);
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <PublicLayout>
      <div className="mx-auto flex max-w-md flex-col justify-center px-4 py-14 sm:px-6 sm:py-20">
        <div className="hcms-card p-6 sm:p-8">
          <div className="mb-6 flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-50 text-brand-700">
              <Lock className="h-5 w-5" aria-hidden="true" />
            </div>
            <div>
              <h1 className="text-xl font-bold text-slate-900">{t('auth.loginTitle')}</h1>
              <p className="text-sm text-slate-500">{t('auth.loginSubtitle')}</p>
            </div>
          </div>

          {error && (
            <Alert variant="error" className="mb-5">
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} className="space-y-4" noValidate>
            <div>
              <label htmlFor="login-email" className="hcms-label">
                {t('auth.email')}
              </label>
              <input
                id="login-email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="hcms-input"
                placeholder="admin@hospital.org"
                required
              />
            </div>

            <div>
              <label htmlFor="login-password" className="hcms-label">
                {t('auth.password')}
              </label>
              <input
                id="login-password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="hcms-input"
                required
              />
            </div>

            <div>
              <label htmlFor="login-org-slug" className="hcms-label">
                {t('auth.orgSlug')}
              </label>
              <input
                id="login-org-slug"
                type="text"
                value={organizationSlug}
                onChange={(e) => setOrganizationSlug(e.target.value)}
                className="hcms-input"
                placeholder={t('auth.orgSlugPlaceholder')}
              />
            </div>

            <button type="submit" disabled={submitting} className="hcms-btn-primary w-full">
              {submitting ? (
                <>
                  <Spinner size="sm" className="border-white/30 border-t-white" />
                  {t('auth.signingIn')}
                </>
              ) : (
                t('common.signIn')
              )}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-slate-600">
            {t('auth.needSetup')}{' '}
            <Link to="/setup" className="font-semibold text-brand-700 hover:text-brand-800">
              {t('auth.goToSetup')}
            </Link>
          </p>
        </div>
      </div>
    </PublicLayout>
  );
}
