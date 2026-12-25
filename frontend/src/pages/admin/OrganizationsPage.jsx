import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Building2, Plus } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { extractApiError, organizationApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

const ORG_TYPES = [
  'HOSPITAL', 'PRIVATE_CLINIC', 'NURSING_HOME', 'DIAGNOSTIC_CENTRE',
  'DENTAL_CLINIC', 'PHYSIOTHERAPY_CENTRE', 'MULTI_SPECIALITY_CLINIC', 'OTHER',
];

export default function OrganizationsPage() {
  const { t } = useTranslation();
  const { hasPermission } = useAuth();
  const canCreate = hasPermission('platform:manage');
  const canEdit = hasPermission('org:manage');

  const [orgs, setOrgs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [showCreate, setShowCreate] = useState(false);

  const [form, setForm] = useState({
    name: '', slug: '', organizationType: 'PRIVATE_CLINIC', defaultLanguageCode: 'mr',
    mainBranchName: 'Main Branch', mainBranchCode: 'MAIN', city: '', state: 'Maharashtra',
    email: '', phone: '',
  });

  const loadOrgs = () => {
    setLoading(true);
    organizationApi.list()
      .then((data) => setOrgs(data || []))
      .catch((err) => setError(extractApiError(err, t('common.errorGeneric')).message))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadOrgs(); }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError(''); setSuccess('');
    try {
      await organizationApi.create({
        ...form,
        slug: form.slug.trim().toLowerCase(),
        mainBranchCode: form.mainBranchCode.trim().toUpperCase(),
      });
      setSuccess('Organization created.');
      setShowCreate(false);
      setForm({ name: '', slug: '', organizationType: 'PRIVATE_CLINIC', defaultLanguageCode: 'mr', mainBranchName: 'Main Branch', mainBranchCode: 'MAIN', city: '', state: 'Maharashtra', email: '', phone: '' });
      loadOrgs();
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    }
  }

  async function toggleStatus(org) {
    const next = org.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await organizationApi.updateStatus(org.id, next);
      loadOrgs();
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">{t('nav.organizations')}</h1>
            <p className="text-sm text-slate-600">Manage healthcare establishments, licences, and status.</p>
          </div>
          {canCreate && (
            <button type="button" onClick={() => setShowCreate((v) => !v)} className="hcms-btn-primary">
              <Plus className="h-4 w-4" aria-hidden="true" /> New Organization
            </button>
          )}
        </div>

        {error && <Alert variant="error">{error}</Alert>}
        {success && <Alert variant="success">{success}</Alert>}

        {showCreate && canCreate && (
          <form onSubmit={handleCreate} className="hcms-card grid gap-4 p-6 sm:grid-cols-2">
            <div>
              <label className="hcms-label">Name</label>
              <input className="hcms-input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </div>
            <div>
              <label className="hcms-label">Slug</label>
              <input className="hcms-input" required placeholder="deccan-clinic" value={form.slug} onChange={(e) => setForm({ ...form, slug: e.target.value })} />
            </div>
            <div>
              <label className="hcms-label">Type</label>
              <select className="hcms-input" value={form.organizationType} onChange={(e) => setForm({ ...form, organizationType: e.target.value })}>
                {ORG_TYPES.map((tp) => <option key={tp} value={tp}>{t(`setup.orgTypes.${tp}`)}</option>)}
              </select>
            </div>
            <div>
              <label className="hcms-label">Default Language</label>
              <select className="hcms-input" value={form.defaultLanguageCode} onChange={(e) => setForm({ ...form, defaultLanguageCode: e.target.value })}>
                <option value="en">English</option><option value="mr">मराठी</option><option value="hi">हिन्दी</option>
              </select>
            </div>
            <div>
              <label className="hcms-label">Main Branch Name</label>
              <input className="hcms-input" required value={form.mainBranchName} onChange={(e) => setForm({ ...form, mainBranchName: e.target.value })} />
            </div>
            <div>
              <label className="hcms-label">Main Branch Code</label>
              <input className="hcms-input uppercase" required value={form.mainBranchCode} onChange={(e) => setForm({ ...form, mainBranchCode: e.target.value.toUpperCase() })} />
            </div>
            <div>
              <label className="hcms-label">City</label>
              <input className="hcms-input" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
            </div>
            <div>
              <label className="hcms-label">State</label>
              <input className="hcms-input" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} />
            </div>
            <div className="flex justify-end gap-2 sm:col-span-2">
              <button type="button" onClick={() => setShowCreate(false)} className="hcms-btn-secondary">{t('common.cancel')}</button>
              <button type="submit" className="hcms-btn-primary">{t('common.save')}</button>
            </div>
          </form>
        )}

        {loading ? (
          <div className="flex justify-center py-12"><Spinner size="lg" /></div>
        ) : (
          <div className="grid gap-4 md:grid-cols-2">
            {orgs.map((org) => (
              <div key={org.id} className="hcms-card p-5">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-50 text-brand-700">
                      <Building2 className="h-5 w-5" aria-hidden="true" />
                    </div>
                    <div>
                      <h2 className="font-semibold text-slate-900">{org.name}</h2>
                      <p className="font-mono text-xs text-slate-500">{org.slug}</p>
                    </div>
                  </div>
                  <Badge variant={org.status === 'ACTIVE' ? 'success' : 'warning'}>{org.status}</Badge>
                </div>
                <dl className="mt-4 grid grid-cols-2 gap-2 text-xs text-slate-600">
                  <div><dt className="text-slate-400">Type</dt><dd>{t(`setup.orgTypes.${org.organizationType}`)}</dd></div>
                  <div><dt className="text-slate-400">Language</dt><dd>{org.defaultLanguageCode.toUpperCase()} ({org.enabledLanguages})</dd></div>
                  <div><dt className="text-slate-400">Location</dt><dd>{[org.city, org.state].filter(Boolean).join(', ') || '—'}</dd></div>
                  <div><dt className="text-slate-400">Currency / TZ</dt><dd>{org.currency} · {org.timezone}</dd></div>
                </dl>
                {canCreate && canEdit && (
                  <div className="mt-4 flex justify-end border-t border-slate-100 pt-3">
                    <button type="button" onClick={() => toggleStatus(org)} className="hcms-btn-secondary py-1.5 text-xs">
                      {org.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </AppShell>
  );
}
