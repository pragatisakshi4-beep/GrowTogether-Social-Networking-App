import { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('gt_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => localStorage.getItem('gt_token'));
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('gt_token')));

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    authApi
      .me()
      .then((summary) => {
        setUser(summary);
        localStorage.setItem('gt_user', JSON.stringify(summary));
      })
      .catch(() => {
        localStorage.removeItem('gt_token');
        localStorage.removeItem('gt_user');
        setToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, [token]);

  const loginSuccess = (authData) => {
    localStorage.setItem('gt_token', authData.token);
    localStorage.setItem('gt_user', JSON.stringify(authData.user));
    setToken(authData.token);
    setUser(authData.user);
  };

  const refreshUser = async () => {
    const summary = await authApi.me();
    setUser(summary);
    localStorage.setItem('gt_user', JSON.stringify(summary));
    return summary;
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } catch {
      // Ignore network errors on logout
    }
    localStorage.removeItem('gt_token');
    localStorage.removeItem('gt_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, loginSuccess, refreshUser, logout, isAdmin: user?.role === 'ADMIN' }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
