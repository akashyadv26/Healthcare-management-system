import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Plus, Trash2 } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { branchApi, extractApiError } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

export default function BranchesPage() {
  const { t } = useTranslation();
  const { hasPermission } = useAuth();
  const canManage = hasPermission('branch:manage');

  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ name: '', code: '', city: '', state: 'Maharashtra', phone: '', mainBranch: false });

  const loadBranches = () => {
    setLoading(true);
    branchApi.list()
      .then((d) => setBranches(d || []))
      .catch((e) => setError(extractApiError(e, t('common.errorGeneric')).message))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadBranches(); }, []);

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    try {
      await branchApi.create({ ...form, code: form.code.trim().toUpperCase() });
      setShowForm(false);
      setForm({ name: '', code: '', city: '', state: 'Maharashtra', phone: '', mainBranch: false });
      loadBranches();
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    }
  }

  async function handleDelete(id) {
    setError('');
    try {
      await branchApi.remove(id);
      loadBranches();
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Branches</h1>
            <p className="text-sm text-slate-600">Manage hospital campuses and clinic locations.</p>
          </div>
          {canManage && (
            <button type="button" onClick={() => setShowForm((v) => !v)} className="hcms-btn-primary">
              <Plus className="h-4 w-4" aria-hidden="true" /> Add Branch
            </button>
          )}
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        {showForm && canManage && (
          <form onSubmit={handleSubmit} className="hcms-card grid gap-4 p-6 sm:grid-cols-2">
            <div><label className="hcms-label">Branch Name</label><input className="hcms-input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
            <div><label className="hcms-label">Branch Code</label><input className="hcms-input uppercase" required placeholder="KOTH1" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value.toUpperCase() })} /></div>
            <div><label className="hcms-label">City</label><input className="hcms-input" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} /></div>
            <div><label className="hcms-label">Phone</label><input className="hcms-input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></div>
            <div className="flex justify-end gap-2 sm:col-span-2">
              <button type="button" onClick={() => setShowForm(false)} className="hcms-btn-secondary">{t('common.cancel')}</button>
              <button type="submit" className="hcms-btn-primary">{t('common.save')}</button>
            </div>
          </form>
        )}

        <div className="hcms-card overflow-hidden">
          {loading ? (
            <div className="flex justify-center py-12"><Spinner size="lg" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Name</th>
                    <th className="px-4 py-3">Code</th>
                    <th className="px-4 py-3">Location</th>
                    <th className="px-4 py-3">Status</th>
                    {canManage && <th className="px-4 py-3 text-right">Actions</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {branches.map((b) => (
                    <tr key={b.id}>
                      <td className="px-4 py-3 font-medium text-slate-900">
                        {b.name} {b.mainBranch && <Badge variant="brand" className="ml-2">Main</Badge>}
                      </td>
                      <td className="px-4 py-3 font-mono text-xs">{b.code}</td>
                      <td className="px-4 py-3 text-slate-600">{[b.city, b.state].filter(Boolean).join(', ') || '—'}</td>
                      <td className="px-4 py-3"><Badge variant={b.active ? 'success' : 'neutral'}>{b.active ? t('common.active') : t('common.inactive')}</Badge></td>
                      {canManage && (
                        <td className="px-4 py-3 text-right">
                          {!b.mainBranch && (
                            <button type="button" onClick={() => handleDelete(b.id)} className="inline-flex items-center gap-1 rounded px-2 py-1 text-xs font-medium text-rose-700 hover:bg-rose-50">
                              <Trash2 className="h-3.5 w-3.5" aria-hidden="true" /> Remove
                            </button>
                          )}
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </AppShell>
  );
}
