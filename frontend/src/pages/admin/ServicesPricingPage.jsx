import { useEffect, useState } from 'react';
import { History, Plus, ExternalLink } from 'lucide-react';
import { Link } from 'react-router-dom';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { extractApiError, pricingApi, serviceApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';
import { formatCurrency, formatDateTime } from '../../utils/formatters';

export default function ServicesPricingPage() {
  const { user, hasPermission } = useAuth();
  const canManageServices = hasPermission('service:manage');
  const canManagePricing = hasPermission('pricing:manage');

  const [services, setServices] = useState([]);
  const [prices, setPrices] = useState([]);
  const [history, setHistory] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [svcForm, setSvcForm] = useState({ code: '', category: 'Consultation', defaultName: '', published: true });
  const [priceForm, setPriceForm] = useState({ serviceId: '', amount: '', published: true, changeReason: 'Initial tariff' });

  const loadAll = () => {
    setLoading(true);
    Promise.all([serviceApi.list(), pricingApi.list()])
      .then(([s, p]) => { setServices(s || []); setPrices(p || []); })
      .catch((e) => setError(extractApiError(e, 'Failed to load services & pricing').message))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadAll(); }, []);

  async function addService(e) {
    e.preventDefault(); setError('');
    try {
      await serviceApi.create(svcForm);
      setSvcForm({ code: '', category: 'Consultation', defaultName: '', published: true });
      loadAll();
    } catch (err) { setError(extractApiError(err, 'Failed to create service').message); }
  }

  async function addPrice(e) {
    e.preventDefault(); setError('');
    try {
      await pricingApi.create({ ...priceForm, serviceId: Number(priceForm.serviceId), amount: Number(priceForm.amount) });
      setPriceForm({ serviceId: '', amount: '', published: true, changeReason: 'Initial tariff' });
      loadAll();
    } catch (err) { setError(extractApiError(err, 'Failed to save price').message); }
  }

  async function viewHistory(pricingId) {
    try {
      const h = await pricingApi.history(pricingId);
      setHistory(h);
    } catch (err) { setError(extractApiError(err, 'Failed to fetch price history').message); }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Services &amp; Transparent Pricing</h1>
            <p className="text-sm text-slate-600">Manage service catalogue, tariffs, and immutable historical price records.</p>
          </div>
          {user?.organization?.slug && (
            <Link to={`/org/${user.organization.slug}`} className="hcms-btn-secondary">
              <ExternalLink className="h-4 w-4" /> Public Price List
            </Link>
          )}
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        <div className="grid gap-6 lg:grid-cols-2">
          {canManageServices && (
            <form onSubmit={addService} className="hcms-card space-y-3 p-5">
              <h2 className="text-base font-semibold text-slate-900 flex items-center gap-2"><Plus className="h-4 w-4" /> New Service</h2>
              <div className="grid gap-3 sm:grid-cols-2">
                <input className="hcms-input" required placeholder="Code (e.g., OPD_GEN)" value={svcForm.code} onChange={(e) => setSvcForm({ ...svcForm, code: e.target.value })} />
                <input className="hcms-input" required placeholder="Category" value={svcForm.category} onChange={(e) => setSvcForm({ ...svcForm, category: e.target.value })} />
                <input className="hcms-input sm:col-span-2" required placeholder="Service Name" value={svcForm.defaultName} onChange={(e) => setSvcForm({ ...svcForm, defaultName: e.target.value })} />
              </div>
              <button type="submit" className="hcms-btn-primary py-2">Create Service</button>
            </form>
          )}

          {canManagePricing && (
            <form onSubmit={addPrice} className="hcms-card space-y-3 p-5">
              <h2 className="text-base font-semibold text-slate-900 flex items-center gap-2"><Plus className="h-4 w-4" /> Set Service Price</h2>
              <div className="grid gap-3 sm:grid-cols-2">
                <select className="hcms-input" required value={priceForm.serviceId} onChange={(e) => setPriceForm({ ...priceForm, serviceId: e.target.value })}>
                  <option value="">Select service...</option>
                  {services.map((s) => <option key={s.id} value={s.id}>{s.defaultName} ({s.code})</option>)}
                </select>
                <input className="hcms-input" type="number" min="0" step="0.01" required placeholder="Amount (INR)" value={priceForm.amount} onChange={(e) => setPriceForm({ ...priceForm, amount: e.target.value })} />
                <input className="hcms-input sm:col-span-2" placeholder="Change reason" value={priceForm.changeReason} onChange={(e) => setPriceForm({ ...priceForm, changeReason: e.target.value })} />
              </div>
              <button type="submit" className="hcms-btn-primary py-2">Save Price</button>
            </form>
          )}
        </div>

        <div className="hcms-card overflow-hidden">
          {loading ? (
            <div className="flex justify-center py-12"><Spinner size="lg" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Service</th>
                    <th className="px-4 py-3">Category</th>
                    <th className="px-4 py-3">Amount</th>
                    <th className="px-4 py-3">Published</th>
                    <th className="px-4 py-3 text-right">History</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {prices.map((p) => (
                    <tr key={p.id}>
                      <td className="px-4 py-3 font-medium text-slate-900">{p.serviceName} <span className="font-mono text-xs text-slate-400">({p.serviceCode})</span></td>
                      <td className="px-4 py-3"><Badge variant="neutral">{p.category}</Badge></td>
                      <td className="px-4 py-3 font-semibold">{formatCurrency(p.amount, p.currency)}</td>
                      <td className="px-4 py-3"><Badge variant={p.published ? 'success' : 'warning'}>{p.published ? 'Published' : 'Draft'}</Badge></td>
                      <td className="px-4 py-3 text-right">
                        <button type="button" onClick={() => viewHistory(p.id)} className="inline-flex items-center gap-1 rounded px-2 py-1 text-xs font-medium text-brand-700 hover:bg-brand-50">
                          <History className="h-3.5 w-3.5" /> View History
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {history && (
          <div className="hcms-card p-5">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="font-semibold text-slate-900">Immutable Price History</h3>
              <button type="button" onClick={() => setHistory(null)} className="text-xs text-slate-500 hover:text-slate-800">Close</button>
            </div>
            <ul className="divide-y divide-slate-100 text-sm">
              {history.map((h) => (
                <li key={h.id} className="flex flex-wrap justify-between gap-2 py-2">
                  <span>{h.previousAmount != null ? `${h.previousAmount} → ` : 'Initial: '}<strong>{h.newAmount} {h.currency}</strong> · {h.changeReason}</span>
                  <span className="text-xs text-slate-500">{h.changedByEmail} · {formatDateTime(h.changedAt)}</span>
                </li>
              ))}
            </ul>
          </div>
        )}
      </div>
    </AppShell>
  );
}
