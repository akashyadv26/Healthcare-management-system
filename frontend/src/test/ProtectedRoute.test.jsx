import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import ProtectedRoute from '../components/common/ProtectedRoute';
import { AuthProvider } from '../context/AuthContext';
import * as endpoints from '../api/endpoints';
import { tokenStorage } from '../utils/tokenStorage';

describe('ProtectedRoute', () => {
  it('redirects unauthenticated visitors to /login', async () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/app']}>
          <Routes>
            <Route path="/login" element={<div>Login View</div>} />
            <Route
              path="/app"
              element={
                <ProtectedRoute>
                  <div>Secret Dashboard</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByText('Login View')).toBeInTheDocument();
  });

  it('redirects authenticated users lacking required permission to /unauthorized', async () => {
    tokenStorage.setTokens('valid-token', 'valid-refresh');
    vi.spyOn(endpoints.authApi, 'me').mockResolvedValue({
      id: 2,
      fullName: 'Patient User',
      email: 'patient@clinic.org',
      roles: ['PATIENT'],
      permissions: ['self:profile'],
    });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/app/audit-logs']}>
          <Routes>
            <Route path="/unauthorized" element={<div>Access Denied View</div>} />
            <Route
              path="/app/audit-logs"
              element={
                <ProtectedRoute requiredPermission="audit:read">
                  <div>Audit Logs View</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    expect(await screen.findByText('Access Denied View')).toBeInTheDocument();
  });
});
