import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import LanguageSwitcher from '../components/common/LanguageSwitcher';
import i18n from '../i18n';

describe('LanguageSwitcher', () => {
  it('switches language dynamically across English, Marathi, and Hindi without reload', async () => {
    const user = userEvent.setup();
    await i18n.changeLanguage('en');

    render(<LanguageSwitcher />);
    const select = screen.getByRole('combobox');
    expect(select).toHaveValue('en');

    await user.selectOptions(select, 'mr');
    expect(i18n.language).toBe('mr');
    expect(window.localStorage.getItem('openhcms_lang')).toBe('mr');

    await user.selectOptions(select, 'hi');
    expect(i18n.language).toBe('hi');
    expect(document.documentElement.lang).toBe('hi');
  });
});
