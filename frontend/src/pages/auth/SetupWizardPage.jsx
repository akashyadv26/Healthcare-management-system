import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { CheckCircle2, Sparkles } from 'lucide-react';
import PublicLayout from '../../components/layout/PublicLayout';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import { extractApiError, setupApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

const ORG_TYPES = [
  'HOSPITAL',
  'PRIVATE_CLINIC',
  'NURSING_HOME',
  'DIAGNOSTIC_CENTRE',
  'DENTAL_CLINIC',
  'PHYSIOTHERAPY_CENTRE',
  'MULTI_SPECIALITY_CLINIC',
  'OTHER',
];

export default function SetupWizardPage() {
  const { t } = useTranslation();
  const { applyAuthSession } = useAuth();
  const navigate = useNavigate();

  const [statusLoading, setStatusLoading] = useState(true);
  const [status, setStatus] = useState(null);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    organizationName: '',
    organizationSlug: '',
    organizationType: 'HOSPITAL',
    defaultLanguageCode: 'mr',
    mainBranchName: 'Main Branch',
    mainBranchCode: 'MAIN',
    city: 'Pune',
    state: 'Maharashtra',
    adminFullName: '',
    adminEmail: '',
    adminPhone: '',
    adminPassword: '',
    setupToken: '',
  });

  useEffect(() => {
    setupApi
      .getStatus()
      .then((data) => setStatus(data))
      .catch((err) => setError(extractApiError(err, t('common.errorGeneric')).message))
      .finally(() => setStatusLoading(false));
  }, [t]);

  function updateField(name, value) {
    setForm((prev) => {
      const next = { ...prev, [name]: value };
      if (name === 'organizationName' && !prev.organizationSlug) {
        next.organizationSlug = value
          .toLowerCase()
          .trim()
          .replace(/[^a-z0-9]+/g, '-')
          .replace(/^-+|-+$/g, '');
      }
      return next;
    });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    setSubmitting(true);

    try {
      const payload = {
        ...form,
        organizationSlug: form.organizationSlug.trim().toLowerCase(),
        mainBranchCode: form.mainBranchCode.trim().toUpperCase(),
        adminEmail: form.adminEmail.trim(),
        setupToken: form.setupToken.trim() || undefined,
      };
      const authResponse = await setupApi.initialize(payload, form.setupToken.trim() || undefined);
      applyAuthSession(authResponse);
      navigate('/app', { replace: true });
    } catch (err) {
      const apiErr = extractApiError(err, t('common.errorGeneric'));
      setError(apiErr.message);
      if (apiErr.details) {
        setFieldErrors(apiErr.details);
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (statusLoading) {
    return (
      <PublicLayout>
        <div className="flex min-h-[50vh] items-center justify-center">
          <Spinner size="lg" />
        </div>
      </PublicLayout>
    );
  }

  if (status?.initialized) {
    return (
      <PublicLayout>
        <div className="mx-auto max-w-lg px-4 py-20">
          <div className="hcms-card p-8 text-center">
            <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-emerald-50 text-emerald-700">
              <CheckCircle2 className="h-6 w-6" aria-hidden="true" />
            </div>
            <h1 className="text-xl font-bold text-slate-900">{t('setup.alreadyInitializedTitle')}</h1>
            <p className="mt-2 text-sm text-slate-600">{t('setup.alreadyInitializedDesc')}</p>
            <Link to="/login" className="hcms-btn-primary mt-6">
              {t('common.signIn')}
            </Link>
          </div>
        </div>
      </PublicLayout>
    );
  }

  return (
    <PublicLayout>
      <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6 sm:py-14">
        <div className="mb-8 flex items-start gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-brand-700 text-white">
            <Sparkles className="h-5 w-5" aria-hidden="true" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-slate-900">{t('setup.title')}</h1>
            <p className="mt-1 text-sm text-slate-600">{t('setup.subtitle')}</p>
          </div>
        </div>

        {error && (
          <Alert variant="error" className="mb-6">
            {error}
          </Alert>
        )}

        <form onSubmit={handleSubmit} className="space-y-6" noValidate>
          <section className="hcms-card p-6">
            <h2 className="mb-4 text-base font-semibold text-slate-900">{t('setup.orgSection')}</h2>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label htmlFor="setup-org-name" className="hcms-label">
                  {t('setup.orgName')}
                </label>
                <input
                  id="setup-org-name"
                  type="text"
                  className="hcms-input"
                  value={form.organizationName}
                  onChange={(e) => updateField('organizationName', e.target.value)}
                  required
                />
                {fieldErrors.organizationName && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors.organizationName}</p>
                )}
              </div>

              <div>
                <label htmlFor="setup-org-slug" className="hcms-label">
                  {t('setup.orgSlug')}
                </label>
                <input
                  id="setup-org-slug"
                  type="text"
                  className="hcms-input"
                  value={form.organizationSlug}
                  onChange={(e) => updateField('organizationSlug', e.target.value)}
                  placeholder="sahyadri-hospital"
                  required
                />
                {fieldErrors.organizationSlug && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors.organizationSlug}</p>
                )}
              </div>

              <div>
                <label htmlFor="setup-org-type" className="hcms-label">
                  {t('setup.orgType')}
                </label>
                <select
                  id="setup-org-type"
                  className="hcms-input"
                  value={form.organizationType}
                  onChange={(e) => updateField('organizationType', e.target.value)}
                >
                  {ORG_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {t(`setup.orgTypes.${type}`)}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label htmlFor="setup-branch-name" className="hcms-label">
                  {t('setup.branchName')}
                </label>
                <input
                  id="setup-branch-name"
                  type="text"
                  className="hcms-input"
                  value={form.mainBranchName}
                  onChange={(e) => updateField('mainBranchName', e.target.value)}
                  required
                />
              </div>

              <div>
                <label htmlFor="setup-branch-code" className="hcms-label">
                  {t('setup.branchCode')}
                </label>
                <input
                  id="setup-branch-code"
                  type="text"
                  className="hcms-input uppercase"
                  value={form.mainBranchCode}
                  onChange={(e) => updateField('mainBranchCode', e.target.value.toUpperCase())}
                  required
                />
                {fieldErrors.mainBranchCode && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors.mainBranchCode}</p>
                )}
              </div>

              <div>
                <label htmlFor="setup-city" className="hcms-label">
                  {t('setup.city')}
                </label>
                <input
                  id="setup-city"
                  type="text"
                  className="hcms-input"
                  value={form.city}
                  onChange={(e) => updateField('city', e.target.value)}
                />
              </div>

              <div>
                <label htmlFor="setup-state" className="hcms-label">
                  {t('setup.state')}
                </label>
                <input
                  id="setup-state"
                  type="text"
                  className="hcms-input"
                  value={form.state}
                  onChange={(e) => updateField('state', e.target.value)}
                />
              </div>

              <div>
                <label htmlFor="setup-default-lang" className="hcms-label">
                  {t('setup.defaultLang')}
                </label>
                <select
                  id="setup-default-lang"
                  className="hcms-input"
                  value={form.defaultLanguageCode}
                  onChange={(e) => updateField('defaultLanguageCode', e.target.value)}
                >
                  <option value="en">English (en)</option>
                  <option value="mr">मराठी (mr)</option>
                  <option value="hi">हिन्दी (hi)</option>
                </select>
              </div>
            </div>
          </section>

          <section className="hcms-card p-6">
            <h2 className="mb-4 text-base font-semibold text-slate-900">{t('setup.adminSection')}</h2>
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="setup-admin-name" className="hcms-label">
                  {t('setup.adminName')}
                </label>
                <input
                  id="setup-admin-name"
                  type="text"
                  className="hcms-input"
                  value={form.adminFullName}
                  onChange={(e) => updateField('adminFullName', e.target.value)}
                  required
                />
                {fieldErrors.adminFullName && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors.adminFullName}</p>
                )}
              </div>

              <div>
                <label htmlFor="setup-admin-phone" className="hcms-label">
                  {t('setup.adminPhone')}
                </label>
                <input
                  id="setup-admin-phone"
                  type="tel"
                  className="hcms-input"
                  value={form.adminPhone}
                  onChange={(e) => updateField('adminPhone', e.target.value)}
                />
              </div>

              <div>
                <label htmlFor="setup-admin-email" className="hcms-label">
                  {t('setup.adminEmail')}
                </label>
                <input
                  id="setup-admin-email"
                  type="email"
                  className="hcms-input"
                  value={form.adminEmail}
                  onChange={(e) => updateField('adminEmail', e.target.value)}
                  required
                />
                {fieldErrors.adminEmail && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors.adminEmail}</p>
                )}
              </div>

              <div>
                <label htmlFor="setup-admin-password" className="hcms-label">
                  {t('setup.adminPassword')}
                </label>
                <input
                  id="setup-admin-password"
                  type="password"
                  className="hcms-input"
                  value={form.adminPassword}
                  onChange={(e) => updateField('adminPassword', e.target.value)}
                  required
                />
                <p className="mt-1 text-xs text-slate-500">{t('setup.passwordHint')}</p>
                {fieldErrors.adminPassword && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors.adminPassword}</p>
                )}
              </div>

              {status?.setupTokenRequired && (
                <div className="sm:col-span-2">
                  <label htmlFor="setup-token" className="hcms-label">
                    {t('setup.setupToken')}
                  </label>
                  <input
                    id="setup-token"
                    type="password"
                    className="hcms-input"
                    value={form.setupToken}
                    onChange={(e) => updateField('setupToken', e.target.value)}
                    required
                  />
                </div>
              )}
            </div>
          </section>

          <div className="flex justify-end">
            <button type="submit" disabled={submitting} className="hcms-btn-primary px-6 py-3">
              {submitting ? (
                <>
                  <Spinner size="sm" className="border-white/30 border-t-white" />
                  {t('setup.initializing')}
                </>
              ) : (
                t('setup.submit')
              )}
            </button>
          </div>
        </form>
      </div>
    </PublicLayout>
  );
}
