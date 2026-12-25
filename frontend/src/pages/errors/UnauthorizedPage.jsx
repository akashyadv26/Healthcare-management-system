import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { ShieldAlert } from 'lucide-react';
import PublicLayout from '../../components/layout/PublicLayout';

export default function UnauthorizedPage() {
  const { t } = useTranslation();

  return (
    <PublicLayout>
      <div className="mx-auto max-w-md px-4 py-20 text-center">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-rose-50 text-rose-600">
          <ShieldAlert className="h-6 w-6" aria-hidden="true" />
        </div>
        <h1 className="text-2xl font-bold text-slate-900">{t('errors.unauthorizedTitle')}</h1>
        <p className="mt-2 text-sm text-slate-600">{t('errors.unauthorizedDesc')}</p>
        <Link to="/app" className="hcms-btn-primary mt-6">
          {t('common.dashboard')}
        </Link>
      </div>
    </PublicLayout>
  );
}
