import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import AppShell from '../../components/layout/AppShell';
import Alert from '../../components/ui/Alert';
import Spinner from '../../components/ui/Spinner';
import { extractApiError, settingsApi } from '../../api/endpoints';
import { useAuth } from '../../context/AuthContext';

export default function SettingsPage() {
  const { t } = useTranslation();
  const { hasPermission } = useAuth();
  const canManage = hasPermission('settings:manage');

  const [settings, setSettings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    settingsApi.list()
      .then((d) => setSettings(d || []))
      .catch((e) => setError(extractApiError(e, t('common.errorGeneric')).message))
      .finally(() => setLoading(false));
  }, [t]);

  async function handleSave(e) {
    e.preventDefault();
    setSaving(true); setError(''); setSuccess('');
    try {
      const updated = await settingsApi.upsert(
        settings.map((s) => ({
          settingKey: s.settingKey,
          settingValue: s.settingValue,
          valueType: s.valueType,
          description: s.description,
        }))
      );
      setSettings(updated);
      setSuccess('Settings saved.');
    } catch (err) {
      setError(extractApiError(err, t('common.errorGeneric')).message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <AppShell>
      <div className="max-w-3xl space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Organization Settings</h1>
          <p className="text-sm text-slate-600">Configure date format, optional modules, and appointment defaults without modifying code.</p>
        </div>

        {error && <Alert variant="error">{error}</Alert>}
        {success && <Alert variant="success">{success}</Alert>}

        {loading ? (
          <div className="flex justify-center py-12"><Spinner size="lg" /></div>
        ) : (
          <form onSubmit={handleSave} className="hcms-card divide-y divide-slate-100">
            {settings.map((s, idx) => (
              <div key={s.settingKey} className="flex flex-col gap-2 p-5 sm:flex-row sm:items-center sm:justify-between">
                <div className="min-w-0">
                  <p className="font-mono text-xs font-semibold text-slate-800">{s.settingKey}</p>
                  {s.description && <p className="text-xs text-slate-500">{s.description}</p>}
                </div>
                {s.valueType === 'BOOLEAN' ? (
                  <select
                    disabled={!canManage}
                    className="hcms-input sm:w-44"
                    value={s.settingValue || 'false'}
                    onChange={(e) => {
                      const next = [...settings];
                      next[idx] = { ...s, settingValue: e.target.value };
                      setSettings(next);
                    }}
                  >
                    <option value="true">Enabled (true)</option>
                    <option value="false">Disabled (false)</option>
                  </select>
                ) : (
                  <input
                    disabled={!canManage}
                    className="hcms-input sm:w-56"
                    value={s.settingValue || ''}
                    onChange={(e) => {
                      const next = [...settings];
                      next[idx] = { ...s, settingValue: e.target.value };
                      setSettings(next);
                    }}
                  />
                )}
              </div>
            ))}
            {canManage && (
              <div className="flex justify-end p-4">
                <button type="submit" disabled={saving} className="hcms-btn-primary">
                  {saving ? 'Saving...' : t('common.save')}
                </button>
              </div>
            )}
          </form>
        )}
      </div>
    </AppShell>
  );
}
