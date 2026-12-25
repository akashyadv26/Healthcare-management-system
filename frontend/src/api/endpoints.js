import apiClient from './client';

export const healthApi = {
  getStatus: () => apiClient.get('/health').then((r) => r.data.data),
  getLanguages: () => apiClient.get('/meta/languages').then((r) => r.data.data),
};

export const setupApi = {
  getStatus: () => apiClient.get('/setup/status').then((r) => r.data.data),
  initialize: (payload, setupToken) =>
    apiClient
      .post('/setup/initialize', payload, {
        headers: setupToken ? { 'X-Setup-Token': setupToken } : undefined,
      })
      .then((r) => r.data.data),
};

export const authApi = {
  login: (payload) => apiClient.post('/auth/login', payload).then((r) => r.data.data),
  logout: (refreshToken, revokeAll = false) =>
    apiClient.post('/auth/logout', { refreshToken, revokeAll }).then((r) => r.data),
  me: () => apiClient.get('/auth/me').then((r) => r.data.data),
  changePassword: (payload) =>
    apiClient.post('/auth/change-password', payload).then((r) => r.data),
};

export const rbacApi = {
  listRoles: () => apiClient.get('/rbac/roles').then((r) => r.data.data),
  listPermissions: () => apiClient.get('/rbac/permissions').then((r) => r.data.data),
};

export const auditApi = {
  listLogs: (params) => apiClient.get('/audit-logs', { params }).then((r) => r.data.data),
};

export function extractApiError(error, fallbackMessage) {
  const data = error?.response?.data;
  if (!data) {
    return { code: 'NETWORK_ERROR', message: fallbackMessage, details: null };
  }
  return {
    code: data.error?.code || 'ERROR',
    message: data.message || fallbackMessage,
    details: data.error?.details || null,
  };
}
