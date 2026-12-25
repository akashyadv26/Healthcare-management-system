import { useCallback, useEffect, useState } from 'react';
import { Plus, Search } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import { extractApiError, patientApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

export default function PatientsPage() {
  const { hasPermission } = useAuth();
  const canWrite = hasPermission('patient:write');
  const [patients, setPatients] = useState([]);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ fullName: '', mobileNumber: '', email: '', gender: '', allergies: '', existingConditions: '' });

  const load = useCallback(() => {
    setLoading(true);
    patientApi.list(query.trim() || undefined)
      .then((d) => setPatients(d || []))
      .catch((e) => setError(extractApiError(e, 'Failed to load patients').message))
      .finally(() => setLoading(false));
  }, [query]);

  useEffect(() => { load(); }, [load]);

  async function handleCreate(e) {
    e.preventDefault(); setError('');
    try {
      await patientApi.create(form);
      setShowForm(false);
      setForm({ fullName: '', mobileNumber: '', email: '', gender: '', allergies: '', existingConditions: '' });
      load();
    } catch (err) { setError(extractApiError(err, 'Failed to register patient').message); }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Patients</h1>
            <p className="text-sm text-slate-600">Register and search patients by ID, name, mobile, or email.</p>
          </div>
          {canWrite && (
            <button type="button" onClick={() => setShowForm((v) => !v)} className="hcms-btn-primary">
              <Plus className="h-4 w-4" /> Register Patient
            </button>
          )}
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        {showForm && canWrite && (
          <form onSubmit={handleCreate} className="hcms-card grid gap-4 p-5 sm:grid-cols-2">
            <div><label className="hcms-label">Full Name</label><input className="hcms-input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
            <div><label className="hcms-label">Mobile Number</label><input className="hcms-input" value={form.mobileNumber} onChange={(e) => setForm({ ...form, mobileNumber: e.target.value })} /></div>
            <div><label className="hcms-label">Email</label><input type="email" className="hcms-input" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
            <div><label className="hcms-label">Gender (optional)</label><input className="hcms-input" value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })} /></div>
            <div><label className="hcms-label">Allergies</label><input className="hcms-input" value={form.allergies} onChange={(e) => setForm({ ...form, allergies: e.target.value })} /></div>
            <div><label className="hcms-label">Existing Conditions</label><input className="hcms-input" value={form.existingConditions} onChange={(e) => setForm({ ...form, existingConditions: e.target.value })} /></div>
            <div className="flex justify-end gap-2 sm:col-span-2">
              <button type="button" onClick={() => setShowForm(false)} className="hcms-btn-secondary">Cancel</button>
              <button type="submit" className="hcms-btn-primary">Save Patient</button>
            </div>
          </form>
        )}

        <div className="relative max-w-md">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input className="hcms-input pl-9" placeholder="Search by UID, name, mobile, email..." value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>

        <div className="hcms-card overflow-hidden">
          {loading ? <div className="flex justify-center py-12"><Spinner size="lg" /></div> : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <tr><th className="px-4 py-3">UID</th><th className="px-4 py-3">Name</th><th className="px-4 py-3">Mobile</th><th className="px-4 py-3">Allergies</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {patients.length === 0 ? <tr><td colSpan={4} className="px-4 py-8 text-center text-slate-500">No patients registered.</td></tr> :
                    patients.map((p) => (
                      <tr key={p.id}>
                        <td className="px-4 py-3 font-mono text-xs font-semibold text-brand-700">{p.patientUid}</td>
                        <td className="px-4 py-3 font-medium text-slate-900">{p.fullName}</td>
                        <td className="px-4 py-3 text-slate-600">{p.mobileNumber || '—'}</td>
                        <td className="px-4 py-3 text-xs text-slate-600">{p.allergies || 'None recorded'}</td>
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
