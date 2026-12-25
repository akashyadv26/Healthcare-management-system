const LOCALE_MAP = {
  en: 'en-IN',
  mr: 'mr-IN',
  hi: 'hi-IN',
};

export function resolveLocale(lang) {
  return LOCALE_MAP[lang] || 'en-IN';
}

export function formatDateTime(isoValue, lang = 'en') {
  if (!isoValue) return '—';
  try {
    return new Intl.DateTimeFormat(resolveLocale(lang), {
      dateStyle: 'medium',
      timeStyle: 'short',
    }).format(new Date(isoValue));
  } catch {
    return String(isoValue);
  }
}

export function formatNumber(value, lang = 'en') {
  if (value === null || value === undefined) return '0';
  try {
    return new Intl.NumberFormat(resolveLocale(lang)).format(value);
  } catch {
    return String(value);
  }
}

export function formatCurrency(amount, currency = 'INR', lang = 'en') {
  try {
    return new Intl.NumberFormat(resolveLocale(lang), {
      style: 'currency',
      currency,
    }).format(amount);
  } catch {
    return `${currency} ${amount}`;
  }
}
