import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/endpoints';
import { tokenStorage } from '../utils/tokenStorage';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadProfile = useCallback(async () => {
    const token = tokenStorage.getAccessToken();
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const profile = await authApi.me();
      setUser(profile);
    } catch {
      tokenStorage.clear();
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProfile();
    const handleExpired = () => {
      setUser(null);
    };
    window.addEventListener('openhcms:session-expired', handleExpired);
    return () => window.removeEventListener('openhcms:session-expired', handleExpired);
  }, [loadProfile]);

  const applyAuthSession = useCallback((authResponse) => {
    tokenStorage.setTokens(authResponse.accessToken, authResponse.refreshToken);
    setUser(authResponse.user);
    return authResponse.user;
  }, []);

  const login = useCallback(
    async (credentials) => {
      const authResponse = await authApi.login(credentials);
      return applyAuthSession(authResponse);
    },
    [applyAuthSession]
  );

  const logout = useCallback(async (revokeAll = false) => {
    const refreshToken = tokenStorage.getRefreshToken();
    try {
      await authApi.logout(refreshToken, revokeAll);
    } catch {
      // still clear client session if backend is unreachable
    } finally {
      tokenStorage.clear();
      setUser(null);
    }
  }, []);

  const hasPermission = useCallback(
    (permissionCode) => {
      if (!user) return false;
      return Array.isArray(user.permissions) && user.permissions.includes(permissionCode);
    },
    [user]
  );

  const value = useMemo(
    () => ({
      user,
      loading,
      isAuthenticated: Boolean(user),
      login,
      logout,
      applyAuthSession,
      hasPermission,
      refreshProfile: loadProfile,
    }),
    [user, loading, login, logout, applyAuthSession, hasPermission, loadProfile]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
