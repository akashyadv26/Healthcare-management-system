import { useEffect, useState } from 'react';
import { Plus, Stethoscope } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { doctorApi, extractApiError } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';
import { formatCurrency } from '../../utils/formatters';

export default function DoctorsPage() {
  const { hasPermission } = useAuth();
  const canManage = hasPermission('doctor:manage');
  const [doctors, setDoctors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ fullName: '', qualification: '', specialization: '', registrationNumber: '', consultationFee: '500', workingHours: '09:00–13:00, 17:00–20:00' });

  const load = () => {
    setLoading(true);
    doctorApi.list()
      .then((d) => setDoctors(d || []))
      .catch((e) => setError(extractApiError(e, 'Failed to load doctors').message))
      .finally(() => setLoading(false));
  };
  useEffect(() => { load(); }, []);

  async function handleCreate(e) {
    e.preventDefault(); setError('');
    try {
      await doctorApi.create({ ...form, consultationFee: Number(form.consultationFee || 0) });
      setShowForm(false);
      setForm({ fullName: '', qualification: '', specialization: '', registrationNumber: '', consultationFee: '500', workingHours: '09:00–13:00, 17:00–20:00' });
      load();
    } catch (err) { setError(extractApiError(err, 'Failed to register doctor').message); }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex items-center justify-between">
          <div><h1 className="text-2xl font-bold text-slate-900">Doctors</h1><p className="text-sm text-slate-600">Manage doctor profiles, qualifications, and consultation fees.</p></div>
          {canManage && <button type="button" onClick={() => setShowForm((v) => !v)} className="hcms-btn-primary"><Plus className="h-4 w-4" /> Add Doctor</button>}
        </div>
        {error && <Alert variant="error">{error}</Alert>}
        {showForm && canManage && (
          <form onSubmit={handleCreate} className="hcms-card grid gap-4 p-5 sm:grid-cols-2">
            <input className="hcms-input" required placeholder="Full Name (Dr. ...)" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            <input className="hcms-input" required placeholder="Specialization" value={form.specialization} onChange={(e) => setForm({ ...form, specialization: e.target.value })} />
            <input className="hcms-input" placeholder="Qualification (MBBS, MD)" value={form.qualification} onChange={(e) => setForm({ ...form, qualification: e.target.value })} />
            <input className="hcms-input" placeholder="Council Registration No." value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })} />
            <input className="hcms-input" type="number" min="0" placeholder="Consultation Fee (INR)" value={form.consultationFee} onChange={(e) => setForm({ ...form, consultationFee: e.target.value })} />
            <input className="hcms-input" placeholder="Working Hours" value={form.workingHours} onChange={(e) => setForm({ ...form, workingHours: e.target.value })} />
            <div className="flex justify-end gap-2 sm:col-span-2"><button type="submit" className="hcms-btn-primary">Save Doctor</button></div>
          </form>
        )}
        {loading ? <div className="flex justify-center py-12"><Spinner size="lg" /></div> : (
          <div className="grid gap-4 md:grid-cols-2">
            {doctors.map((d) => (
              <div key={d.id} className="hcms-card p-5">
                <div className="flex items-start justify-between">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-50 text-brand-700"><Stethoscope className="h-5 w-5" /></div>
                    <div><h2 className="font-semibold text-slate-900">{d.fullName}</h2><p className="text-xs text-slate-500">{d.specialization} {d.qualification ? `· ${d.qualification}` : ''}</p></div>
                  </div>
                  <Badge variant={d.active ? 'success' : 'neutral'}>{d.active ? 'Active' : 'Inactive'}</Badge>
                </div>
                <p className="mt-3 text-xs text-slate-600">Fee: <strong>{formatCurrency(d.consultationFee)}</strong> · Slot: {d.slotDurationMinutes} min · {d.workingHours || 'Hours not set'}</p>
              </div>
            ))}
          </div>
        )}
      </div>
    </AppShell>
  );
}
