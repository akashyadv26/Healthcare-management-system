import { useEffect, useState } from 'react';
import { CalendarPlus } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { appointmentApi, branchApi, doctorApi, extractApiError, patientApi } from '../../api/endpoints';
import { formatDateTime } from '../../utils/formatters';

export default function AppointmentsPage() {
  const [appointments, setAppointments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ patientId: '', doctorId: '', branchId: '', date: '', time: '10:00', reason: '' });

  const load = () => {
    setLoading(true);
    Promise.all([appointmentApi.list(), patientApi.list().catch(() => []), doctorApi.list().catch(() => []), branchApi.list().catch(() => [])])
      .then(([a, p, d, b]) => { setAppointments(a || []); setPatients(p || []); setDoctors(d || []); setBranches(b || []); })
      .catch((e) => setError(extractApiError(e, 'Failed to load appointments').message))
      .finally(() => setLoading(false));
  };
  useEffect(() => { load(); }, []);

  async function handleBook(e) {
    e.preventDefault(); setError('');
    try {
      const start = new Date(`${form.date}T${form.time}:00`);
      const end = new Date(start.getTime() + 15 * 60 * 1000);
      await appointmentApi.book({
        patientId: Number(form.patientId),
        doctorId: Number(form.doctorId),
        branchId: Number(form.branchId || branches[0]?.id),
        scheduledStart: start.toISOString(),
        scheduledEnd: end.toISOString(),
        reason: form.reason,
      });
      setForm({ patientId: '', doctorId: '', branchId: '', date: '', time: '10:00', reason: '' });
      load();
    } catch (err) { setError(extractApiError(err, 'Failed to book appointment').message); }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div><h1 className="text-2xl font-bold text-slate-900">Appointments</h1><p className="text-sm text-slate-600">Schedule visits with backend double-booking prevention.</p></div>
        {error && <Alert variant="error">{error}</Alert>}

        <form onSubmit={handleBook} className="hcms-card grid gap-3 p-5 sm:grid-cols-3">
          <select className="hcms-input" required value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })}>
            <option value="">Select Patient...</option>
            {patients.map((p) => <option key={p.id} value={p.id}>{p.fullName} ({p.patientUid})</option>)}
          </select>
          <select className="hcms-input" required value={form.doctorId} onChange={(e) => setForm({ ...form, doctorId: e.target.value })}>
            <option value="">Select Doctor...</option>
            {doctors.map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
          </select>
          <select className="hcms-input" value={form.branchId} onChange={(e) => setForm({ ...form, branchId: e.target.value })}>
            {branches.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
          </select>
          <input className="hcms-input" type="date" required value={form.date} onChange={(e) => setForm({ ...form, date: e.target.value })} />
          <input className="hcms-input" type="time" required value={form.time} onChange={(e) => setForm({ ...form, time: e.target.value })} />
          <button type="submit" className="hcms-btn-primary"><CalendarPlus className="h-4 w-4" /> Book Slot</button>
        </form>

        <div className="hcms-card overflow-hidden">
          {loading ? <div className="flex justify-center py-12"><Spinner size="lg" /></div> : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <tr><th className="px-4 py-3">Patient</th><th className="px-4 py-3">Doctor</th><th className="px-4 py-3">Time</th><th className="px-4 py-3">Status</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {appointments.map((a) => (
                    <tr key={a.id}>
                      <td className="px-4 py-3 font-medium">{a.patientName} <span className="font-mono text-xs text-slate-400">({a.patientUid})</span></td>
                      <td className="px-4 py-3">{a.doctorName}</td>
                      <td className="px-4 py-3 text-xs text-slate-600">{formatDateTime(a.scheduledStart)}</td>
                      <td className="px-4 py-3"><Badge variant={a.status === 'COMPLETED' ? 'success' : a.status === 'CANCELLED' ? 'danger' : 'brand'}>{a.status}</Badge></td>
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
