import { useEffect, useState } from 'react';
import { Globe, Plus } from 'lucide-react';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Badge from '../../components/ui/Badge';
import Spinner from '../../components/ui/Spinner';
import { complianceApi, contentApi, extractApiError } from '../../api/endpoints';

export default function WebsiteContentPage() {
  const [pages, setPages] = useState([]);
  const [compliance, setCompliance] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [pageForm, setPageForm] = useState({ slug: '', pageType: 'PATIENT_RIGHTS', title: '', body: '', languageCode: 'en', status: 'PUBLISHED' });
  const [compForm, setCompForm] = useState({ title: '', category: 'MANDATORY_REGULATORY', sourceCitation: '', status: 'PENDING' });

  const loadAll = () => {
    setLoading(true);
    Promise.all([contentApi.listPages(), complianceApi.list().catch(() => [])])
      .then(([p, c]) => { setPages(p || []); setCompliance(c || []); })
      .catch((e) => setError(extractApiError(e, 'Failed to load website & compliance data').message))
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadAll(); }, []);

  async function createPage(e) {
    e.preventDefault(); setError('');
    try {
      const created = await contentApi.createPage({ slug: pageForm.slug, pageType: pageForm.pageType, published: true });
      await contentApi.upsertTranslation(created.id, {
        languageCode: pageForm.languageCode,
        title: pageForm.title,
        body: pageForm.body,
        status: pageForm.status,
      });
      setPageForm({ slug: '', pageType: 'PATIENT_RIGHTS', title: '', body: '', languageCode: 'en', status: 'PUBLISHED' });
      loadAll();
    } catch (err) { setError(extractApiError(err, 'Failed to publish page').message); }
  }

  async function createCompliance(e) {
    e.preventDefault(); setError('');
    try {
      await complianceApi.create(compForm);
      setCompForm({ title: '', category: 'MANDATORY_REGULATORY', sourceCitation: '', status: 'PENDING' });
      loadAll();
    } catch (err) { setError(extractApiError(err, 'Failed to save compliance item').message); }
  }

  return (
    <AppShell>
      <div className="space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Public Website &amp; Compliance</h1>
          <p className="text-sm text-slate-600">Manage multilingual public pages (en/mr/hi) and configurable regulatory checklist items.</p>
        </div>

        {error && <Alert variant="error">{error}</Alert>}

        <div className="grid gap-6 lg:grid-cols-2">
          <form onSubmit={createPage} className="hcms-card space-y-3 p-5">
            <h2 className="flex items-center gap-2 font-semibold text-slate-900"><Globe className="h-4 w-4 text-brand-700" /> Add Website Page</h2>
            <div className="grid gap-3 sm:grid-cols-2">
              <input className="hcms-input" required placeholder="Slug (e.g., patient-rights)" value={pageForm.slug} onChange={(e) => setPageForm({ ...pageForm, slug: e.target.value })} />
              <select className="hcms-input" value={pageForm.languageCode} onChange={(e) => setPageForm({ ...pageForm, languageCode: e.target.value })}>
                <option value="en">English (en)</option><option value="mr">मराठी (mr)</option><option value="hi">हिन्दी (hi)</option>
              </select>
              <input className="hcms-input sm:col-span-2" required placeholder="Page Title" value={pageForm.title} onChange={(e) => setPageForm({ ...pageForm, title: e.target.value })} />
              <textarea className="hcms-input sm:col-span-2" rows={3} required placeholder="Content body..." value={pageForm.body} onChange={(e) => setPageForm({ ...pageForm, body: e.target.value })} />
            </div>
            <button type="submit" className="hcms-btn-primary py-2">Save &amp; Publish Page</button>
          </form>

          <form onSubmit={createCompliance} className="hcms-card space-y-3 p-5">
            <h2 className="flex items-center gap-2 font-semibold text-slate-900"><Plus className="h-4 w-4 text-brand-700" /> Add Compliance Requirement</h2>
            <input className="hcms-input" required placeholder="Requirement Title" value={compForm.title} onChange={(e) => setCompForm({ ...compForm, title: e.target.value })} />
            <div className="grid gap-3 sm:grid-cols-2">
              <select className="hcms-input" value={compForm.category} onChange={(e) => setCompForm({ ...compForm, category: e.target.value })}>
                <option value="MANDATORY_REGULATORY">Mandatory Regulatory</option>
                <option value="ORGANIZATION_SPECIFIC">Organization Specific</option>
                <option value="OPTIONAL_PLATFORM">Optional Platform</option>
              </select>
              <select className="hcms-input" value={compForm.status} onChange={(e) => setCompForm({ ...compForm, status: e.target.value })}>
                <option value="PENDING">Pending</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="COMPLIANT">Compliant</option>
              </select>
            </div>
            <input className="hcms-input" placeholder="Source citation / notification ref" value={compForm.sourceCitation} onChange={(e) => setCompForm({ ...compForm, sourceCitation: e.target.value })} />
            <button type="submit" className="hcms-btn-primary py-2">Add Checklist Item</button>
          </form>
        </div>

        {loading ? (
          <div className="flex justify-center py-10"><Spinner size="lg" /></div>
        ) : (
          <div className="grid gap-6 lg:grid-cols-2">
            <div className="hcms-card p-5">
              <h3 className="mb-3 font-semibold text-slate-900">Published Pages ({pages.length})</h3>
              <ul className="divide-y divide-slate-100 text-sm">
                {pages.map((p) => (
                  <li key={p.id} className="flex items-center justify-between py-2.5">
                    <div>
                      <p className="font-medium text-slate-900">{p.slug}</p>
                      <p className="text-xs text-slate-500">{p.translations.map((t) => `${t.languageCode}:${t.status}`).join(', ') || 'No translations'}</p>
                    </div>
                    <Badge variant={p.published ? 'success' : 'warning'}>{p.published ? 'Live' : 'Draft'}</Badge>
                  </li>
                ))}
              </ul>
            </div>

            <div className="hcms-card p-5">
              <h3 className="mb-3 font-semibold text-slate-900">Compliance Checklist ({compliance.length})</h3>
              <ul className="divide-y divide-slate-100 text-sm">
                {compliance.map((c) => (
                  <li key={c.id} className="flex items-center justify-between gap-2 py-2.5">
                    <div className="min-w-0">
                      <p className="truncate font-medium text-slate-900">{c.title}</p>
                      <p className="truncate text-xs text-slate-500">{c.category} {c.sourceCitation ? `· ${c.sourceCitation}` : ''}</p>
                    </div>
                    <Badge variant={c.status === 'COMPLIANT' ? 'success' : 'warning'}>{c.status}</Badge>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        )}
      </div>
    </AppShell>
  );
}
