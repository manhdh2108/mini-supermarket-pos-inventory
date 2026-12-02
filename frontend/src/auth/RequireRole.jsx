import { Navigate, useLocation } from 'react-router-dom';
import { getDefaultRouteByRole, useAuth } from './AuthContext';

// Chặn route theo vai trò người dùng; Backend vẫn là nơi kiểm tra quyền cuối cùng (Mục 9.1)
export default function RequireRole({ roles, children }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center text-slate-600">
        Đang kiểm tra phiên đăng nhập...
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (roles && roles.length > 0 && !roles.includes(user.role)) {
    return <Navigate to={getDefaultRouteByRole(user.role)} replace />;
  }

  return children;
}
