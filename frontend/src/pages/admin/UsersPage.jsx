import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Plus } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { branchApi, extractApiError, rbacApi, userApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

export default function UsersPage() {
  const { t } = useTranslation();
  const { hasPermission, user: currentUser } = useAuth();
  const canManage = hasPermission('user:manage');

  const [users, setUsers] = useState([]);
  const [roles, setRoles] = useState([]);
  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({
    fullName: '', email: '', phone: '', password: '', roleCode: 'RECEPTIONIST', defaultBranchId: '',
  });

  const loadData = () => {
    setLoading(true);
    Promise.all([userApi.list(), rbacApi.listRoles().catch(() => []), branchApi.list().catch(() => [])])
      .then(([u, r, b]) => { setUsers(u || []); setRoles(r || []); setBranches(b || []); })
      .catch((e) => setError(extractApiError(e, t('common.errorGeneric')).message))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadData(); }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');
    try {
      await userApi.create({
        fullName: form.fullName,
        email: form.email,
        phone: form.phone || undefined,
        password: form.password,
        defaultBranchId: form.defaultBranchId ? Number(form.defaultBranchId) : undefined,
        roleCodes: [form.roleCode],
      });
      setShowForm(false);
      setForm({ fullName: '', email: '', phone: '', password: '', roleCode: 'RECEPTIONIST', defaultBranchId: '' });
      loadData();
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    }
  }

  async function toggleStatus(target) {
    setError('');
    try {
      await userApi.updateStatus(target.id, !target.active);
      loadData();
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Users</h1>
            <p className="text-sm text-slate-600">Manage staff accounts, roles, and activation status.</p>
          </div>
          {canManage && (
            <button type="button" onClick={() => setShowForm((v) => !v)} className="hcms-btn-primary">
              <Plus className="h-4 w-4" aria-hidden="true" /> Add User
            </button>
          )}
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        {showForm && canManage && (
          <form onSubmit={handleCreate} className="hcms-card grid gap-4 p-6 sm:grid-cols-2">
            <div><label className="hcms-label">Full Name</label><input className="hcms-input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
            <div><label className="hcms-label">Email</label><input type="email" className="hcms-input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
            <div><label className="hcms-label">Password</label><input type="password" className="hcms-input" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /><p className="mt-1 text-xs text-slate-500">{t('setup.passwordHint')}</p></div>
            <div>
              <label className="hcms-label">Role</label>
              <select className="hcms-input" value={form.roleCode} onChange={(e) => setForm({ ...form, roleCode: e.target.value })}>
                {roles.filter((r) => currentUser?.platformAdmin || r.code !== 'PLATFORM_ADMIN').map((r) => (
                  <option key={r.code} value={r.code}>{r.name}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="hcms-label">Default Branch</label>
              <select className="hcms-input" value={form.defaultBranchId} onChange={(e) => setForm({ ...form, defaultBranchId: e.target.value })}>
                <option value="">None</option>
                {branches.map((b) => <option key={b.id} value={b.id}>{b.name} ({b.code})</option>)}
              </select>
            </div>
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
                    <th className="px-4 py-3">User</th>
                    <th className="px-4 py-3">Roles</th>
                    <th className="px-4 py-3">Branch</th>
                    <th className="px-4 py-3">Status</th>
                    {canManage && <th className="px-4 py-3 text-right">Action</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {users.map((u) => (
                    <tr key={u.id}>
                      <td className="px-4 py-3">
                        <p className="font-medium text-slate-900">{u.fullName}</p>
                        <p className="text-xs text-slate-500">{u.email}</p>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex flex-wrap gap-1">{u.roles.map((r) => <Badge key={r} variant="brand">{r}</Badge>)}</div>
                      </td>
                      <td className="px-4 py-3 text-slate-600">{u.defaultBranch?.name || '—'}</td>
                      <td className="px-4 py-3"><Badge variant={u.active ? 'success' : 'warning'}>{u.active ? t('common.active') : t('common.inactive')}</Badge></td>
                      {canManage && (
                        <td className="px-4 py-3 text-right">
                          {u.id !== currentUser?.id && (
                            <button type="button" onClick={() => toggleStatus(u)} className="hcms-btn-secondary py-1 text-xs">
                              {u.active ? 'Deactivate' : 'Activate'}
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
