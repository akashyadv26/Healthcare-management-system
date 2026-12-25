import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { ArrowRight, Globe2, ShieldCheck, Server, Building2 } from 'lucide-react';
import PublicLayout from '../../components/layout/PublicLayout';
import Badge from '../../components/ui/Badge';
import { healthApi, setupApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

export default function PublicHomePage() {
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();
  const [setupStatus, setSetupStatus] = useState(null);
  const [health, setHealth] = useState(null);

  useEffect(() => {
    let active = true;
    Promise.allSettled([setupApi.getStatus(), healthApi.getStatus()]).then(([s, h]) => {
      if (!active) return;
      if (s.status === 'fulfilled') setSetupStatus(s.value);
      if (h.status === 'fulfilled') setHealth(h.value);
    });
    return () => {
      active = false;
    };
  }, []);

  const needsSetup = setupStatus && !setupStatus.initialized;

  const pillars = [
    {
      icon: Globe2,
      title: t('home.pillar1Title'),
      description: t('home.pillar1Desc'),
    },
    {
      icon: ShieldCheck,
      title: t('home.pillar2Title'),
      description: t('home.pillar2Desc'),
    },
    {
      icon: Server,
      title: t('home.pillar3Title'),
      description: t('home.pillar3Desc'),
    },
  ];

  return (
    <PublicLayout>
      {/* Hero */}
      <section className="border-b border-slate-200 bg-gradient-to-b from-brand-50/70 to-white">
        <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-24">
          <div className="max-w-3xl">
            <div className="mb-6 flex flex-wrap items-center gap-2.5">
              {health && <Badge variant="success">{t('home.systemReady')}</Badge>}
              {needsSetup && <Badge variant="warning">{t('home.systemUninitialized')}</Badge>}
            </div>

            <h1 className="text-3xl font-bold tracking-tight text-slate-900 sm:text-5xl sm:leading-[1.15]">
              {t('home.heroTitle')}
            </h1>
            <p className="mt-5 text-base leading-relaxed text-slate-600 sm:text-lg">
              {t('home.heroDescription')}
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-3">
              {isAuthenticated ? (
                <Link to="/app" className="hcms-btn-primary px-5 py-3">
                  {t('home.ctaDashboard')}
                  <ArrowRight className="h-4 w-4" aria-hidden="true" />
                </Link>
              ) : needsSetup ? (
                <>
                  <Link to="/setup" className="hcms-btn-primary px-5 py-3">
                    {t('home.ctaSetup')}
                    <ArrowRight className="h-4 w-4" aria-hidden="true" />
                  </Link>
                  <Link to="/login" className="hcms-btn-secondary px-5 py-3">
                    {t('home.ctaSignIn')}
                  </Link>
                </>
              ) : (
                <>
                  <Link to="/login" className="hcms-btn-primary px-5 py-3">
                    {t('home.ctaSignIn')}
                    <ArrowRight className="h-4 w-4" aria-hidden="true" />
                  </Link>
                  <Link to="/setup" className="hcms-btn-secondary px-5 py-3">
                    {t('common.setup')}
                  </Link>
                </>
              )}
            </div>
          </div>
        </div>
      </section>

      {/* Core pillars */}
      <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
        <h2 className="text-2xl font-bold tracking-tight text-slate-900">{t('home.pillarsTitle')}</h2>
        <div className="mt-8 grid gap-6 md:grid-cols-3">
          {pillars.map((pillar) => {
            const Icon = pillar.icon;
            return (
              <div key={pillar.title} className="hcms-card p-6">
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg bg-brand-50 text-brand-700">
                  <Icon className="h-5 w-5" aria-hidden="true" />
                </div>
                <h3 className="text-base font-semibold text-slate-900">{pillar.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">{pillar.description}</p>
              </div>
            );
          })}
        </div>

        <div className="mt-10 flex items-start gap-3 rounded-xl border border-slate-200 bg-surface-muted p-5 text-sm text-slate-700">
          <Building2 className="mt-0.5 h-5 w-5 shrink-0 text-brand-700" aria-hidden="true" />
          <p>{t('home.supportedTypes')}</p>
        </div>
      </section>
    </PublicLayout>
  );
}
