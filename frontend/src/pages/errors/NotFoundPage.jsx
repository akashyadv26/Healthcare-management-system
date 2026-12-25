import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import PublicLayout from '../../components/layout/PublicLayout';

export default function NotFoundPage() {
  const { t } = useTranslation();

  return (
    <PublicLayout>
      <div className="mx-auto max-w-md px-4 py-20 text-center">
        <p className="text-sm font-semibold text-brand-700">404</p>
        <h1 className="mt-1 text-2xl font-bold text-slate-900">{t('errors.notFoundTitle')}</h1>
        <p className="mt-2 text-sm text-slate-600">{t('errors.notFoundDesc')}</p>
        <Link to="/" className="hcms-btn-primary mt-6">
          {t('common.home')}
        </Link>
      </div>
    </PublicLayout>
  );
}
