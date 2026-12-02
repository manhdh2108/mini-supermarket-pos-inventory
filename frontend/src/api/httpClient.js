import axios from 'axios';

const TOKEN_KEY = 'minimart_access_token';
const USER_KEY = 'minimart_current_user';

export const USE_MOCK = String(import.meta.env.VITE_USE_MOCK || 'false') === 'true';

// Đọc/ghi token trong sessionStorage có bọc try/catch (Mục 9.1)
export function getStoredToken() {
  try {
    return sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setStoredAuth(token, user) {
  try {
    sessionStorage.setItem(TOKEN_KEY, token);
    if (user) {
      sessionStorage.setItem(USER_KEY, JSON.stringify(user));
    }
  } catch {
    // Bỏ qua nếu trình duyệt chặn sessionStorage
  }
}

export function getStoredUser() {
  try {
    const raw = sessionStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function clearStoredAuth() {
  try {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
  } catch {
    // Bỏ qua lỗi storage
  }
}

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
});

// Tự động gắn JWT vào mọi request
httpClient.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Xử lý 401 -> xóa token, chuyển /login; chuẩn hóa lỗi khác thành { code, message, details }
httpClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (!error.response) {
      return Promise.reject({
        code: 'NETWORK_ERROR',
        message: 'Không thể kết nối đến máy chủ hoặc hết thời gian chờ',
        details: []
      });
    }

    const { status, data } = error.response;
    const isLoginEndpoint = error.config?.url?.includes('/auth/login');
    if (status === 401 && !isLoginEndpoint) {
      clearStoredAuth();
      if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }

    return Promise.reject({
      status,
      code: data?.code || 'UNKNOWN_ERROR',
      message: data?.message || 'Đã xảy ra lỗi, vui lòng thử lại',
      details: Array.isArray(data?.details) ? data.details : []
    });
  }
);

export default httpClient;
