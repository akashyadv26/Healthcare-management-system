import { useAuth } from '../../context/AuthContext';

export default function PermissionGate({ permission, fallback = null, children }) {
  const { hasPermission } = useAuth();
  return hasPermission(permission) ? children : fallback;
}
