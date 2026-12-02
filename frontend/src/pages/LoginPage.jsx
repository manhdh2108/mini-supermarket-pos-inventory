import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { getDefaultRouteByRole, useAuth } from '../auth/AuthContext';
import { ErrorBanner } from '../components/StatusState';

// Màn 1: Đăng nhập (chuyển hướng theo vai trò: C -> /pos, W -> /inventory/stock, M -> /products)
export default function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  if (user) {
    return <Navigate to={getDefaultRouteByRole(user.role)} replace />;
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const loggedInUser = await login(username.trim(), password);
      navigate(getDefaultRouteByRole(loggedInUser.role), { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 px-4">
      <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
        <h1 className="text-center text-2xl font-bold text-emerald-700">Siêu thị Mini PSE</h1>
        <p className="mt-1 text-center text-sm text-slate-500">Đăng nhập hệ thống POS &amp; Tồn kho</p>

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <ErrorBanner error={error} />

          <div>
            <label className="block text-sm font-medium text-slate-700" htmlFor="username">
              Tên đăng nhập
            </label>
            <input
              id="username"
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoFocus
              required
              placeholder="Ví dụ: quanly01, thungan01, kho01"
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700" htmlFor="password">
              Mật khẩu
            </label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-md bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
          >
            {submitting ? 'Đang đăng nhập...' : 'Đăng nhập'}
          </button>
        </form>
      </div>
    </div>
  );
}
