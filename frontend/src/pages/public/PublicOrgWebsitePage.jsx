import { useEffect, useMemo, useState } from 'react';
import { useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Printer, Search, MapPin, Phone, Mail, AlertCircle } from 'lucide-react';
import PublicLayout from '../../components/layout/PublicLayout';
import Badge from '../../components/ui/Badge';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import { publicApi } from '../../api/endpoints';
import { formatCurrency, formatDateTime } from '../../utils/formatters';

export default function PublicOrgWebsitePage() {
  const { orgSlug } = useParams();
  const { i18n } = useTranslation();
  const lang = i18n.resolvedLanguage || i18n.language || 'en';

  const [profile, setProfile] = useState(null);
  const [pages, setPages] = useState([]);
  const [prices, setPrices] = useState([]);
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    setError('');
    Promise.all([
      publicApi.getProfile(orgSlug),
      publicApi.getPages(orgSlug, lang),
      publicApi.getPrices(orgSlug, lang),
    ])
      .then(([prof, pg, pr]) => {
        setProfile(prof);
        setPages(pg || []);
        setPrices(pr || []);
      })
      .catch(() => setError('Hospital or clinic website not found.'))
      .finally(() => setLoading(false));
  }, [orgSlug, lang]);

  const categories = useMemo(
    () => ['ALL', ...Array.from(new Set(prices.map((p) => p.category)))],
    [prices]
  );

  const filteredPrices = useMemo(() => {
    const q = search.trim().toLowerCase();
    return prices.filter((p) => {
      const catOk = categoryFilter === 'ALL' || p.category === categoryFilter;
      const qOk =
        !q ||
        p.serviceName.toLowerCase().includes(q) ||
        p.serviceCode.toLowerCase().includes(q) ||
        p.category.toLowerCase().includes(q);
      return catOk && qOk;
    });
  }, [prices, search, categoryFilter]);

  const hasFallback =
    pages.some((p) => p.translationFallback) || prices.some((p) => p.translationFallback);

  if (loading) {
    return (
      <PublicLayout>
        <div className="flex min-h-[50vh] items-center justify-center"><Spinner size="lg" /></div>
      </PublicLayout>
    );
  }

  if (error || !profile) {
    return (
      <PublicLayout>
        <div className="mx-auto max-w-2xl px-4 py-20">
          <Alert variant="error">{error || 'Not found'}</Alert>
        </div>
      </PublicLayout>
    );
  }

  return (
    <PublicLayout>
      <section className="border-b border-slate-200 bg-brand-50/60">
        <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6">
          <Badge variant="brand">{profile.organizationType.replace(/_/g, ' ')}</Badge>
          <h1 className="mt-3 text-3xl font-bold text-slate-900 sm:text-4xl">{profile.name}</h1>
          <div className="mt-4 flex flex-wrap gap-5 text-sm text-slate-600">
            {(profile.city || profile.state) && (
              <span className="flex items-center gap-1.5">
                <MapPin className="h-4 w-4 text-brand-700" aria-hidden="true" />
                {[profile.addressLine1, profile.city, profile.district, profile.state, profile.postalCode]
                  .filter(Boolean)
                  .join(', ')}
              </span>
            )}
            {profile.phone && (
              <span className="flex items-center gap-1.5"><Phone className="h-4 w-4 text-brand-700" /> {profile.phone}</span>
            )}
            {profile.email && (
              <span className="flex items-center gap-1.5"><Mail className="h-4 w-4 text-brand-700" /> {profile.email}</span>
            )}
          </div>
          {profile.registrationNumber && (
            <p className="mt-2 text-xs text-slate-500">Registration No.: {profile.registrationNumber}</p>
          )}
        </div>
      </section>

      <div className="mx-auto max-w-6xl space-y-12 px-4 py-10 sm:px-6">
        {hasFallback && (
          <Alert variant="warning">
            <span className="inline-flex items-center gap-1.5">
              <AlertCircle className="h-4 w-4 shrink-0" />
              Some items are displayed in the institution&apos;s default language because a reviewed translation is not yet published in your selected language.
            </span>
          </Alert>
        )}

        {/* Public Price List */}
        <section id="prices" className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-2xl font-bold text-slate-900">Transparent Service Price List</h2>
              <p className="text-sm text-slate-600">Published healthcare tariffs with effective dates.</p>
            </div>
            <button
              type="button"
              onClick={() => window.print()}
              className="hcms-btn-secondary print:hidden"
            >
              <Printer className="h-4 w-4" aria-hidden="true" /> Print / Save PDF
            </button>
          </div>

          <div className="flex flex-wrap gap-3 print:hidden">
            <div className="relative flex-1 min-w-[200px]">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                type="search"
                className="hcms-input pl-9"
                placeholder="Search services..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select
              className="hcms-input w-auto"
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value)}
            >
              {categories.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>

          <div className="hcms-card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-surface-muted text-xs font-semibold uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Category</th>
                    <th className="px-4 py-3">Service</th>
                    <th className="px-4 py-3">Branch</th>
                    <th className="px-4 py-3">Effective</th>
                    <th className="px-4 py-3 text-right">Amount</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {filteredPrices.length === 0 ? (
                    <tr><td colSpan={5} className="px-4 py-8 text-center text-slate-500">No published prices available.</td></tr>
                  ) : filteredPrices.map((p) => (
                    <tr key={p.id}>
                      <td className="px-4 py-3"><Badge variant="neutral">{p.category}</Badge></td>
                      <td className="px-4 py-3">
                        <p className="font-medium text-slate-900">{p.serviceName}</p>
                        {p.description && <p className="text-xs text-slate-500">{p.description}</p>}
                        {p.translationFallback && (
                          <span className="text-[11px] text-amber-700">Default language ({p.languageCode.toUpperCase()})</span>
                        )}
                      </td>
                      <td className="px-4 py-3 text-slate-600">{p.branchName || 'All branches'}</td>
                      <td className="px-4 py-3 text-xs text-slate-500">
                        <div>{p.effectiveFrom}</div>
                        <div>Updated {formatDateTime(p.lastUpdatedAt, lang)}</div>
                      </td>
                      <td className="px-4 py-3 text-right font-semibold text-slate-900">
                        {formatCurrency(p.amount, p.currency, lang)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </section>

        {/* Published Informational Pages */}
        {pages.length > 0 && (
          <section className="grid gap-6 md:grid-cols-2">
            {pages.map((pg) => (
              <article key={pg.slug} className="hcms-card p-6">
                <div className="mb-2 flex items-center justify-between gap-2">
                  <Badge variant="neutral">{pg.pageType.replace(/_/g, ' ')}</Badge>
                  {pg.translationFallback && <Badge variant="warning">{pg.languageCode.toUpperCase()} fallback</Badge>}
                </div>
                <h3 className="text-lg font-bold text-slate-900">{pg.title}</h3>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-600">{pg.body}</p>
              </article>
            ))}
          </section>
        )}
      </div>
    </PublicLayout>
  );
}
