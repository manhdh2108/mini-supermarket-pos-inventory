import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const MENU_ITEMS = [
  { to: '/pos', label: 'Bán hàng POS', roles: ['CASHIER'] },
  { to: '/products', label: 'Hàng hóa', roles: ['CASHIER', 'WAREHOUSE', 'MANAGER'] },
  { to: '/inventory/stock', label: 'Tồn kho', roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/inventory/receipts/new', label: 'Nhập kho', roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/inventory/alerts', label: 'Cảnh báo', roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/reports/stock-movement', label: 'Nhập–Xuất–Tồn', roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/reports/revenue', label: 'Doanh thu', roles: ['MANAGER'] }
];

const ROLE_LABELS = {
  CASHIER: 'Thu ngân',
  WAREHOUSE: 'Nhân viên kho',
  MANAGER: 'Quản lý'
};

// Khung giao diện chung có menu lọc theo vai trò
export default function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const allowedMenu = MENU_ITEMS.filter((item) => user && item.roles.includes(user.role));

  function handleLogout() {
    logout();
    navigate('/login', { replace: true });
  }

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="no-print border-b border-slate-200 bg-white shadow-sm">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-4 py-3">
          <div className="flex items-center gap-6">
            <span className="text-lg font-bold text-emerald-700">Siêu thị Mini PSE</span>
            <nav className="flex flex-wrap items-center gap-1">
              {allowedMenu.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) =>
                    `rounded-md px-3 py-1.5 text-sm font-medium transition ${
                      isActive
                        ? 'bg-emerald-600 text-white'
                        : 'text-slate-700 hover:bg-slate-100'
                    }`
                  }
                >
                  {item.label}
                </NavLink>
              ))}
            </nav>
          </div>
          {user && (
            <div className="flex items-center gap-3 text-sm">
              <div className="text-right">
                <div className="font-medium text-slate-800">{user.fullName}</div>
                <div className="text-xs text-slate-500">{ROLE_LABELS[user.role] || user.role}</div>
              </div>
              <button
                type="button"
                onClick={handleLogout}
                className="rounded-md border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
              >
                Đăng xuất
              </button>
            </div>
          )}
        </div>
      </header>
      <main className="mx-auto max-w-7xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  );
}
