import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/common/ProtectedRoute';
import PublicHomePage from './pages/public/PublicHomePage';
import PublicOrgWebsitePage from './pages/public/PublicOrgWebsitePage';
import LoginPage from './pages/auth/LoginPage';
import SetupWizardPage from './pages/auth/SetupWizardPage';
import DashboardPage from './pages/dashboard/DashboardPage';
import RbacCatalogPage from './pages/admin/RbacCatalogPage';
import AuditLogsPage from './pages/admin/AuditLogsPage';
import AccountSecurityPage from './pages/admin/AccountSecurityPage';
import OrganizationsPage from './pages/admin/OrganizationsPage';
import BranchesPage from './pages/admin/BranchesPage';
import UsersPage from './pages/admin/UsersPage';
import SettingsPage from './pages/admin/SettingsPage';
import ServicesPricingPage from './pages/admin/ServicesPricingPage';
import WebsiteContentPage from './pages/admin/WebsiteContentPage';
import PatientsPage from './pages/clinical/PatientsPage';
import DoctorsPage from './pages/clinical/DoctorsPage';
import AppointmentsPage from './pages/clinical/AppointmentsPage';
import OperationsPage from './pages/operations/OperationsPage';
import UnauthorizedPage from './pages/errors/UnauthorizedPage';
import NotFoundPage from './pages/errors/NotFoundPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<PublicHomePage />} />
          <Route path="/org/:orgSlug" element={<PublicOrgWebsitePage />} />
          <Route path="/org/:orgSlug/prices" element={<PublicOrgWebsitePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/setup" element={<SetupWizardPage />} />
          <Route path="/unauthorized" element={<UnauthorizedPage />} />

          <Route path="/app" element={<ProtectedRoute><DashboardPage /></ProtectedRoute>} />
          <Route path="/app/patients" element={<ProtectedRoute requiredPermission="patient:read"><PatientsPage /></ProtectedRoute>} />
          <Route path="/app/doctors" element={<ProtectedRoute requiredPermission="doctor:read"><DoctorsPage /></ProtectedRoute>} />
          <Route path="/app/appointments" element={<ProtectedRoute requiredPermission="appointment:read"><AppointmentsPage /></ProtectedRoute>} />
          <Route path="/app/operations" element={<ProtectedRoute><OperationsPage /></ProtectedRoute>} />
          <Route path="/app/services-pricing" element={<ProtectedRoute requiredPermission="pricing:read"><ServicesPricingPage /></ProtectedRoute>} />
          <Route path="/app/website" element={<ProtectedRoute requiredPermission="content:read"><WebsiteContentPage /></ProtectedRoute>} />
          <Route path="/app/organizations" element={<ProtectedRoute requiredPermission="org:read"><OrganizationsPage /></ProtectedRoute>} />
          <Route path="/app/branches" element={<ProtectedRoute requiredPermission="branch:read"><BranchesPage /></ProtectedRoute>} />
          <Route path="/app/users" element={<ProtectedRoute requiredPermission="user:read"><UsersPage /></ProtectedRoute>} />
          <Route path="/app/settings" element={<ProtectedRoute requiredPermission="settings:read"><SettingsPage /></ProtectedRoute>} />
          <Route path="/app/rbac" element={<ProtectedRoute requiredPermission="role:read"><RbacCatalogPage /></ProtectedRoute>} />
          <Route path="/app/audit-logs" element={<ProtectedRoute requiredPermission="audit:read"><AuditLogsPage /></ProtectedRoute>} />
          <Route path="/app/account" element={<ProtectedRoute><AccountSecurityPage /></ProtectedRoute>} />

          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
