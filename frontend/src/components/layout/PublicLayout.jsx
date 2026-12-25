import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import BrandMark from '../ui/BrandMark';
import LanguageSwitcher from '../common/LanguageSwitcher';
import { useAuth } from '../../context/AuthContext';

export default function PublicLayout({ children }) {
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();

  return (
    <div className="flex min-h-screen flex-col bg-white text-slate-900">
      <header className="sticky top-0 z-20 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3.5 sm:px-6">
          <Link to="/" className="shrink-0">
            <BrandMark subtitle={t('app.tagline')} />
          </Link>

          <div className="flex items-center gap-2.5 sm:gap-3">
            <LanguageSwitcher id="public-language-selector" />
            {isAuthenticated ? (
              <Link to="/app" className="hcms-btn-primary py-2">
                {t('common.dashboard')}
              </Link>
            ) : (
              <Link to="/login" className="hcms-btn-primary py-2">
                {t('common.signIn')}
              </Link>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1">{children}</main>

      <footer className="border-t border-slate-200 bg-surface-muted">
        <div className="mx-auto flex max-w-6xl flex-col gap-2 px-4 py-6 text-xs text-slate-600 sm:flex-row sm:items-center sm:justify-between sm:px-6">
          <p>{t('home.footerNote')}</p>
          <p className="shrink-0 font-medium text-slate-500">Apache License 2.0</p>
        </div>
      </footer>
    </div>
  );
}
