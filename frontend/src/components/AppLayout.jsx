import { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowLeftRight,
  BarChart3,
  Boxes,
  LogOut,
  Menu,
  Package,
  PackagePlus,
  ShoppingCart,
  Store,
  Users,
  X
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';

const MENU_ITEMS = [
  { to: '/pos', label: 'Bán hàng POS', group: 'Bán hàng', icon: ShoppingCart, roles: ['CASHIER'] },
  { to: '/products', label: 'Hàng hóa', group: 'Danh mục', icon: Package, roles: ['CASHIER', 'WAREHOUSE', 'MANAGER'] },
  { to: '/inventory/stock', label: 'Tồn kho', group: 'Kho hàng', icon: Boxes, roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/inventory/receipts/new', label: 'Nhập kho', group: 'Kho hàng', icon: PackagePlus, roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/inventory/alerts', label: 'Cảnh báo', group: 'Kho hàng', icon: AlertTriangle, roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/reports/stock-movement', label: 'Nhập–Xuất–Tồn', group: 'Báo cáo', icon: ArrowLeftRight, roles: ['WAREHOUSE', 'MANAGER'] },
  { to: '/reports/revenue', label: 'Doanh thu', group: 'Báo cáo', icon: BarChart3, roles: ['MANAGER'] },
  { to: '/users', label: 'Nhân viên', group: 'Hệ thống', icon: Users, roles: ['MANAGER'] }
];

const ROLE_LABELS = {
  CASHIER: 'Thu ngân',
  WAREHOUSE: 'Nhân viên kho',
  MANAGER: 'Quản lý'
};

const ROLE_BADGE_STYLES = {
  CASHIER: 'bg-sky-500/15 text-sky-300 ring-sky-500/30',
  WAREHOUSE: 'bg-amber-500/15 text-amber-300 ring-amber-500/30',
  MANAGER: 'bg-emerald-500/15 text-emerald-300 ring-emerald-500/30'
};

function getInitials(name) {
  if (!name) return 'U';
  const parts = name.trim().split(/\s+/);
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

// Khung giao diện chung có sidebar điều hướng lọc theo vai trò
export default function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);

  const allowedMenu = MENU_ITEMS.filter((item) => user && item.roles.includes(user.role));
  const currentItem = allowedMenu.find((item) => location.pathname.startsWith(item.to));

  function handleLogout() {
    logout();
    navigate('/login', { replace: true });
  }

  const sidebarContent = (
    <div className="flex h-full flex-col bg-slate-950 text-slate-200">
      {/* Brand header */}
      <div className="flex items-center justify-between border-b border-slate-800/80 px-5 py-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-600 text-white shadow-sm ring-1 ring-emerald-400/30">
            <Store className="h-5 w-5" />
          </div>
          <div>
            <div className="text-sm font-bold tracking-tight text-white">Siêu thị Mini PSE</div>
            <div className="text-[11px] font-medium text-slate-400">POS &amp; Quản lý kho</div>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setMobileOpen(false)}
          className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
          aria-label="Đóng menu"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
        {allowedMenu.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) =>
                `group flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-emerald-600 text-white shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
                }`
              }
            >
              {({ isActive }) => (
                <>
                  <Icon
                    className={`h-4 w-4 shrink-0 transition-colors ${
                      isActive ? 'text-white' : 'text-slate-400 group-hover:text-emerald-400'
                    }`}
                  />
                  <span>{item.label}</span>
                </>
              )}
            </NavLink>
          );
        })}
      </nav>

      {/* User profile footer */}
      {user && (
        <div className="border-t border-slate-800/80 p-3">
          <div className="rounded-xl bg-slate-900/90 p-3 ring-1 ring-slate-800">
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-emerald-600/20 text-xs font-bold text-emerald-400 ring-1 ring-emerald-500/30">
                {getInitials(user.fullName)}
              </div>
              <div className="min-w-0 flex-1">
                <div className="truncate text-sm font-semibold text-white">{user.fullName}</div>
                <span
                  className={`mt-0.5 inline-flex items-center rounded-md px-1.5 py-0.5 text-[10px] font-semibold ring-1 ring-inset ${
                    ROLE_BADGE_STYLES[user.role] || 'bg-slate-700 text-slate-300 ring-slate-600'
                  }`}
                >
                  {ROLE_LABELS[user.role] || user.role}
                </span>
              </div>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="mt-3 flex w-full items-center justify-center gap-2 rounded-lg border border-slate-700/80 bg-slate-800/60 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-rose-500/40 hover:bg-rose-500/15 hover:text-rose-200"
            >
              <LogOut className="h-3.5 w-3.5" />
              Đăng xuất
            </button>
          </div>
        </div>
      )}
    </div>
  );

  return (
    <div className="min-h-screen bg-[#F6F8F7] text-slate-900 lg:flex">
      {/* Desktop sidebar */}
      <aside className="no-print hidden lg:fixed lg:inset-y-0 lg:left-0 lg:z-30 lg:block lg:w-64">
        {sidebarContent}
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="no-print fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-950/60 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <div className="relative z-10 w-72 max-w-[85vw] shadow-2xl">{sidebarContent}</div>
        </div>
      )}

      {/* Main content area */}
      <div className="flex min-h-screen flex-1 flex-col lg:pl-64">
        {/* Top bar (mobile menu + context header) */}
        <header className="no-print sticky top-0 z-20 flex h-14 items-center justify-between border-b border-slate-200/80 bg-white/90 px-4 backdrop-blur-md lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100 lg:hidden"
              aria-label="Mở menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="flex items-center gap-2 text-sm">
              <span className="font-semibold text-slate-800">
                {currentItem ? currentItem.label : 'Siêu thị Mini PSE'}
              </span>
              {currentItem && (
                <span className="hidden rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-medium text-slate-500 sm:inline-block">
                  {currentItem.group}
                </span>
              )}
            </div>
          </div>
          {user && (
            <div className="flex items-center gap-2 text-xs text-slate-500">
              <span className="hidden sm:inline">Xin chào,</span>
              <span className="font-semibold text-slate-800">{user.fullName}</span>
            </div>
          )}
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
