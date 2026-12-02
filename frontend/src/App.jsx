import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, getDefaultRouteByRole, useAuth } from './auth/AuthContext';
import RequireRole from './auth/RequireRole';
import AppLayout from './components/AppLayout';
import AlertsPage from './pages/AlertsPage';
import LoginPage from './pages/LoginPage';
import PlaceholderPage from './pages/PlaceholderPage';
import ProductFormPage from './pages/ProductFormPage';
import ProductListPage from './pages/ProductListPage';
import ReceiptNewPage from './pages/ReceiptNewPage';
import StockPage from './pages/StockPage';

function RootRedirect() {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={getDefaultRouteByRole(user.role)} replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<RootRedirect />} />

          <Route
            element={
              <RequireRole roles={['CASHIER', 'WAREHOUSE', 'MANAGER']}>
                <AppLayout />
              </RequireRole>
            }
          >
            <Route
              path="/pos"
              element={
                <RequireRole roles={['CASHIER']}>
                  <PlaceholderPage title="Bán hàng POS (T-17)" />
                </RequireRole>
              }
            />
            <Route
              path="/pos/orders/:id"
              element={
                <RequireRole roles={['CASHIER', 'MANAGER']}>
                  <PlaceholderPage title="Hóa đơn (T-17)" />
                </RequireRole>
              }
            />
            <Route path="/products" element={<ProductListPage />} />
            <Route
              path="/products/new"
              element={
                <RequireRole roles={['MANAGER']}>
                  <ProductFormPage />
                </RequireRole>
              }
            />
            <Route
              path="/products/:id/edit"
              element={
                <RequireRole roles={['MANAGER']}>
                  <ProductFormPage />
                </RequireRole>
              }
            />
            <Route
              path="/inventory/receipts/new"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <ReceiptNewPage />
                </RequireRole>
              }
            />
            <Route
              path="/inventory/stock"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <StockPage />
                </RequireRole>
              }
            />
            <Route
              path="/inventory/alerts"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <AlertsPage />
                </RequireRole>
              }
            />
            <Route
              path="/reports/stock-movement"
              element={
                <RequireRole roles={['WAREHOUSE', 'MANAGER']}>
                  <PlaceholderPage title="Báo cáo Nhập–Xuất–Tồn (T-20)" />
                </RequireRole>
              }
            />
            <Route
              path="/reports/revenue"
              element={
                <RequireRole roles={['MANAGER']}>
                  <PlaceholderPage title="Báo cáo Doanh thu (T-20)" />
                </RequireRole>
              }
            />
          </Route>

          <Route path="*" element={<RootRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
