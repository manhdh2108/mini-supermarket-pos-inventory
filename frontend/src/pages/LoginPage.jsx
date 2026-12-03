import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Boxes,
  Eye,
  EyeOff,
  Loader2,
  Lock,
  ScanBarcode,
  Store,
  User
} from 'lucide-react';
import { getDefaultRouteByRole, useAuth } from '../auth/AuthContext';
import { ErrorBanner } from '../components/StatusState';

// Màn 1: Đăng nhập (chuyển hướng theo vai trò: C -> /pos, W -> /inventory/stock, M -> /products)
export default function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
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
    <div className="grid min-h-screen grid-cols-1 bg-[#F6F8F7] lg:grid-cols-12">
      {/* Cột trái: Nhận diện hệ thống */}
      <div className="relative hidden flex-col justify-between overflow-hidden bg-slate-950 p-10 text-white lg:col-span-5 lg:flex xl:p-14">
        <div className="pointer-events-none absolute -right-24 -top-24 h-80 w-80 rounded-full bg-emerald-500/20 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 -left-24 h-80 w-80 rounded-full bg-teal-500/15 blur-3xl" />

        <div className="relative z-10 flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-600 text-white shadow-lg ring-1 ring-emerald-400/30">
            <Store className="h-6 w-6" />
          </div>
          <div>
            <div className="text-lg font-bold tracking-tight">Siêu thị Mini PSE</div>
            <div className="text-xs text-slate-400">Hệ thống POS &amp; Quản lý tồn kho</div>
          </div>
        </div>

        <div className="relative z-10 space-y-6">
          <h2 className="text-3xl font-bold leading-tight tracking-tight text-white">
            Vận hành quầy thu ngân và kho hàng chính xác từng lô.
          </h2>
          <p className="text-sm leading-relaxed text-slate-400">
            Kiểm soát bán hàng quét mã vạch, xuất kho theo hạn sử dụng FEFO và theo dõi lợi nhuận gộp theo thời gian thực.
          </p>

          <div className="space-y-3 pt-2">
            <FeatureRow
              icon={ScanBarcode}
              title="POS tiền mặt tốc độ cao"
              desc="Quét mã vạch HID, báo giá tự động và in hóa đơn 80mm."
            />
            <FeatureRow
              icon={Boxes}
              title="Tồn kho theo lô &amp; lớp nhập"
              desc="Tự động tách tồn bán được (ATP), cảnh báo cận hạn &amp; thiếu hàng."
            />
            <FeatureRow
              icon={BarChart3}
              title="Báo cáo doanh thu &amp; N–X–T"
              desc="Tổng hợp doanh thu thuần, giá vốn COGS và lãi gộp theo ngày."
            />
          </div>
        </div>

        <div className="relative z-10 text-xs text-slate-500">
          Phân quyền theo vai trò: Thu ngân · Nhân viên kho · Quản lý
        </div>
      </div>

      {/* Cột phải: Form đăng nhập */}
      <div className="flex items-center justify-center px-4 py-12 lg:col-span-7">
        <div className="w-full max-w-md">
          <div className="mb-8 flex items-center justify-center gap-3 lg:hidden">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-600 text-white shadow-sm">
              <Store className="h-5 w-5" />
            </div>
            <div>
              <div className="text-lg font-bold text-slate-900">Siêu thị Mini PSE</div>
              <div className="text-xs text-slate-500">Hệ thống POS &amp; Tồn kho</div>
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200/80 bg-white p-8 shadow-soft">
            <div>
              <h1 className="text-2xl font-bold tracking-tight text-slate-900">Đăng nhập</h1>
              <p className="mt-1.5 text-sm text-slate-500">
                Nhập tài khoản nhân viên để bắt đầu ca làm việc.
              </p>
            </div>

            <form onSubmit={handleSubmit} className="mt-6 space-y-5">
              <ErrorBanner error={error} />

              <div>
                <label className="block text-sm font-medium text-slate-700" htmlFor="username">
                  Tên đăng nhập
                </label>
                <div className="relative mt-1.5">
                  <User className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <input
                    id="username"
                    type="text"
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                    autoFocus
                    required
                    placeholder="Ví dụ: quanly01, thungan01, kho01"
                    className="w-full rounded-xl border border-slate-300 bg-white py-2.5 pl-10 pr-3.5 text-sm text-slate-900 placeholder:text-slate-400 transition focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                  />
                </div>
              </div>

              <div>
                <label className="block text-sm font-medium text-slate-700" htmlFor="password">
                  Mật khẩu
                </label>
                <div className="relative mt-1.5">
                  <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <input
                    id="password"
                    type={showPassword ? 'text' : 'password'}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    required
                    placeholder="Nhập mật khẩu"
                    className="w-full rounded-xl border border-slate-300 bg-white py-2.5 pl-10 pr-10 text-sm text-slate-900 placeholder:text-slate-400 transition focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((v) => !v)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 rounded-md p-1 text-slate-400 hover:text-slate-600"
                    aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                  >
                    {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 focus:outline-none focus:ring-2 focus:ring-emerald-500/40 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                {submitting ? 'Đang đăng nhập...' : 'Đăng nhập vào hệ thống'}
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}

function FeatureRow({ icon: Icon, title, desc }) {
  return (
    <div className="flex items-start gap-3.5 rounded-xl bg-white/5 p-3.5 ring-1 ring-white/10">
      <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-emerald-500/20 text-emerald-400">
        <Icon className="h-4 w-4" />
      </div>
      <div>
        <div className="text-sm font-semibold text-white">{title}</div>
        <div className="mt-0.5 text-xs text-slate-400">{desc}</div>
      </div>
    </div>
  );
}
