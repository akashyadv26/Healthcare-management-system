import { useEffect, useState } from 'react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { billingApi, extractApiError, labApi, notificationApi } from '../../api/endpoints';
import { formatCurrency, formatDateTime } from '../../utils/formatters';

export default function OperationsPage() {
  const [tab, setTab] = useState('billing');
  const [invoices, setInvoices] = useState([]);
  const [labRequests, setLabRequests] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    Promise.all([
      billingApi.listInvoices().catch(() => []),
      labApi.listRequests().catch(() => []),
      notificationApi.list().catch(() => []),
    ])
      .then(([inv, lab, notifs]) => {
        setInvoices(inv || []);
        setLabRequests(lab || []);
        setNotifications(notifs || []);
      })
      .catch((e) => setError(extractApiError(e, 'Failed to load operations').message))
      .finally(() => setLoading(false));
  }, []);

  return (
    <AppShell>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Operations</h1>
          <p className="text-sm text-slate-600">Billing, laboratory requests, and in-app notifications.</p>
        </div>

        <div className="flex gap-2 border-b border-slate-200">
          {['billing', 'lab', 'notifications'].map((key) => (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              className={`border-b-2 px-4 py-2.5 text-sm font-medium capitalize ${
                tab === key ? 'border-brand-700 text-brand-800' : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
            >
              {key}
            </button>
          ))}
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        {loading ? (
          <div className="flex justify-center py-12"><Spinner size="lg" /></div>
        ) : tab === 'billing' ? (
          <div className="hcms-card overflow-hidden">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase text-slate-500">
                <tr><th className="px-4 py-3">Invoice</th><th className="px-4 py-3">Patient</th><th className="px-4 py-3">Total</th><th className="px-4 py-3">Balance</th><th className="px-4 py-3">Status</th></tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {invoices.length === 0 ? <tr><td colSpan={5} className="px-4 py-8 text-center text-slate-500">No invoices yet.</td></tr> :
                  invoices.map((i) => (
                    <tr key={i.id}>
                      <td className="px-4 py-3 font-mono text-xs">{i.invoiceNumber}</td>
                      <td className="px-4 py-3">{i.patientName}</td>
                      <td className="px-4 py-3 font-medium">{formatCurrency(i.totalAmount, i.currency)}</td>
                      <td className="px-4 py-3">{formatCurrency(i.balanceAmount, i.currency)}</td>
                      <td className="px-4 py-3"><Badge variant={i.status === 'PAID' ? 'success' : 'warning'}>{i.status}</Badge></td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        ) : tab === 'lab' ? (
          <div className="hcms-card overflow-hidden">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase text-slate-500">
                <tr><th className="px-4 py-3">Patient</th><th className="px-4 py-3">Test</th><th className="px-4 py-3">Sample</th><th className="px-4 py-3">Status</th></tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {labRequests.length === 0 ? <tr><td colSpan={4} className="px-4 py-8 text-center text-slate-500">No lab requests yet.</td></tr> :
                  labRequests.map((r) => (
                    <tr key={r.id}>
                      <td className="px-4 py-3">{r.patientName}</td>
                      <td className="px-4 py-3">{r.testName}</td>
                      <td className="px-4 py-3 font-mono text-xs">{r.sampleReference || '—'}</td>
                      <td className="px-4 py-3"><Badge variant={r.status === 'COMPLETED' ? 'success' : 'brand'}>{r.status}</Badge></td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="hcms-card divide-y divide-slate-100">
            {notifications.length === 0 ? <p className="p-8 text-center text-sm text-slate-500">No notifications.</p> :
              notifications.map((n) => (
                <div key={n.id} className="flex items-start justify-between gap-4 p-4">
                  <div>
                    <p className="font-semibold text-slate-900">{n.title}</p>
                    <p className="text-sm text-slate-600">{n.message}</p>
                    <p className="mt-1 text-xs text-slate-400">{formatDateTime(n.createdAt)}</p>
                  </div>
                  <Badge variant={n.read ? 'neutral' : 'brand'}>{n.read ? 'Read' : 'New'}</Badge>
                </div>
              ))}
          </div>
        )}
      </div>
    </AppShell>
  );
}
