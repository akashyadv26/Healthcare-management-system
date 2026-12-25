import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import LoginPage from '../pages/auth/LoginPage';
import { AuthProvider } from '../context/AuthContext';
import i18n from '../i18n';
import * as endpoints from '../api/endpoints';

describe('LoginPage', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('en');
    vi.restoreAllMocks();
  });

  it('validates empty email and password fields before calling API', async () => {
    const loginSpy = vi.spyOn(endpoints.authApi, 'login');
    const user = userEvent.setup();

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/login']}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    await user.click(screen.getByRole('button', { name: 'Sign In' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Email address is required.');
    expect(loginSpy).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText('Email Address'), 'admin@clinic.org');
    await user.click(screen.getByRole('button', { name: 'Sign In' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Password is required.');
    expect(loginSpy).not.toHaveBeenCalled();
  });

  it('signs in and navigates to dashboard on valid credentials', async () => {
    vi.spyOn(endpoints.authApi, 'login').mockResolvedValue({
      accessToken: 'jwt-access',
      refreshToken: 'jwt-refresh',
      user: {
        id: 1,
        fullName: 'Dr. Meera Joshi',
        email: 'meera@clinic.org',
        roles: ['ORG_ADMIN'],
        permissions: ['org:read'],
      },
    });
    vi.spyOn(endpoints.healthApi, 'getStatus').mockResolvedValue({ status: 'UP' });

    const user = userEvent.setup();
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/login']}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/app" element={<div>Dashboard Loaded</div>} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    await user.type(screen.getByLabelText('Email Address'), 'meera@clinic.org');
    await user.type(screen.getByLabelText('Password'), 'StrongPass#2026');
    await user.click(screen.getByRole('button', { name: 'Sign In' }));

    expect(await screen.findByText('Dashboard Loaded')).toBeInTheDocument();
    expect(window.sessionStorage.getItem('openhcms_access_token')).toBe('jwt-access');
  });

  it('shows locked account alert when backend responds ACCOUNT_LOCKED', async () => {
    vi.spyOn(endpoints.authApi, 'login').mockRejectedValue({
      response: {
        status: 423,
        data: { message: 'Locked', error: { code: 'ACCOUNT_LOCKED' } },
      },
    });

    const user = userEvent.setup();
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/login']}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    await user.type(screen.getByLabelText('Email Address'), 'user@clinic.org');
    await user.type(screen.getByLabelText('Password'), 'WrongPass#1');
    await user.click(screen.getByRole('button', { name: 'Sign In' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/temporarily locked/i);
  });
});
