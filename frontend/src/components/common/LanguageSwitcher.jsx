import { Globe } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { SUPPORTED_LANGUAGES } from '../../i18n';

export default function LanguageSwitcher({ variant = 'light', id = 'language-selector' }) {
  const { i18n, t } = useTranslation();

  const isDark = variant === 'dark';

  return (
    <label
      htmlFor={id}
      className={`inline-flex items-center gap-1.5 rounded-lg border px-2.5 py-1.5 text-xs font-medium transition-colors ${
        isDark
          ? 'border-slate-700 bg-slate-800 text-slate-100 hover:border-slate-500'
          : 'border-slate-300 bg-white text-slate-700 hover:border-slate-400'
      }`}
    >
      <Globe className="h-3.5 w-3.5 shrink-0 opacity-75" aria-hidden="true" />
      <span className="sr-only">{t('common.language')}</span>
      <select
        id={id}
        aria-label={t('common.language')}
        value={i18n.resolvedLanguage || i18n.language || 'en'}
        onChange={(e) => i18n.changeLanguage(e.target.value)}
        className={`cursor-pointer bg-transparent pr-1 text-xs font-medium focus:outline-none ${
          isDark ? 'text-slate-100' : 'text-slate-800'
        }`}
      >
        {SUPPORTED_LANGUAGES.map((lang) => (
          <option
            key={lang.code}
            value={lang.code}
            className="bg-white text-slate-900"
          >
            {lang.nativeLabel}
          </option>
        ))}
      </select>
    </label>
  );
}
