const ACCESS_TOKEN_KEY = 'openhcms_access_token';
const REFRESH_TOKEN_KEY = 'openhcms_refresh_token';

export const tokenStorage = {
  getAccessToken() {
    try {
      return window.sessionStorage.getItem(ACCESS_TOKEN_KEY);
    } catch {
      return null;
    }
  },
  getRefreshToken() {
    try {
      return window.sessionStorage.getItem(REFRESH_TOKEN_KEY);
    } catch {
      return null;
    }
  },
  setTokens(accessToken, refreshToken) {
    try {
      if (accessToken) window.sessionStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
      if (refreshToken) window.sessionStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
    } catch {
      // ignore storage quota errors
    }
  },
  clear() {
    try {
      window.sessionStorage.removeItem(ACCESS_TOKEN_KEY);
      window.sessionStorage.removeItem(REFRESH_TOKEN_KEY);
    } catch {
      // ignore storage errors
    }
  },
};
