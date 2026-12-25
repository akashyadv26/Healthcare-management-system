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
  createRole: (payload, organizationId) =>
    apiClient
      .post('/rbac/roles', payload, { params: organizationId ? { organizationId } : undefined })
      .then((r) => r.data.data),
  updateRolePermissions: (id, permissionCodes) =>
    apiClient.put(`/rbac/roles/${id}/permissions`, { permissionCodes }).then((r) => r.data.data),
};

export const organizationApi = {
  list: () => apiClient.get('/organizations').then((r) => r.data.data),
  getCurrent: () => apiClient.get('/organizations/current').then((r) => r.data.data),
  create: (payload) => apiClient.post('/organizations', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/organizations/${id}`, payload).then((r) => r.data.data),
  updateStatus: (id, status) =>
    apiClient.patch(`/organizations/${id}/status`, { status }).then((r) => r.data.data),
};

export const branchApi = {
  list: (organizationId) =>
    apiClient
      .get('/branches', { params: organizationId ? { organizationId } : undefined })
      .then((r) => r.data.data),
  create: (payload) => apiClient.post('/branches', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/branches/${id}`, payload).then((r) => r.data.data),
  remove: (id) => apiClient.delete(`/branches/${id}`).then((r) => r.data),
};

export const settingsApi = {
  list: () => apiClient.get('/settings').then((r) => r.data.data),
  upsert: (settings) => apiClient.put('/settings', { settings }).then((r) => r.data.data),
};

export const userApi = {
  list: () => apiClient.get('/users').then((r) => r.data.data),
  create: (payload) => apiClient.post('/users', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/users/${id}`, payload).then((r) => r.data.data),
  updateStatus: (id, active) =>
    apiClient.patch(`/users/${id}/status`, { active }).then((r) => r.data.data),
};

export const auditApi = {
  listLogs: (params) => apiClient.get('/audit-logs', { params }).then((r) => r.data.data),
};

export const serviceApi = {
  list: () => apiClient.get('/services').then((r) => r.data.data),
  create: (payload) => apiClient.post('/services', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/services/${id}`, payload).then((r) => r.data.data),
  upsertTranslation: (id, payload) => apiClient.put(`/services/${id}/translations`, payload).then((r) => r.data.data),
};

export const pricingApi = {
  list: () => apiClient.get('/pricing').then((r) => r.data.data),
  history: (id) => apiClient.get(`/pricing/${id}/history`).then((r) => r.data.data),
  create: (payload) => apiClient.post('/pricing', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/pricing/${id}`, payload).then((r) => r.data.data),
  publish: (id, published) => apiClient.patch(`/pricing/${id}/publish`, { published }).then((r) => r.data.data),
};

export const contentApi = {
  listPages: () => apiClient.get('/pages').then((r) => r.data.data),
  createPage: (payload) => apiClient.post('/pages', payload).then((r) => r.data.data),
  upsertTranslation: (id, payload) => apiClient.put(`/pages/${id}/translations`, payload).then((r) => r.data.data),
  publishPage: (id, published) => apiClient.patch(`/pages/${id}/publish`, { published }).then((r) => r.data.data),
};

export const complianceApi = {
  list: () => apiClient.get('/compliance').then((r) => r.data.data),
  create: (payload) => apiClient.post('/compliance', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/compliance/${id}`, payload).then((r) => r.data.data),
};

export const publicApi = {
  getProfile: (slug) => apiClient.get(`/public/${slug}/profile`).then((r) => r.data.data),
  getPages: (slug, lang = 'en') => apiClient.get(`/public/${slug}/pages`, { params: { lang } }).then((r) => r.data.data),
  getPrices: (slug, lang = 'en') => apiClient.get(`/public/${slug}/prices`, { params: { lang } }).then((r) => r.data.data),
};

export const patientApi = {
  list: (q) => apiClient.get('/patients', { params: q ? { q } : undefined }).then((r) => r.data.data),
  create: (payload) => apiClient.post('/patients', payload).then((r) => r.data.data),
};

export const doctorApi = {
  list: () => apiClient.get('/doctors').then((r) => r.data.data),
  create: (payload) => apiClient.post('/doctors', payload).then((r) => r.data.data),
};

export const appointmentApi = {
  list: () => apiClient.get('/appointments').then((r) => r.data.data),
  book: (payload) => apiClient.post('/appointments', payload).then((r) => r.data.data),
  updateStatus: (id, status) => apiClient.patch(`/appointments/${id}/status`, { status }).then((r) => r.data.data),
};

export const labApi = {
  listTests: () => apiClient.get('/lab/tests').then((r) => r.data.data),
  listRequests: () => apiClient.get('/lab/requests').then((r) => r.data.data),
};

export const billingApi = {
  listInvoices: () => apiClient.get('/invoices').then((r) => r.data.data),
  recordPayment: (id, payload) => apiClient.post(`/invoices/${id}/payments`, payload).then((r) => r.data.data),
};

export const notificationApi = {
  list: () => apiClient.get('/notifications').then((r) => r.data.data),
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
