import { createContext, useContext, useEffect, useState } from 'react';
import { getMeApi, loginApi } from '../api/authApi';
import { clearStoredAuth, getStoredToken, getStoredUser, setStoredAuth } from '../api/httpClient';

const AuthContext = createContext(null);

// Route mặc định sau khi đăng nhập theo vai trò (Mục 9.2)
export function getDefaultRouteByRole(role) {
  switch (role) {
    case 'CASHIER':
      return '/pos';
    case 'WAREHOUSE':
      return '/inventory/stock';
    case 'MANAGER':
      return '/products';
    default:
      return '/login';
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getStoredUser());
  const [loading, setLoading] = useState(() => Boolean(getStoredToken()));

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      setLoading(false);
      return;
    }
    let mounted = true;
    getMeApi()
      .then((me) => {
        if (mounted) {
          setUser(me);
          setStoredAuth(token, me);
        }
      })
      .catch(() => {
        if (mounted) {
          clearStoredAuth();
          setUser(null);
        }
      })
      .finally(() => {
        if (mounted) setLoading(false);
      });
    return () => {
      mounted = false;
    };
  }, []);

  async function login(username, password) {
    const data = await loginApi(username, password);
    setStoredAuth(data.accessToken, data.user);
    setUser(data.user);
    return data.user;
  }

  function logout() {
    clearStoredAuth();
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth phải được dùng bên trong AuthProvider');
  }
  return ctx;
}
